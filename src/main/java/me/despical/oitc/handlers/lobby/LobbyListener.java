package me.despical.oitc.handlers.lobby;

import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaState;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public class LobbyListener implements Listener {
   private final Main plugin;

   public LobbyListener(Main plugin) {
      this.plugin = plugin;
      plugin.getServer().getPluginManager().registerEvents(this, plugin);
      plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
         public void run() {
            for(Player player : Bukkit.getOnlinePlayers()) {
               if (LobbyListener.this.isProtected(player)) {
                  if (player.getFoodLevel() != 20) {
                     player.setFoodLevel(20);
                  }

                  if (player.getSaturation() < 20.0F) {
                     player.setSaturation(20.0F);
                  }
               }
            }

         }
      }, 20L, 20L);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onDamage(EntityDamageEvent event) {
      if (event.getEntity() instanceof Player) {
         Player player = (Player)event.getEntity();
         if (this.isProtected(player)) {
            event.setCancelled(true);
            player.setFireTicks(0);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onHunger(FoodLevelChangeEvent event) {
      if (event.getEntity() instanceof Player) {
         Player player = (Player)event.getEntity();
         if (this.isProtected(player)) {
            event.setCancelled(true);
            event.setFoodLevel(20);
            player.setSaturation(20.0F);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = false
   )
   public void onBreak(BlockBreakEvent event) {
      if (!this.canBuild(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = false
   )
   public void onPlace(BlockPlaceEvent event) {
      if (!this.canBuild(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onMove(PlayerMoveEvent event) {
      LobbyManager lobby = this.plugin.getLobbyManager();
      if (lobby != null && lobby.isVoidTeleportEnabled() && event.getTo() != null) {
         if (!(event.getTo().getY() > (double)lobby.getVoidTeleportHeight())) {
            Player player = event.getPlayer();
            if (this.isProtected(player)) {
               Location location = lobby.getLobbyLocation();
               if (location != null) {
                  player.teleport(location);
               }

            }
         }
      }
   }

   private boolean isProtected(Player player) {
      LobbyManager lobby = this.plugin.getLobbyManager();
      if (lobby != null && lobby.isInLobbyWorld(player)) {
         Arena arena = this.plugin.getArenaRegistry().getArena(player);
         return arena == null || arena.getArenaState() != ArenaState.IN_GAME;
      } else {
         return false;
      }
   }

   private boolean canBuild(Player player) {
      return !this.isProtected(player) || player.getGameMode() == GameMode.CREATIVE;
   }
}
