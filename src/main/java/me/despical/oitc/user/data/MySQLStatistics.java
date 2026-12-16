package me.despical.oitc.user.data;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.database.MysqlDatabase;
import me.despical.oitc.user.User;
import org.jetbrains.annotations.NotNull;

public class MySQLStatistics extends AbstractDatabase {
   private final String tableName;
   private final MysqlDatabase database;

   public MySQLStatistics() {
      this.tableName = ConfigUtils.getConfig(plugin, "mysql").getString("table", "oitc_stats");
      this.database = new MysqlDatabase(plugin, "mysql");
      plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
         try {
            Connection connection = this.database.getConnection();

            try {
               Statement statement = connection.createStatement();
               statement.executeUpdate(String.format("CREATE TABLE IF NOT EXISTS %s (`UUID` char(36) NOT NULL PRIMARY KEY,`name` varchar(32) NOT NULL,`kills` int(11) NOT NULL DEFAULT 0,`deaths` int(11) NOT NULL DEFAULT 0,`highestscore` int(11) NOT NULL DEFAULT 0,`gamesplayed` int(11) NOT NULL DEFAULT 0,`wins` int(11) NOT NULL DEFAULT 0,`loses` int(11) NOT NULL DEFAULT 0);", this.tableName));
            } catch (Throwable var5) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException exception) {
            exception.printStackTrace();
         }

      });
   }

   public void saveStatistic(@NotNull User user, StatsStorage.StatisticType statisticType) {
      plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> this.database.executeUpdate(String.format("UPDATE %s SET %s=%d WHERE UUID='%s';", this.tableName, statisticType.getName(), user.getStat(statisticType), user.getUniqueId().toString())));
   }

   public void saveAllStatistic(@NotNull User user) {
      StringBuilder builder = new StringBuilder(" SET ");

      for(StatsStorage.StatisticType stat : StatsStorage.StatisticType.values()) {
         if (stat.isPersistent()) {
            String name = stat.getName();
            int value = user.getStat(stat);
            if (builder.toString().equalsIgnoreCase(" SET ")) {
               builder.append(name).append("=").append(value);
            }

            builder.append(", ").append(name).append("=").append(value);
         }
      }

      String update = builder.toString();
      plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> this.database.executeUpdate(String.format("UPDATE %s%s WHERE UUID='%s';", this.tableName, update, user.getUniqueId().toString())));
   }

   public void loadStatistics(@NotNull User user) {
      String uuid = user.getUniqueId().toString();
      plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
         try {
            Connection connection = this.database.getConnection();

            try {
               Statement statement = connection.createStatement();
               ResultSet result = statement.executeQuery(String.format("SELECT * from %s WHERE UUID='%s';", this.tableName, uuid));
               if (result.next()) {
                  for(StatsStorage.StatisticType stat : StatsStorage.StatisticType.values()) {
                     if (stat.isPersistent()) {
                        user.setStat(stat, result.getInt(stat.getName()));
                     }
                  }
               } else {
                  statement.executeUpdate(String.format("INSERT INTO %s (UUID,name) VALUES ('%s','%s');", this.tableName, uuid, user.getName()));

                  for(StatsStorage.StatisticType stat : StatsStorage.StatisticType.values()) {
                     if (stat.isPersistent()) {
                        user.setStat(stat, 0);
                     }
                  }
               }
            } catch (Throwable var11) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException exception) {
            exception.printStackTrace();
         }

      });
   }

   public void shutdown() {
      this.database.shutdownConnPool();
   }

   public @NotNull String getTableName() {
      return this.tableName;
   }

   public @NotNull MysqlDatabase getDatabase() {
      return this.database;
   }
}
