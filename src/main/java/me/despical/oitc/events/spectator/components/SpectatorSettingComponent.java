package me.despical.oitc.events.spectator.components;

import me.despical.inventoryframework.pane.StaticPane;
import me.despical.oitc.Main;
import me.despical.oitc.events.spectator.SpectatorSettingsMenu;
import org.bukkit.plugin.java.JavaPlugin;

public interface SpectatorSettingComponent {
   Main plugin = (Main)JavaPlugin.getPlugin(Main.class);

   void registerComponent(SpectatorSettingsMenu var1, StaticPane var2);
}
