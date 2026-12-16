package me.despical.oitc.arena;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import java.util.stream.Collectors;
import me.despical.oitc.Main;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.serializer.LocationSerializer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ArenaRegistry {
   private final @NotNull Main plugin;
   private final @NotNull Set<Arena> arenas;
   private int bungeeArena = -1;

   public ArenaRegistry(Main plugin) {
      this.plugin = plugin;
      this.arenas = new HashSet();
      this.registerArenas();
   }

   public void registerArena(Arena arena) {
      this.arenas.add(arena);
   }

   public void unregisterArena(Arena arena) {
      this.arenas.remove(arena);
   }

   public boolean renameArena(Arena arena, String newId) {
      String oldId = arena.getId();
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");
      ConfigurationSection instances = config.getConfigurationSection("instances");
      if (instances != null && instances.isConfigurationSection(oldId) && !instances.isConfigurationSection(newId)) {
         copySection(instances.getConfigurationSection(oldId), instances.createSection(newId));
         instances.set(oldId, (Object)null);
         ConfigUtils.saveConfig(this.plugin, config, "arenas");
         arena.setId(newId);
         this.plugin.getGameItemManager().renameKit(oldId, newId);
         return true;
      } else {
         return false;
      }
   }

   private static void copySection(ConfigurationSection from, ConfigurationSection to) {
      for(String key : from.getKeys(false)) {
         if (from.isConfigurationSection(key)) {
            copySection(from.getConfigurationSection(key), to.createSection(key));
         } else {
            to.set(key, from.get(key));
         }
      }

   }

   public @NotNull Set<Arena> getArenas() {
      return new HashSet(this.arenas);
   }

   public @Nullable Arena getArena(String id) {
      return id == null ? null : (Arena)this.arenas.stream().filter((arena) -> arena.getId().equals(id)).findFirst().orElse(null);
   }

   public @Nullable Arena getArena(Player player) {
      return player == null ? null : (Arena)this.arenas.stream().filter((arena) -> arena.getPlayers().contains(player)).findFirst().orElse(null);
   }

   public boolean isArena(String arenaId) {
      return arenaId != null && this.getArena(arenaId) != null;
   }

   public boolean isInArena(Player player) {
      return this.getArena(player) != null;
   }

   public List<Arena> getSortedArenas(String group) {
      List<Arena> sorted = new ArrayList();
      boolean all = group == null || group.isEmpty() || group.equalsIgnoreCase("default") || group.equalsIgnoreCase("all");

      for(Arena arena : this.arenas) {
         if (arena.isReady() && (all || group.equalsIgnoreCase(arena.getGroup()))) {
            sorted.add(arena);
         }
      }

      sorted.sort(Comparator.<Arena>comparingInt((arenax) -> this.stateOrder(arenax.getArenaState())).thenComparing(Comparator.<Arena>comparingInt((arenax) -> arenax.getPlayers().size()).reversed()));
      return sorted;
   }

   private int stateOrder(ArenaState state) {
      switch (state) {
         case WAITING_FOR_PLAYERS:
            return 0;
         case STARTING:
            return 1;
         case IN_GAME:
            return 2;
         case ENDING:
            return 3;
         case RESTARTING:
            return 4;
         default:
            return 5;
      }
   }

   private void registerArenas() {
      this.arenas.clear();
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");
      ConfigurationSection section = config.getConfigurationSection("instances");
      if (section == null) {
         this.plugin.getLogger().warning("Couldn't find 'instances' section in arena.yml, delete the file to regenerate it!");
      } else {
         for(String id : section.getKeys(false)) {
            if (!id.equals("default")) {
               String path = "instances." + id + ".";
               Arena arena = new Arena(id);
               this.registerArena(arena);
               arena.setReady(config.getBoolean(path + "ready"));
               arena.setMapName(config.getString(path + "mapName", "undefined"));
               arena.setPlayerSpawnPoints((List)config.getStringList(path + "playersSpawnPoints").stream().map(LocationSerializer::fromString).collect(Collectors.toList()));
               ArenaMode mode = ArenaMode.fromString(config.getString(path + "mode", ""));
               if (mode == null) {
                  mode = ArenaMode.fromMaximum(config.getInt(path + "maximumPlayers", ArenaMode.SOLOS.getMaximumPlayers()));
               }

               arena.setMode(mode);
               arena.setMinimumPlayers(config.getInt(path + "minimumPlayers", 2));
               arena.setMaximumPlayers(config.getInt(path + "maximumPlayers", mode.getMaximumPlayers()));
               if (!config.getString(path + "mode", "").equalsIgnoreCase(mode.getId()) || config.getInt(path + "maximumPlayers") != arena.getMaximumPlayers() || config.getInt(path + "minimumPlayers") != arena.getMinimumPlayers()) {
                  config.set(path + "mode", mode.getId());
                  config.set(path + "minimumPlayers", arena.getMinimumPlayers());
                  config.set(path + "maximumPlayers", arena.getMaximumPlayers());
                  ConfigUtils.saveConfig(this.plugin, config, "arenas");
               }

               if (!arena.isReady()) {
                  this.plugin.getLogger().log(Level.WARNING, "Setup of arena ''{0}'' is not finished yet!", id);
               } else {
                  arena.start();
               }
            }
         }

      }
   }

   public void shuffleBungeeArena() {
      this.bungeeArena = ThreadLocalRandom.current().nextInt(this.arenas.size());
   }

   public Arena getBungeeArena() {
      return (Arena)(new ArrayList(this.arenas)).get(this.bungeeArena == -1 ? (this.bungeeArena = ThreadLocalRandom.current().nextInt(this.arenas.size())) : this.bungeeArena);
   }
}
