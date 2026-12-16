package me.despical.oitc.handlers.sign;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.serializer.LocationSerializer;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class SignManager implements Listener {
   private final Main plugin;
   private final Set<ArenaSign> arenaSigns;
   private final List<String> signLines;
   private final Map<ArenaState, String> gameStateToString;

   public SignManager(Main plugin) {
      this.plugin = plugin;
      this.arenaSigns = new HashSet();
      this.signLines = plugin.getChatManager().getStringList("Signs.Lines");
      this.gameStateToString = new EnumMap(ArenaState.class);

      for(ArenaState state : ArenaState.values()) {
         this.gameStateToString.put(state, plugin.getChatManager().message("Signs.Game-States." + state.getDefaultName()));
      }

      plugin.getServer().getPluginManager().registerEvents(this, plugin);
   }

   @EventHandler
   public void onSignChange(SignChangeEvent event) {
      Player player = event.getPlayer();
      if (player.hasPermission("oitc.admin.sign.create") && event.getLine(0).equalsIgnoreCase("[oitc]")) {
         if (event.getLine(1).isEmpty()) {
            player.sendMessage(this.plugin.getChatManager().prefixedMessage("Signs.Please-Type-Arena-Name"));
         } else {
            Arena arena = this.plugin.getArenaRegistry().getArena(event.getLine(1));
            if (arena == null) {
               player.sendMessage(this.plugin.getChatManager().prefixedMessage("Signs.Arena-Doesnt-Exists"));
            } else {
               this.arenaSigns.add(new ArenaSign((Sign)event.getBlock().getState(), arena));

               for(int i = 0; i < this.signLines.size(); ++i) {
                  event.setLine(i, this.formatSign((String)this.signLines.get(i), arena));
               }

               player.sendMessage(this.plugin.getChatManager().prefixedMessage("Signs.Sign-Created"));
               FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");
               List<String> locs = config.getStringList("instances." + arena.getId() + ".signs");
               locs.add(LocationSerializer.toString(event.getBlock().getLocation()));
               config.set("instances." + arena.getId() + ".signs", locs);
               ConfigUtils.saveConfig(this.plugin, config, "arenas");
            }
         }
      }
   }

   private String formatSign(String msg, Arena arena) {
      int size = arena.getPlayers().size();
      int max = arena.getMaximumPlayers();
      String formatted = msg.replace("%map_name%", arena.getMapName());
      if (size >= max) {
         formatted = formatted.replace("%state%", this.plugin.getChatManager().message("Signs.Game-States.Full-Game"));
      } else {
         formatted = formatted.replace("%state%", (CharSequence)this.gameStateToString.get(arena.getArenaState()));
      }

      formatted = formatted.replace("%players%", Integer.toString(size));
      formatted = formatted.replace("%max_players%", Integer.toString(max));
      return this.plugin.getChatManager().coloredRawMessage(formatted);
   }

   @EventHandler
   public void onSignDestroy(BlockBreakEvent event) {
      Block block = event.getBlock();
      ArenaSign arenaSign = this.getArenaSignByBlock(block);
      if (arenaSign != null) {
         Player player = event.getPlayer();
         if (!player.hasPermission("oitc.admin.sign.break")) {
            event.setCancelled(true);
            player.sendMessage(this.plugin.getChatManager().prefixedMessage("Signs.Doesnt-Have-Permission"));
         } else {
            this.arenaSigns.remove(arenaSign);
            String location = LocationSerializer.toString(block.getLocation());
            FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");

            for(String arena : config.getConfigurationSection("instances").getKeys(false)) {
               String path = "instances." + arena + ".signs";

               for(String sign : config.getStringList(path)) {
                  if (sign.equals(location)) {
                     List<String> signs = config.getStringList(path);
                     signs.remove(location);
                     config.set(path, signs);
                     ConfigUtils.saveConfig(this.plugin, config, "arenas");
                     player.sendMessage(this.plugin.getChatManager().prefixedMessage("Signs.Sign-Removed"));
                     return;
                  }
               }
            }

            player.sendMessage(this.plugin.getChatManager().prefixedRawMessage("&cCouldn't remove sign from configuration! Please do this manually!"));
         }
      }
   }

   @EventHandler
   public void onJoinAttempt(PlayerInteractEvent e) {
      ArenaSign arenaSign = this.getArenaSignByBlock(e.getClickedBlock());
      if (e.getAction() == Action.RIGHT_CLICK_BLOCK && arenaSign != null) {
         e.setCancelled(true);
         Arena arena = arenaSign.getArena();
         if (arena == null) {
            return;
         }

         if (this.plugin.getArenaRegistry().isInArena(e.getPlayer())) {
            e.getPlayer().sendMessage(this.plugin.getChatManager().prefixedMessage("In-Game.Already-Playing"));
            return;
         }

         ArenaManager.joinAttempt(e.getPlayer(), arena);
      }

   }

   private ArenaSign getArenaSignByBlock(Block block) {
      return block != null && block.getState() instanceof Sign ? (ArenaSign)this.arenaSigns.stream().filter((sign) -> sign.getSign().getLocation().equals(block.getLocation())).findFirst().orElse(null) : null;
   }

   public void loadSigns() {
      this.arenaSigns.clear();
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");

      for(String path : config.getConfigurationSection("instances").getKeys(false)) {
         for(String sign : config.getStringList("instances." + path + ".signs")) {
            Location loc = LocationSerializer.fromString(sign);
            if (loc.getBlock().getState() instanceof Sign) {
               this.arenaSigns.add(new ArenaSign((Sign)loc.getBlock().getState(), this.plugin.getArenaRegistry().getArena(path)));
            } else {
               this.plugin.getLogger().log(Level.WARNING, "Block at location ''{0}'' for arena {1} not a sign.", new Object[]{sign, path});
            }
         }
      }

      this.updateSigns();
   }

   public void updateSigns() {
      for(ArenaSign arenaSign : this.arenaSigns) {
         Sign sign = arenaSign.getSign();

         for(int i = 0; i < this.signLines.size(); ++i) {
            sign.setLine(i, this.formatSign((String)this.signLines.get(i), arenaSign.getArena()));
         }

         sign.update();
      }

   }

   public void addArenaSign(Block block, Arena arena) {
      this.arenaSigns.add(new ArenaSign((Sign)block.getState(), arena));
      this.updateSigns();
   }

   public Set<ArenaSign> getArenaSigns() {
      return new HashSet(this.arenaSigns);
   }

   public boolean isGameSign(Block block) {
      return this.arenaSigns.stream().anyMatch((sign) -> sign.getSign().getLocation().equals(block.getLocation()));
   }

   public void updateSign(Arena arena) {
      this.arenaSigns.stream().filter((arenaSign) -> arenaSign.getArena().equals(arena)).forEach(this::updateSign);
   }

   private void updateSign(ArenaSign arenaSign) {
      Sign sign = arenaSign.getSign();

      for(int i = 0; i < this.signLines.size(); ++i) {
         sign.setLine(i, this.formatSign((String)this.signLines.get(i), arenaSign.getArena()));
      }

      sign.update();
   }
}
