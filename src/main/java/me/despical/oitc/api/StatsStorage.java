package me.despical.oitc.api;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import me.despical.oitc.Main;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.sorter.SortUtils;
import me.despical.oitc.user.User;
import me.despical.oitc.user.data.MySQLStatistics;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class StatsStorage {
   private static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);

   public static Map<UUID, Integer> getStats(StatisticType stat) {
      if (plugin.getUserManager().getDatabase() instanceof MySQLStatistics) {
         MySQLStatistics mySQLManager = (MySQLStatistics)plugin.getUserManager().getDatabase();

         try {
            Connection connection = mySQLManager.getDatabase().getConnection();

            Object var6;
            try {
               Statement statement = connection.createStatement();
               ResultSet set = statement.executeQuery("SELECT UUID, " + stat.name + " FROM " + mySQLManager.getTableName() + " ORDER BY " + stat.name);
               Map<UUID, Integer> column = new LinkedHashMap();

               while(set.next()) {
                  column.put(UUID.fromString(set.getString("UUID")), set.getInt(stat.name));
               }

               var6 = column;
            } catch (Throwable var8) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (connection != null) {
               connection.close();
            }

            return (Map<UUID, Integer>)var6;
         } catch (SQLException exception) {
            exception.printStackTrace();
            return null;
         }
      } else {
         FileConfiguration config = ConfigUtils.getConfig(plugin, "stats");
         Map<UUID, Integer> stats = (Map)config.getKeys(false).stream().collect(Collectors.toMap(UUID::fromString, (string) -> config.getInt(string + "." + stat.name), (a, b) -> b));
         return SortUtils.<UUID, Integer>sortByValue(stats);
      }
   }

   public static int getUserStats(Player player, StatisticType statisticType) {
      return plugin.getUserManager().getUser(player).getStat(statisticType);
   }

   public static enum StatisticType {
      DEATHS("deaths"),
      GAMES_PLAYED("gamesplayed"),
      HIGHEST_SCORE("highestscore"),
      KILLS("kills"),
      LOSES("loses"),
      WINS("wins"),
      LOCAL_DEATHS("local_deaths", false),
      LOCAL_KILLS("local_kills", false),
      LOCAL_KILL_STREAK("local_kill_streak", false);

      private final String name;
      private final boolean persistent;

      private StatisticType(String name) {
         this(name, true);
      }

      private StatisticType(String name, boolean persistent) {
         this.name = name;
         this.persistent = persistent;
      }

      public String from(User user) {
         return Integer.toString(user.getStat(this));
      }

      public String getName() {
         return this.name;
      }

      public boolean isPersistent() {
         return this.persistent;
      }
   }
}
