package me.despical.oitc.user.data;

import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.user.User;
import org.bukkit.plugin.java.JavaPlugin;

public abstract class AbstractDatabase {
   protected static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);

   public abstract void saveStatistic(User var1, StatsStorage.StatisticType var2);

   public abstract void saveAllStatistic(User var1);

   public abstract void loadStatistics(User var1);

   public void shutdown() {
   }
}
