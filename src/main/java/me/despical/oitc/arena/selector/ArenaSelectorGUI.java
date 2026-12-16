package me.despical.oitc.arena.selector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.commons.configuration.ConfigUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ArenaSelectorGUI implements Listener {
   private final Main plugin;
   private final Map<UUID, Long> joinCooldown = new HashMap();
   private FileConfiguration config;

   public ArenaSelectorGUI(Main plugin) {
      this.plugin = plugin;
      this.config = ConfigUtils.getConfig(plugin, "arena_selector");
      plugin.getServer().getPluginManager().registerEvents(this, plugin);
      plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
         public void run() {
            ArenaSelectorGUI.this.refreshOpenInventories();
         }
      }, 40L, 20L);
   }

   public void reload() {
      this.config = ConfigUtils.getConfig(this.plugin, "arena_selector");
   }

   public boolean isEnabled() {
      return this.config.getBoolean("Arena-Selector.Enabled", true);
   }

   public void open(Player player, String group) {
      if (!this.isEnabled()) {
         player.sendMessage(ChatColor.RED + "The arena selector is disabled.");
      } else if (this.plugin.getArenaRegistry().getArena(player) != null) {
         player.sendMessage(ChatColor.RED + "You are already in a game!");
      } else {
         String selectedGroup = this.normalizeGroup(group);
         int size = this.normalizeSize(this.config.getInt("Arena-Selector.Inventory-Size", 54));
         String title = this.colorize(this.config.getString("Arena-Selector.Title", "&8Arena Selector &7(%group%)").replace("%group%", this.displayGroup(selectedGroup)));
         if (title.length() > 32) {
            title = title.substring(0, 32);
         }

         ArenaSelectorHolder holder = new ArenaSelectorHolder(selectedGroup);
         Inventory inventory = Bukkit.createInventory(holder, size, title);
         holder.setInventory(inventory);
         this.fill(holder);
         player.openInventory(inventory);
      }
   }

   public void refreshOpenInventories() {
      if (this.isEnabled()) {
         for(Player player : Bukkit.getOnlinePlayers()) {
            Inventory topInventory = player.getOpenInventory().getTopInventory();
            if (topInventory != null && topInventory.getHolder() instanceof ArenaSelectorHolder) {
               ArenaSelectorHolder holder = (ArenaSelectorHolder)topInventory.getHolder();
               if (holder.getInventory() != null && holder.getInventory().equals(topInventory)) {
                  this.fill(holder);
               }
            }
         }

      }
   }

   private void fill(ArenaSelectorHolder holder) {
      Inventory inventory = holder.getInventory();
      if (inventory != null) {
         inventory.clear();
         holder.getArenaSlots().clear();
         ItemStack filler = this.createFiller();
         if (filler != null) {
            for(int slot = 0; slot < inventory.getSize(); ++slot) {
               inventory.setItem(slot, filler);
            }
         }

         List<Arena> arenas = this.plugin.getArenaRegistry().getSortedArenas(holder.getGroup());
         List<Integer> slots = this.getUsedSlots(inventory.getSize());
         boolean showPlaying = this.config.getBoolean("Arena-Selector.Show-Playing", true);
         int index = 0;

         for(Arena arena : arenas) {
            if (index >= slots.size()) {
               break;
            }

            if (arena.isReady()) {
               ArenaState state = arena.getArenaState();
               if (showPlaying || state != ArenaState.IN_GAME && state != ArenaState.ENDING) {
                  int slot = (Integer)slots.get(index);
                  inventory.setItem(slot, this.createArenaItem(arena));
                  holder.getArenaSlots().put(slot, arena.getId());
                  ++index;
               }
            }
         }

      }
   }

   private ItemStack createArenaItem(Arena arena) {
      String stateName = this.displayState(arena);
      String path = "Arena-Selector.States." + stateName + ".";
      if (!this.config.contains(path + "Material")) {
         path = "Arena-Selector.States.WAITING_FOR_PLAYERS.";
      }

      Material material = this.matchMaterial(this.config.getString(path + "Material", "WOOL"), Material.WOOL);
      ItemStack item = new ItemStack(material, 1, (short)this.config.getInt(path + "Data", 0));
      ItemMeta meta = item.getItemMeta();
      if (meta != null) {
         meta.setDisplayName(this.applyPlaceholders(arena, this.config.getString(path + "Name", "&e%arena%")));
         List<String> lore = new ArrayList();

         for(String line : this.config.getStringList(path + "Lore")) {
            lore.add(this.applyPlaceholders(arena, line));
         }

         if (!lore.isEmpty()) {
            meta.setLore(lore);
         }

         item.setItemMeta(meta);
      }

      return item;
   }

   private String displayState(Arena arena) {
      return arena.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING) && arena.getPlayers().size() >= arena.getMaximumPlayers() ? "FULL_GAME" : arena.getArenaState().name();
   }

   private String applyPlaceholders(Arena arena, String text) {
      if (text == null) {
         return "";
      } else {
         String stateName = this.displayState(arena);
         String status = this.config.getString("Arena-Selector.Status." + stateName, stateName);
         return this.colorize(text.replace("%arena%", arena.getId()).replace("%map%", arena.getMapName()).replace("%mode%", arena.getMode().getDisplayName()).replace("%group%", arena.getGroup()).replace("%players%", String.valueOf(arena.getPlayers().size())).replace("%maxplayers%", String.valueOf(arena.getMaximumPlayers())).replace("%status%", status));
      }
   }

   private ItemStack createFiller() {
      if (!this.config.getBoolean("Arena-Selector.Filler.Enabled", true)) {
         return null;
      } else {
         Material material = this.matchMaterial(this.config.getString("Arena-Selector.Filler.Material", "STAINED_GLASS_PANE"), Material.STAINED_GLASS_PANE);
         ItemStack item = new ItemStack(material, 1, (short)this.config.getInt("Arena-Selector.Filler.Data", 15));
         ItemMeta meta = item.getItemMeta();
         if (meta != null) {
            meta.setDisplayName(this.colorize(this.config.getString("Arena-Selector.Filler.Name", "&r")));
            item.setItemMeta(meta);
         }

         return item;
      }
   }

   @EventHandler
   public void onInventoryClick(InventoryClickEvent event) {
      if (event.getWhoClicked() instanceof Player) {
         Inventory topInventory = event.getView().getTopInventory();
         if (topInventory != null && topInventory.getHolder() instanceof ArenaSelectorHolder) {
            event.setCancelled(true);
            ArenaSelectorHolder holder = (ArenaSelectorHolder)topInventory.getHolder();
            Player player = (Player)event.getWhoClicked();
            String arenaId = (String)holder.getArenaSlots().get(event.getRawSlot());
            if (arenaId != null) {
               long now = System.currentTimeMillis();
               Long cooldown = (Long)this.joinCooldown.get(player.getUniqueId());
               if (cooldown == null || cooldown <= now) {
                  this.joinCooldown.put(player.getUniqueId(), now + 2000L);
                  Arena arena = this.plugin.getArenaRegistry().getArena(arenaId);
                  if (arena != null && arena.isReady()) {
                     if (this.config.getBoolean("Arena-Selector.Show-Playing", true) || arena.getArenaState() != ArenaState.IN_GAME && arena.getArenaState() != ArenaState.ENDING) {
                        player.closeInventory();
                        ArenaManager.joinAttempt(player, arena);
                     } else {
                        player.sendMessage(ChatColor.RED + "That arena is already playing.");
                     }
                  } else {
                     player.sendMessage(ChatColor.RED + "That arena is not ready yet.");
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      this.joinCooldown.remove(event.getPlayer().getUniqueId());
   }

   private List<Integer> getUsedSlots(int inventorySize) {
      List<Integer> slots = new ArrayList();
      String raw = this.config.getString("Arena-Selector.Use-Slots", "10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34");

      for(String part : raw.split(",")) {
         try {
            int slot = Integer.parseInt(part.trim());
            if (slot >= 0 && slot < inventorySize && !slots.contains(slot)) {
               slots.add(slot);
            }
         } catch (NumberFormatException var9) {
         }
      }

      return slots;
   }

   private int normalizeSize(int size) {
      int normalized = Math.max(9, Math.min(54, size));
      int rest = normalized % 9;
      if (rest != 0) {
         normalized += 9 - rest;
      }

      return Math.min(54, normalized);
   }

   private String normalizeGroup(String group) {
      if (group != null && !group.trim().isEmpty() && !group.equalsIgnoreCase("default") && !group.equalsIgnoreCase("all")) {
         ArenaMode mode = ArenaMode.fromString(group);
         return mode == null ? "default" : mode.getId();
      } else {
         return "default";
      }
   }

   private String displayGroup(String group) {
      if (group != null && !group.equalsIgnoreCase("default")) {
         ArenaMode mode = ArenaMode.fromString(group);
         return mode == null ? group : mode.getDisplayName();
      } else {
         return "All";
      }
   }

   private Material matchMaterial(String name, Material fallback) {
      if (name != null && !name.isEmpty()) {
         try {
            Material material = Material.matchMaterial(name.toUpperCase(Locale.ENGLISH));
            return material == null ? fallback : material;
         } catch (Exception var4) {
            return fallback;
         }
      } else {
         return fallback;
      }
   }

   private String colorize(String text) {
      return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
   }

   public static class ArenaSelectorHolder implements InventoryHolder {
      private final String group;
      private final Map<Integer, String> arenaSlots = new HashMap();
      private Inventory inventory;

      public ArenaSelectorHolder(String group) {
         this.group = group;
      }

      public String getGroup() {
         return this.group;
      }

      public Map<Integer, String> getArenaSlots() {
         return this.arenaSlots;
      }

      public Inventory getInventory() {
         return this.inventory;
      }

      public void setInventory(Inventory inventory) {
         this.inventory = inventory;
      }
   }
}
