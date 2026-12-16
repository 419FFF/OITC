package me.despical.oitc.arena;

import me.despical.oitc.Main;
import org.bukkit.plugin.java.JavaPlugin;

public enum ArenaState {
   WAITING_FOR_PLAYERS("Waiting"),
   STARTING("Starting"),
   IN_GAME("Playing"),
   ENDING("Ending"),
   RESTARTING("Restarting"),
   INACTIVE("Inactive");

   String formattedName;
   String defaultName;

   private ArenaState(String name) {
      Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
      this.defaultName = name;
      this.formattedName = plugin.getChatManager().message("formatted_arena_states." + name);
   }

   public String getDefaultName() {
      return this.defaultName;
   }

   public String getFormattedName() {
      return this.formattedName;
   }
}
