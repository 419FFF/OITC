package me.despical.oitc.arena.managers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import me.clip.placeholderapi.PlaceholderAPI;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.ArenaUtils;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.commons.string.StringFormatUtils;
import me.despical.oitc.handlers.ChatManager;
import me.despical.oitc.user.User;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class ScoreboardManager {
   private final Main plugin;
   private final Arena arena;
   private final ChatManager chatManager;
   private final Map<UUID, Sidebar> scoreboards = new ConcurrentHashMap();

   public ScoreboardManager(Main plugin, Arena arena) {
      this.plugin = plugin;
      this.arena = arena;
      this.chatManager = plugin.getChatManager();
   }

   public void createScoreboard(Player player) {
      if (this.plugin.getOption(ConfigPreferences.Option.SCOREBOARD_ENABLED) && player != null) {
         Sidebar sidebar = new Sidebar(player);
         this.scoreboards.put(player.getUniqueId(), sidebar);
         sidebar.update(this.title(), this.lines(player));
      }
   }

   public void removeScoreboard(Player player) {
      if (player != null) {
         this.scoreboards.remove(player.getUniqueId());
      }

   }

   public void stopAllScoreboards() {
      this.scoreboards.clear();
   }

   public Sidebar sidebar(Player player) {
      return player == null ? null : (Sidebar)this.scoreboards.get(player.getUniqueId());
   }

   public void applyTeams() {
      ArenaUtils.refreshTab(this.arena);
   }

   public void refresh() {
      if (!this.scoreboards.isEmpty()) {
         String title = this.title();

         for(Map.Entry<UUID, Sidebar> entry : new ArrayList<Map.Entry<UUID, Sidebar>>(this.scoreboards.entrySet())) {
            Player player = this.plugin.getServer().getPlayer((UUID)entry.getKey());
            if (player != null && player.isOnline()) {
               ((Sidebar)entry.getValue()).update(title, this.lines(player));
            } else {
               this.scoreboards.remove(entry.getKey());
            }
         }

         this.applyTeams();
      }
   }

   private String title() {
      String title = this.chatManager.message("Scoreboard.Title");
      return title == null ? "" : title;
   }

   private List<String> lines(Player player) {
      List<String> source;
      if (this.arena.isArenaState(ArenaState.IN_GAME, ArenaState.ENDING)) {
         source = this.chatManager.getStringList("Scoreboard.Content.Playing");
      } else {
         source = this.chatManager.getStringList("Scoreboard.Content." + this.arena.getArenaState().getDefaultName());
      }

      User user = this.plugin.getUserManager().getUser(player);
      boolean teams = this.arena.getMode() == ArenaMode.DUOS && this.arena.isArenaState(ArenaState.IN_GAME, ArenaState.ENDING);
      List<String> formatted = new ArrayList();
      boolean placed = false;

      for(String line : source) {
         if (teams && line != null && line.contains("%top_player_")) {
            if (!placed) {
               this.addTeamLines(formatted);
               placed = true;
            }
         } else {
            String text = this.formatScoreboardLine(line == null ? "" : line, user);
            if (!"%empty%".equals(text)) {
               formatted.add(text);
            }
         }
      }

      if (teams && !placed) {
         List<String> withTeams = new ArrayList();
         this.addTeamLines(withTeams);
         withTeams.addAll(formatted);
         return withTeams;
      } else {
         return formatted;
      }
   }

   private void addTeamLines(List<String> formatted) {
      for(ArenaTeam team : this.arena.duos().ranked()) {
         String line = this.chatManager.message("Scoreboard.Top-Player-Format");
         line = line.replace("%player%", team.color().code() + team.color().getName());
         line = line.replace("%score%", Integer.toString(team.score()));
         formatted.add(this.chatManager.coloredRawMessage(line));
      }

   }

   private String formatScoreboardLine(String line, User user) {
      String map = this.arena.getMapName() == null ? "" : this.arena.getMapName();
      if (map.length() > 16) {
         map = map.substring(0, 16);
      }

      int kills = user.getStat(StatsStorage.StatisticType.LOCAL_KILLS);
      if (this.arena.getMode() == ArenaMode.DUOS) {
         ArenaTeam team = this.arena.duos().team(user.getPlayer());
         if (team != null) {
            kills = team.score();
         }
      }

      line = line.replace("%time%", Integer.toString(this.arena.getTimer()));
      line = line.replace("%formatted_time%", StringFormatUtils.formatIntoMMSS(this.arena.getTimer()));
      line = line.replace("%map_name%", map);
      line = line.replace("%players%", Integer.toString(this.arena.getPlayers().size()));
      line = line.replace("%max_players%", Integer.toString(this.arena.getMaximumPlayers()));
      line = line.replace("%min_players%", Integer.toString(this.arena.getMinimumPlayers()));
      line = line.replace("%kills%", Integer.toString(kills));
      line = line.replace("%deaths%", Integer.toString(user.getStat(StatsStorage.StatisticType.LOCAL_DEATHS)));
      line = line.replace("%kill_streak%", Integer.toString(user.getStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK)));
      Map<Player, Integer> leaderboard = this.getSortedLeaderboard();
      int i = 0;

      for(int size = this.arena.getPlayersLeft().size(); i <= this.arena.getMaximumPlayers(); ++i) {
         line = line.replace("%top_player_" + (i + 1) + "%", size > i ? this.formatTopPlayer(leaderboard, this.getTopPlayerName(leaderboard, i), i) : "%empty%");
      }

      if (this.plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
         line = PlaceholderAPI.setPlaceholders(user.getPlayer(), line);
      }

      return this.chatManager.coloredRawMessage(line);
   }

   public Map<Player, Integer> getSortedLeaderboard() {
      Map<Player, Integer> statistics = (Map)this.arena.getPlayersLeft().stream().collect(Collectors.toMap((player) -> player, (player) -> StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_KILLS), (a, b) -> b));
      return (Map)statistics.entrySet().stream().sorted(Map.Entry.<Player, Integer>comparingByValue().reversed()).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
   }

   public @NotNull String getTopPlayerName(Map<Player, Integer> leaderboard, int rank) {
      List<String> names = (List)leaderboard.keySet().stream().map(OfflinePlayer::getName).collect(Collectors.toList());
      return rank < leaderboard.size() ? (String)names.get(rank) : "";
   }

   public @NotNull String getTopPlayerName(int rank) {
      return this.getTopPlayerName(this.getSortedLeaderboard(), rank);
   }

   public int getTopPlayerScore(Map<Player, Integer> leaderboard, int rank) {
      List<Integer> scores = new ArrayList(leaderboard.values());
      return rank < leaderboard.size() ? (Integer)scores.get(rank) : 0;
   }

   public int getRank(Map<Player, Integer> leaderboard, Player player) {
      List<Player> ranks = new ArrayList(leaderboard.keySet());

      for(int i = 0; i < ranks.size(); ++i) {
         if (((Player)ranks.get(i)).equals(player)) {
            return i + 1;
         }
      }

      return 0;
   }

   public int getRank(Player player) {
      return this.arena.getMode() == ArenaMode.DUOS ? this.arena.duos().rank(player) : this.getRank(this.getSortedLeaderboard(), player);
   }

   private String formatTopPlayer(Map<Player, Integer> leaderboard, String player, int rank) {
      String formatted = this.chatManager.message("Scoreboard.Top-Player-Format");
      formatted = formatted.replace("%player%", player);
      formatted = formatted.replace("%score%", Integer.toString(this.getTopPlayerScore(leaderboard, rank)));
      return formatted;
   }
}
