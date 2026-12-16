package me.despical.oitc.arena.duos;

import java.util.ArrayList;
import java.util.List;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class TeamSelector implements Listener {
   private static final String NAME = ChatColor.translateAlternateColorCodes('&', "&e&lTeam Selector &7(Right Click)");
   private static final String TITLE = ChatColor.translateAlternateColorCodes('&', "&8Select a team");
   private static final int[][] SLOTS = new int[][]{new int[0], {13}, {11, 15}, {11, 13, 15}, {10, 12, 14, 16}, {11, 12, 13, 14, 15}, {10, 11, 12, 14, 15, 16}, {10, 11, 12, 13, 14, 15, 16}, {10, 12, 14, 16, 28, 30, 32, 34}};
   private static final int[] SIZES = new int[]{9, 27, 27, 27, 27, 27, 27, 27, 45};

   public TeamSelector(Main plugin) {
      plugin.getServer().getPluginManager().registerEvents(this, plugin);
   }

   public static void give(Player player, Arena arena) {
      if (queued(arena)) {
         player.getInventory().setItem(0, icon(arena.duos().team(player)));
         player.updateInventory();
      }
   }

   public static void close(Player player) {
      if (player != null && player.getOpenInventory() != null && player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) {
         player.closeInventory();
      }

   }

   public static void refresh(Arena arena) {
      if (queued(arena)) {
         for(Player player : arena.getPlayers()) {
            ItemStack held = player.getInventory().getItem(0);
            if (isSelector(held)) {
               give(player, arena);
            }

            if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) {
               open(player, arena, true);
            }
         }

      }
   }

   public static void open(Player player, Arena arena, boolean update) {
      if (queued(arena)) {
         arena.duos().teams();
         int count = Math.min(SLOTS.length - 1, arena.duos().teams().size());
         if (count > 0) {
            int size = SIZES[count];
            Inventory open = player.getOpenInventory() == null ? null : player.getOpenInventory().getTopInventory();
            Inventory inventory;
            if (update && open != null && open.getHolder() instanceof Menu && open.getSize() == size) {
               inventory = open;
            } else {
               if (update) {
                  return;
               }

               inventory = Bukkit.createInventory(new Menu(arena), size, TITLE);
            }

            fill(inventory, player, arena, count);
            if (!update) {
               player.openInventory(inventory);
            }

         }
      }
   }

   private static void fill(Inventory inventory, Player viewer, Arena arena, int count) {
      ArenaTeam selected = arena.duos().team(viewer);
      short glass = selected == null ? 7 : selected.color().wool();
      ItemStack pane = new ItemStack(Material.STAINED_GLASS_PANE, 1, glass);
      ItemMeta paneMeta = pane.getItemMeta();
      paneMeta.setDisplayName(" ");
      pane.setItemMeta(paneMeta);

      for(int slot = 0; slot < inventory.getSize(); ++slot) {
         inventory.setItem(slot, pane.clone());
      }

      List<ArenaTeam> teams = arena.duos().teams();
      int[] slots = SLOTS[count];

      for(int i = 0; i < slots.length && i < teams.size(); ++i) {
         inventory.setItem(slots[i], wool((ArenaTeam)teams.get(i), viewer));
      }

   }

   private static ItemStack wool(ArenaTeam team, Player viewer) {
      ItemStack wool = new ItemStack(Material.WOOL, 1, team.color().wool());
      ItemMeta meta = wool.getItemMeta();
      meta.setDisplayName(team.color().chat() + team.color().getName() + ChatColor.GRAY + " " + team.size() + "/" + 2);
      List<String> lore = new ArrayList();

      for(Player member : team.online()) {
         lore.add(team.color().chat() + member.getName());
      }

      if (lore.isEmpty()) {
         lore.add(ChatColor.GRAY + "Empty");
      }

      if (team.full() && !team.contains(viewer.getUniqueId())) {
         lore.add(ChatColor.RED + "Full");
      } else if (team.contains(viewer.getUniqueId())) {
         lore.add(ChatColor.GREEN + "Selected");
      } else {
         lore.add(ChatColor.YELLOW + "Click to join");
      }

      meta.setLore(lore);
      wool.setItemMeta(meta);
      return wool;
   }

   private static ItemStack icon(ArenaTeam team) {
      short color = team == null ? 7 : team.color().wool();
      ItemStack item = new ItemStack(Material.WOOL, 1, color);
      ItemMeta meta = item.getItemMeta();
      meta.setDisplayName(NAME);
      List<String> lore = new ArrayList();
      lore.add(ChatColor.GRAY + "Right-click to pick a team.");
      if (team != null) {
         lore.add(ChatColor.GRAY + "Team: " + team.color().chat() + team.color().getName());
      }

      meta.setLore(lore);
      item.setItemMeta(meta);
      return item;
   }

   private static boolean isSelector(ItemStack item) {
      return item != null && item.getType() == Material.WOOL && item.hasItemMeta() && NAME.equals(item.getItemMeta().getDisplayName());
   }

   private static boolean queued(Arena arena) {
      return arena != null && arena.getMode() == ArenaMode.DUOS && arena.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING);
   }

   private static ArenaTeam teamAt(Arena arena, int slot) {
      List<ArenaTeam> teams = arena.duos().teams();
      int count = Math.min(SLOTS.length - 1, teams.size());
      if (count <= 0) {
         return null;
      } else {
         int[] slots = SLOTS[count];

         for(int i = 0; i < slots.length && i < teams.size(); ++i) {
            if (slots[i] == slot) {
               return (ArenaTeam)teams.get(i);
            }
         }

         return null;
      }
   }

   @EventHandler
   public void onUse(PlayerInteractEvent event) {
      if (event.getAction().name().contains("RIGHT")) {
         if (isSelector(event.getItem())) {
            Player player = event.getPlayer();
            Arena arena = ((Main)JavaPlugin.getPlugin(Main.class)).getArenaRegistry().getArena(player);
            event.setCancelled(true);
            if (queued(arena)) {
               open(player, arena, false);
            }

         }
      }
   }

   @EventHandler
   public void onClick(InventoryClickEvent event) {
      if (event.getWhoClicked() instanceof Player) {
         Inventory top = event.getView().getTopInventory();
         if (top != null && top.getHolder() instanceof Menu) {
            event.setCancelled(true);
            Player player = (Player)event.getWhoClicked();
            Arena arena = ((Menu)top.getHolder()).arena;
            if (queued(arena) && event.getRawSlot() < top.getSize()) {
               ArenaTeam team = teamAt(arena, event.getRawSlot());
               if (team != null) {
                  arena.duos().select(player, team);
               }

            }
         }
      }
   }

   @EventHandler
   public void onDrag(InventoryDragEvent event) {
      Inventory top = event.getView().getTopInventory();
      if (top != null && top.getHolder() instanceof Menu) {
         event.setCancelled(true);
      }

   }

   private static final class Menu implements InventoryHolder {
      private final Arena arena;

      private Menu(Arena arena) {
         this.arena = arena;
      }

      public Inventory getInventory() {
         return null;
      }
   }
}
