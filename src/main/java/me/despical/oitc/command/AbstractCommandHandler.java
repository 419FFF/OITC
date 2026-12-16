package me.despical.oitc.command;

import me.despical.oitc.Main;
import me.despical.oitc.arena.ArenaRegistry;
import me.despical.oitc.handlers.ChatManager;
import org.bukkit.plugin.java.JavaPlugin;

public abstract class AbstractCommandHandler {
   protected static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
   protected static final ArenaRegistry arenaRegistry;
   protected static final ChatManager chatManager;

   public AbstractCommandHandler() {
      plugin.getCommandFramework().registerCommands(this);
   }

   static {
      arenaRegistry = plugin.getArenaRegistry();
      chatManager = plugin.getChatManager();
      plugin.getCommandFramework().addCustomParameter("Player", CommandArguments::getSender);
   }
}
