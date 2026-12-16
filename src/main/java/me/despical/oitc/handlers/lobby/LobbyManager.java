package me.despical.oitc.handlers.lobby;

import me.despical.oitc.Main;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.serializer.LocationSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class LobbyManager {
   private final Main plugin;
   private Location lobbyLocation;
   private boolean voidTeleportEnabled;
   private int voidTeleportHeight;

   public LobbyManager(Main plugin) {
      this.plugin = plugin;
      this.reload();
   }

   public void reload() {
      FileConfiguration config = this.config();
      this.lobbyLocation = LocationSerializer.fromString(config.getString("Location", ""));
      this.voidTeleportEnabled = config.getBoolean("Void-Teleport.Enabled", true);
      this.voidTeleportHeight = config.getInt("Void-Teleport.Height", 0);
      if (this.isSet()) {
         Bukkit.getScheduler().runTask(this.plugin, new Runnable() {
            public void run() {
               LobbyManager.this.applyWorldSpawn();
            }
         });
      }

   }

   public boolean isSet() {
      return this.getLobbyLocation() != null;
   }

   public Location getLobbyLocation() {
      if (this.lobbyLocation == null || this.lobbyLocation.getWorld() == null) {
         this.lobbyLocation = LocationSerializer.fromString(this.config().getString("Location", ""));
      }

      return this.lobbyLocation == null ? null : this.lobbyLocation.clone();
   }

   public String getWorldName() {
      Location location = this.getLobbyLocation();
      return location != null && location.getWorld() != null ? location.getWorld().getName() : "";
   }

   public boolean isInLobbyWorld(Player player) {
      Location location = this.getLobbyLocation();
      return location != null && player != null && player.getWorld() != null && player.getWorld().equals(location.getWorld());
   }

   public boolean isVoidTeleportEnabled() {
      return this.voidTeleportEnabled;
   }

   public int getVoidTeleportHeight() {
      return this.voidTeleportHeight;
   }

   public void applyWorldSpawn() {
      Location location = this.getLobbyLocation();
      if (location != null && location.getWorld() != null) {
         location.getWorld().setSpawnLocation(location.getBlockX(), location.getBlockY(), location.getBlockZ());
      }
   }

   public boolean setLobbyLocation(Location location) {
      if (location != null && location.getWorld() != null) {
         this.lobbyLocation = location.clone();
         FileConfiguration config = this.config();
         config.set("Location", LocationSerializer.toString(this.lobbyLocation));
         ConfigUtils.saveConfig(this.plugin, config, "lobby");
         this.applyWorldSpawn();
         return true;
      } else {
         return false;
      }
   }

   private FileConfiguration config() {
      return ConfigUtils.getConfig(this.plugin, "lobby");
   }
}
