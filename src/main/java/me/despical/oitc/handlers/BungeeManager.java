package me.despical.oitc.handlers;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import java.util.EnumMap;
import java.util.Map;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaRegistry;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.events.EventListener;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;

public class BungeeManager extends EventListener {
   private final String motd;
   private final String hubName;
   private final boolean motdEnabled;
   private final boolean shutdownWhenGameEnds;
   private final boolean connectToHub;
   private final Map<ArenaState, String> gameStates = new EnumMap(ArenaState.class);

   public BungeeManager(Main plugin) {
      super(plugin);
      FileConfiguration config = ConfigUtils.getConfig(plugin, "bungee");
      this.motd = plugin.getChatManager().coloredRawMessage(config.getString("MOTD.Message"));
      this.hubName = config.getString("Hub");
      this.motdEnabled = config.getBoolean("MOTD.Enabled");
      this.shutdownWhenGameEnds = config.getBoolean("Shutdown-When-Game-Ends");
      this.connectToHub = config.getBoolean("Connect-To-Hub");

      for(ArenaState state : ArenaState.values()) {
         this.gameStates.put(state, plugin.getChatManager().coloredRawMessage(config.getString("MOTD.Game-States." + state.getFormattedName())));
      }

      plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");
   }

   public void connectToHub(Player player) {
      if (this.connectToHub) {
         ByteArrayDataOutput out = ByteStreams.newDataOutput();
         out.writeUTF("Connect");
         out.writeUTF(this.hubName);
         player.sendPluginMessage(this.plugin, "BungeeCord", out.toByteArray());
      }
   }

   public boolean isShutdownWhenGameEnds() {
      return this.shutdownWhenGameEnds;
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void onServerListPing(ServerListPingEvent event) {
      if (this.motdEnabled) {
         ArenaRegistry arenaRegistry = this.plugin.getArenaRegistry();
         if (!arenaRegistry.getArenas().isEmpty()) {
            Arena bungeeArena = arenaRegistry.getBungeeArena();
            event.setMaxPlayers(bungeeArena.getMaximumPlayers());
            event.setMotd(this.motd.replace("%state%", (CharSequence)this.gameStates.get(bungeeArena.getArenaState())));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void onJoin(PlayerJoinEvent event) {
      ArenaRegistry arenaRegistry = this.plugin.getArenaRegistry();
      if (!arenaRegistry.getArenas().isEmpty()) {
         event.setJoinMessage("");
         this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> ArenaManager.joinAttempt(event.getPlayer(), arenaRegistry.getBungeeArena()), 1L);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void onQuit(PlayerQuitEvent event) {
      ArenaRegistry arenaRegistry = this.plugin.getArenaRegistry();
      if (!arenaRegistry.getArenas().isEmpty()) {
         event.setQuitMessage("");
         Player player = event.getPlayer();
         if (arenaRegistry.isInArena(player)) {
            ArenaManager.leaveAttempt(player, arenaRegistry.getBungeeArena());
         }

      }
   }
}
