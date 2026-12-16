package me.despical.oitc.events.spectator;

import me.despical.oitc.Main;
import me.despical.oitc.events.EventListener;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;

public class SpectatorEvents extends EventListener {
   public SpectatorEvents(Main plugin) {
      super(plugin);
   }

   @EventHandler
   public void onSpectatorTarget(EntityTargetEvent e) {
      if (e.getTarget() instanceof Player) {
         if (this.userManager.getUser((Player)e.getTarget()).isSpectator()) {
            e.setCancelled(true);
            e.setTarget((Entity)null);
         }

      }
   }

   @EventHandler
   public void onSpectatorTarget(EntityTargetLivingEntityEvent e) {
      if (e.getTarget() instanceof Player) {
         if (this.userManager.getUser((Player)e.getTarget()).isSpectator()) {
            e.setCancelled(true);
            e.setTarget((Entity)null);
         }

      }
   }

   @EventHandler
   public void onBlockPlace(BlockPlaceEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onBlockBreak(BlockBreakEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onDropItem(PlayerDropItemEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onBucketEmpty(PlayerBucketEmptyEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onInteract(PlayerInteractEntityEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onShear(PlayerShearEntityEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onConsume(PlayerItemConsumeEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onFoodLevelChange(FoodLevelChangeEvent event) {
      if (event.getEntity() instanceof Player) {
         Player player = (Player)event.getEntity();
         if (this.userManager.getUser(player).isSpectator()) {
            event.setCancelled(true);
         }

      }
   }

   @EventHandler
   public void onDamage(EntityDamageEvent event) {
      if (event.getEntity() instanceof Player) {
         Player player = (Player)event.getEntity();
         if (this.userManager.getUser(player).isSpectator() && this.arenaRegistry.isInArena(player)) {
            if (player.getLocation().getY() < (double)1.0F) {
               player.teleport(this.arenaRegistry.getArena(player).getRandomSpawnPoint());
            }

            event.setCancelled(true);
         }
      }
   }

   @EventHandler
   public void onDamageToPlayers(EntityDamageByEntityEvent event) {
      if (event.getDamager() instanceof Player) {
         Player player = (Player)event.getDamager();
         if (this.plugin.getUserManager().getUser(player).isSpectator()) {
            event.setCancelled(true);
         }

      }
   }

   @EventHandler
   public void onDamageByBlock(EntityDamageByBlockEvent event) {
      if (event.getEntity() instanceof Player) {
         Player player = (Player)event.getEntity();
         if (this.userManager.getUser(player).isSpectator()) {
            event.setCancelled(true);
         }

      }
   }

   @EventHandler
   public void onPickupItem(PlayerPickupItemEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }

   @EventHandler
   public void onInteract(PlayerInteractEvent event) {
      if (this.userManager.getUser(event.getPlayer()).isSpectator()) {
         event.setCancelled(true);
      }

   }
}
