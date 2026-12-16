package me.despical.oitc.arena;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.arena.managers.Sidebar;
import me.despical.oitc.commons.miscellaneous.PlayerUtils;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.NameTagVisibility;

public class ArenaUtils {
   private static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
   private static final boolean hide;
   private static final boolean nameTagsHidden;
   private static final Map<UUID, Sidebar> plainTabs;

   public static void hidePlayer(Player p, Arena arena) {
      if (hide) {
         for(Player player : arena.getPlayers()) {
            PlayerUtils.hidePlayer(player, p, plugin);
         }

      }
   }

   public static void showPlayer(Player p, Arena arena) {
      if (hide) {
         for(Player player : arena.getPlayers()) {
            PlayerUtils.showPlayer(player, p, plugin);
         }

      }
   }

   public static void hidePlayersOutsideTheGame(Player player, Arena arena) {
      if (hide) {
         for(Player players : plugin.getServer().getOnlinePlayers()) {
            if (!arena.getPlayers().contains(players)) {
               PlayerUtils.hidePlayer(player, players, plugin);
               PlayerUtils.hidePlayer(players, player, plugin);
            }
         }

      }
   }

   public static void showPlayersOutsideTheGame(Player player, Arena arena) {
      if (hide) {
         for(Player players : plugin.getServer().getOnlinePlayers()) {
            if (arena.getPlayers().contains(players)) {
               PlayerUtils.hidePlayer(player, players, plugin);
               PlayerUtils.hidePlayer(players, player, plugin);
            } else {
               PlayerUtils.showPlayer(player, players, plugin);
               PlayerUtils.showPlayer(players, player, plugin);
            }
         }

      }
   }

   public static boolean shouldHide() {
      return hide;
   }

   public static void refreshTab(Arena arena) {
      if (arena != null) {
         for(Player player : arena.getPlayers()) {
            updateNameTagsVisibility(player);
         }

      }
   }

   public static void releaseTab(Player subject) {
      if (subject != null) {
         plainTabs.remove(subject.getUniqueId());

         for(Player viewer : plugin.getServer().getOnlinePlayers()) {
            if (!viewer.equals(subject)) {
               Arena arena = plugin.getArenaRegistry().getArena(viewer);
               if (arena != null && arena.getPlayers().contains(viewer)) {
                  Sidebar sidebar = existingBoard(viewer, arena);
                  if (sidebar != null) {
                     sidebar.clearTag(subject);
                  }
               }
            }
         }

      }
   }

   public static void updateNameTagsVisibility(Player subject) {
      if (subject != null) {
         Arena subjectArena = plugin.getArenaRegistry().getArena(subject);
         if (subjectArena != null && TabFormat.enabled(plugin)) {
            String list = subject.getPlayerListName();
            if (list != null && !list.equals(subject.getName())) {
               subject.setPlayerListName((String)null);
            }
         }

         for(Player viewer : plugin.getServer().getOnlinePlayers()) {
            Arena arena = plugin.getArenaRegistry().getArena(viewer);
            if (arena != null && arena.getPlayers().contains(viewer)) {
               Sidebar sidebar = viewerBoard(viewer, arena);
               if (sidebar != null) {
                  boolean playing = arena.getPlayers().contains(subject);
                  if (!playing) {
                     sidebar.clearTag(subject);
                  } else {
                     boolean duos = arena.getMode() == ArenaMode.DUOS;
                     ArenaTeam team = duos ? arena.duos().team(subject) : null;
                     if (!TabFormat.enabled(plugin)) {
                        if (duos) {
                           if (team == null) {
                              sidebar.clearTag(subject);
                           } else {
                              sidebar.tag(subject, team.color().chat());
                           }
                        } else if (nameTagsHidden) {
                           sidebar.hideNametag(subject, arena.getArenaState() == ArenaState.IN_GAME);
                        }
                     } else {
                        boolean hideTag = !duos && nameTagsHidden && arena.getArenaState() == ArenaState.IN_GAME;
                        String prefix = TabFormat.prefix(plugin, arena.getMode(), subject, team);
                        String suffix = TabFormat.suffix(plugin, arena.getMode(), subject, team);
                        if (duos && team == null && prefix.isEmpty() && suffix.isEmpty()) {
                           sidebar.clearTag(subject);
                        } else if (!duos && !hideTag && prefix.isEmpty() && suffix.isEmpty()) {
                           sidebar.clearTag(subject);
                        } else {
                           NameTagVisibility visibility = hideTag ? NameTagVisibility.NEVER : NameTagVisibility.ALWAYS;
                           sidebar.formatEntry(subject, prefix, suffix, visibility);
                        }
                     }
                  }
               }
            }
         }

      }
   }

   private static Sidebar existingBoard(Player viewer, Arena arena) {
      Sidebar sidebar = arena.getScoreboardManager().sidebar(viewer);
      return sidebar != null ? sidebar : (Sidebar)plainTabs.get(viewer.getUniqueId());
   }

   private static Sidebar viewerBoard(Player viewer, Arena arena) {
      Sidebar sidebar = arena.getScoreboardManager().sidebar(viewer);
      if (sidebar != null) {
         return sidebar;
      } else if (plugin.getOption(ConfigPreferences.Option.SCOREBOARD_ENABLED)) {
         return null;
      } else {
         Sidebar plain = (Sidebar)plainTabs.get(viewer.getUniqueId());
         if (plain != null && viewer.getScoreboard() != plain.getBoard()) {
            plainTabs.remove(viewer.getUniqueId());
            plain = null;
         }

         if (plain != null) {
            return plain;
         } else if (arena.getArenaState() != ArenaState.ENDING && arena.getArenaState() != ArenaState.RESTARTING) {
            plain = new Sidebar(viewer, false);
            plainTabs.put(viewer.getUniqueId(), plain);
            return plain;
         } else {
            return null;
         }
      }
   }

   static {
      hide = plugin.getOption(ConfigPreferences.Option.HIDE_PLAYERS);
      nameTagsHidden = plugin.getOption(ConfigPreferences.Option.NAME_TAGS_HIDDEN);
      plainTabs = new HashMap();
   }
}
