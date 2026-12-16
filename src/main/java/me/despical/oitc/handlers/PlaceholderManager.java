package me.despical.oitc.handlers;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.commons.string.StringFormatUtils;
import me.despical.oitc.user.User;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class PlaceholderManager extends PlaceholderExpansion {
   private final Main plugin;

   public PlaceholderManager(Main plugin) {
      this.plugin = plugin;
      this.register();
   }

   public boolean persist() {
      return true;
   }

   public @NotNull String getIdentifier() {
      return "oitc";
   }

   public @NotNull String getAuthor() {
      return "Despical";
   }

   public @NotNull String getVersion() {
      return this.plugin.getDescription().getVersion();
   }

   public String onPlaceholderRequest(Player player, @NotNull String id) {
      if (player == null) {
         return null;
      } else {
         User user = this.plugin.getUserManager().getUser(player);
         switch (id.toLowerCase()) {
            case "online_players":
               return Long.toString(this.plugin.getArenaRegistry().getArenas().stream().map((arena) -> arena.getPlayers().size()).count());
            case "kills":
               return StatsStorage.StatisticType.KILLS.from(user);
            case "deaths":
               return StatsStorage.StatisticType.DEATHS.from(user);
            case "games_played":
               return StatsStorage.StatisticType.GAMES_PLAYED.from(user);
            case "highest_score":
               return StatsStorage.StatisticType.HIGHEST_SCORE.from(user);
            case "wins":
               return StatsStorage.StatisticType.WINS.from(user);
            case "loses":
               return StatsStorage.StatisticType.LOSES.from(user);
            case "local_kills":
               return StatsStorage.StatisticType.LOCAL_KILLS.from(user);
            case "local_deaths":
               return StatsStorage.StatisticType.LOCAL_DEATHS.from(user);
            case "local_kill_streak":
               return StatsStorage.StatisticType.LOCAL_KILL_STREAK.from(user);
            default:
               return this.handleArenaPlaceholderRequest(id);
         }
      }
   }

   private String handleArenaPlaceholderRequest(String id) {
      String[] data = id.split(":");
      Arena arena = this.plugin.getArenaRegistry().getArena(data[0]);
      if (arena == null) {
         return null;
      } else {
         switch (data[1].toLowerCase()) {
            case "id":
               return arena.getId();
            case "timer":
               return Integer.toString(arena.getTimer());
            case "timer_pretty":
               return StringFormatUtils.formatIntoMMSS(arena.getTimer());
            case "players":
               return Integer.toString(arena.getPlayers().size());
            case "players_left":
               return Integer.toString(arena.getPlayersLeft().size());
            case "max_players":
               return Integer.toString(arena.getMaximumPlayers());
            case "min_players":
               return Integer.toString(arena.getMinimumPlayers());
            case "state":
               return arena.getArenaState().name();
            case "state_pretty":
               return arena.getArenaState().getFormattedName();
            case "map_name":
               return arena.getMapName();
            default:
               return null;
         }
      }
   }
}
