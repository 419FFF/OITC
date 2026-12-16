package me.despical.oitc.arena.options;

import me.despical.oitc.Main;
import org.bukkit.plugin.java.JavaPlugin;

public enum ArenaOption {
   TIMER(45),
   MINIMUM_PLAYERS(2),
   MAXIMUM_PLAYERS(10),
   LOBBY_WAITING_TIME("Time-Settings.Lobby-Waiting-Time", 45),
   LOBBY_STARTING_TIME("Time-Settings.Lobby-Starting-Time", 16),
   LOBBY_ENDING_TIME("Time-Settings.Ending-Time", 6),
   GAMEPLAY_TIME("Time-Settings.Default-Gameplay-Time", 600);

   private final int defaultValue;

   private ArenaOption(int defaultValue) {
      this.defaultValue = defaultValue;
   }

   private ArenaOption(String path, int defaultValue) {
      Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
      this.defaultValue = Math.max(0, plugin.getConfig().getInt(path, defaultValue));
   }

   public int value() {
      return this.defaultValue;
   }
}
