package me.despical.oitc.handlers;

import me.despical.oitc.Main;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.WorldLoadEvent;

public class ClearWeather implements Listener {
   private static final int CLEAR_DURATION = 72000;
   private final Main plugin;

   public ClearWeather(Main plugin) {
      this.plugin = plugin;
      plugin.getServer().getPluginManager().registerEvents(this, plugin);
      this.keepClear();
      plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
         public void run() {
            ClearWeather.this.keepClear();
         }
      }, 10L, 10L);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onWeather(WeatherChangeEvent event) {
      if (event.toWeatherState()) {
         event.setCancelled(true);
         event.getWorld().setWeatherDuration(72000);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onThunder(ThunderChangeEvent event) {
      if (event.toThunderState()) {
         event.setCancelled(true);
         event.getWorld().setThunderDuration(0);
      }
   }

   @EventHandler
   public void onWorldLoad(WorldLoadEvent event) {
      this.forceClear(event.getWorld());
   }

   private void keepClear() {
      for(World world : Bukkit.getWorlds()) {
         this.forceClear(world);
      }

   }

   private void forceClear(World world) {
      if (world != null) {
         if (world.isThundering()) {
            world.setThundering(false);
         }

         if (world.hasStorm()) {
            world.setStorm(false);
         }

         if (world.getThunderDuration() > 0) {
            world.setThunderDuration(0);
         }

         if (world.getWeatherDuration() != 72000) {
            world.setWeatherDuration(72000);
         }

      }
   }
}
