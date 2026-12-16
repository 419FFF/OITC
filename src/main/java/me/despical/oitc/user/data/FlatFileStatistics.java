package me.despical.oitc.user.data;

import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.user.User;
import org.bukkit.configuration.file.FileConfiguration;

public class FlatFileStatistics extends AbstractDatabase {
   private final FileConfiguration config;

   public FlatFileStatistics() {
      this.config = ConfigUtils.getConfig(plugin, "stats");
   }

   public void saveStatistic(User user, StatsStorage.StatisticType stat) {
      this.config.set(user.getUniqueId().toString() + "." + stat.getName(), user.getStat(stat));
      ConfigUtils.saveConfig(plugin, this.config, "stats");
   }

   public void saveAllStatistic(User user) {
      String uuid = user.getUniqueId().toString();

      for(StatsStorage.StatisticType stat : StatsStorage.StatisticType.values()) {
         if (stat.isPersistent()) {
            this.config.set(uuid + "." + stat.getName(), user.getStat(stat));
         }
      }

      ConfigUtils.saveConfig(plugin, this.config, "stats");
   }

   public void loadStatistics(User user) {
      String uuid = user.getUniqueId().toString();

      for(StatsStorage.StatisticType stat : StatsStorage.StatisticType.values()) {
         user.setStat(stat, this.config.getInt(uuid + "." + stat.getName()));
      }

   }
}
