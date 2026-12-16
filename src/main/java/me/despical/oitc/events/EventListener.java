package me.despical.oitc.events;

import me.despical.oitc.Main;
import me.despical.oitc.arena.ArenaRegistry;
import me.despical.oitc.events.spectator.SpectatorEvents;
import me.despical.oitc.events.spectator.SpectatorItemEvents;
import me.despical.oitc.handlers.ChatManager;
import me.despical.oitc.user.UserManager;
import org.bukkit.event.Listener;

public abstract class EventListener implements Listener {
   protected final Main plugin;
   protected final ArenaRegistry arenaRegistry;
   protected final ChatManager chatManager;
   protected final UserManager userManager;

   public EventListener(Main plugin) {
      this.plugin = plugin;
      this.arenaRegistry = plugin.getArenaRegistry();
      this.chatManager = plugin.getChatManager();
      this.userManager = plugin.getUserManager();
      this.plugin.getServer().getPluginManager().registerEvents(this, plugin);
   }

   public static void registerEvents(Main plugin) {
      Class<?>[] listeners = new Class[]{SpectatorEvents.class, Events.class, SpectatorItemEvents.class, GameItemEvents.class};

      try {
         for(Class<?> listenerAdapter : listeners) {
            listenerAdapter.getConstructor(Main.class).newInstance(plugin);
         }
      } catch (Exception exception) {
         exception.printStackTrace();
      }

   }
}
