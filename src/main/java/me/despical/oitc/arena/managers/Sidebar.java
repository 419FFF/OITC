package me.despical.oitc.arena.managers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.NameTagVisibility;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public final class Sidebar {
   private static final int ROWS = 15;
   private final Scoreboard board;
   private final Objective objective;
   private final Team[] rows;
   private final String[] entries;
   private final String[] text;
   private final int[] scores;
   private String title;
   private int shown;
   private Team hidden;
   private final Map<String, String> tabIds;
   private int tabSeq;

   public Sidebar(Player player) {
      this(player, true);
   }

   public Sidebar(Player player, boolean display) {
      this.rows = new Team[15];
      this.entries = new String[15];
      this.text = new String[15];
      this.scores = new int[15];
      this.title = "";
      this.tabIds = new HashMap();
      this.board = Bukkit.getScoreboardManager().getNewScoreboard();
      this.objective = this.board.registerNewObjective("oitc", "dummy");
      if (display) {
         this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
      }

      this.objective.setDisplayName("OITC");

      for(int i = 0; i < 15; ++i) {
         this.entries[i] = ChatColor.values()[i].toString() + ChatColor.RESET;
         this.rows[i] = this.board.registerNewTeam("l" + i);
         this.rows[i].addEntry(this.entries[i]);
         this.scores[i] = -1;
      }

      player.setScoreboard(this.board);
   }

   public Scoreboard getBoard() {
      return this.board;
   }

   public void formatEntry(Player subject, String prefix, String suffix, NameTagVisibility visibility) {
      if (subject != null) {
         String name = subject.getName();
         String id = this.teamId(name);
         Team team = this.board.getTeam(id);
         if (team == null) {
            team = this.board.registerNewTeam(id);
            team.setCanSeeFriendlyInvisibles(false);
         }

         String safePrefix = prefix == null ? "" : prefix;
         String safeSuffix = suffix == null ? "" : suffix;
         if (!safePrefix.equals(team.getPrefix())) {
            team.setPrefix(safePrefix);
         }

         if (!safeSuffix.equals(team.getSuffix())) {
            team.setSuffix(safeSuffix);
         }

         if (team.getNameTagVisibility() != visibility) {
            team.setNameTagVisibility(visibility);
         }

         if (!team.hasEntry(name)) {
            this.strip(name);
            team.addEntry(name);
         }

      }
   }

   public void update(String title, List<String> lines) {
      String nextTitle = title == null ? "" : title;
      if (nextTitle.length() > 32) {
         nextTitle = nextTitle.substring(0, 32);
      }

      if (!nextTitle.equals(this.title)) {
         this.objective.setDisplayName(nextTitle);
         this.title = nextTitle;
      }

      int count = Math.min(15, lines == null ? 0 : lines.size());

      for(int i = 0; i < count; ++i) {
         String line = lines.get(i) == null ? "" : (String)lines.get(i);
         int score = count - i;
         if (!line.equals(this.text[i])) {
            apply(this.rows[i], i, line);
            this.text[i] = line;
         }

         if (this.scores[i] != score) {
            this.objective.getScore(this.entries[i]).setScore(score);
            this.scores[i] = score;
         }
      }

      for(int i = count; i < this.shown; ++i) {
         this.board.resetScores(this.entries[i]);
         this.text[i] = null;
         this.scores[i] = -1;
      }

      this.shown = count;
   }

   public void tag(Player subject, ChatColor color) {
      if (subject != null && color != null) {
         String name = subject.getName();
         String id = "n" + color.ordinal();
         Team team = this.board.getTeam(id);
         if (team == null) {
            team = this.board.registerNewTeam(id);
            team.setPrefix(color.toString());
            team.setNameTagVisibility(NameTagVisibility.ALWAYS);
         }

         if (!team.hasEntry(name)) {
            this.clearTag(name);
            team.addEntry(name);
         }
      }
   }

   public void clearTag(Player subject) {
      if (subject != null) {
         this.clearTag(subject.getName());
      }

   }

   public void hideNametag(Player subject, boolean hide) {
      if (subject != null) {
         String name = subject.getName();
         if (hide) {
            this.clearTag(name);
            Team team = this.hideTeam();
            if (!team.hasEntry(name)) {
               team.addEntry(name);
            }

         } else {
            if (this.hidden != null && this.hidden.hasEntry(name)) {
               this.hidden.removeEntry(name);
            }

         }
      }
   }

   private String teamId(String name) {
      String id = (String)this.tabIds.get(name);
      if (id != null) {
         return id;
      } else {
         id = "t" + this.tabSeq++;
         this.tabIds.put(name, id);
         return id;
      }
   }

   private void clearTag(String name) {
      this.strip(name);
   }

   private void strip(String name) {
      for(Team team : this.board.getTeams()) {
         String id = team.getName();
         if (!id.startsWith("l") && team.hasEntry(name)) {
            team.removeEntry(name);
         }
      }

   }

   private Team hideTeam() {
      if (this.hidden == null) {
         this.hidden = this.board.getTeam("hide");
         if (this.hidden == null) {
            this.hidden = this.board.registerNewTeam("hide");
         }

         this.hidden.setNameTagVisibility(NameTagVisibility.NEVER);
         this.hidden.setCanSeeFriendlyInvisibles(false);
      }

      return this.hidden;
   }

   private static void apply(Team team, int slot, String line) {
      String value = line.isEmpty() ? ChatColor.values()[slot].toString() : line;
      if (value.length() > 32) {
         value = value.substring(0, 32);
      }

      String prefix;
      String suffix;
      if (value.length() <= 16) {
         prefix = value;
         suffix = "";
      } else {
         int split = value.charAt(15) == 167 ? 15 : 16;
         prefix = value.substring(0, split);
         suffix = ChatColor.getLastColors(prefix) + value.substring(split);
         if (suffix.length() > 16) {
            suffix = suffix.substring(0, 16);
            if (suffix.charAt(suffix.length() - 1) == 167) {
               suffix = suffix.substring(0, suffix.length() - 1);
            }
         }
      }

      if (!prefix.equals(team.getPrefix())) {
         team.setPrefix(prefix);
      }

      if (!suffix.equals(team.getSuffix())) {
         team.setSuffix(suffix);
      }

   }
}
