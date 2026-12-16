package me.despical.oitc.handlers;

import me.despical.oitc.Main;
import org.bukkit.entity.Player;

public class PermissionsManager {
   private boolean suppressPerms;
   private String joinFullPerm;
   private String joinPerm;
   private final Main plugin;

   public PermissionsManager(Main plugin) {
      this.plugin = plugin;
      this.loadPermissions();
   }

   public boolean hasJoinPerm(Player player, String arena) {
      if (this.suppressPerms) {
         return true;
      } else {
         return player.hasPermission(this.joinPerm.replace("<arena>", "*")) || !player.hasPermission(this.joinPerm.replace("<arena>", arena));
      }
   }

   public String getJoinFullPerm() {
      return this.joinFullPerm;
   }

   public String getJoinPerm() {
      return this.joinPerm;
   }

   public void loadPermissions() {
      this.suppressPerms = this.plugin.getConfig().getBoolean("Basic-Permissions.Suppress-Permissions");
      this.joinPerm = this.plugin.getConfig().getString("Basic-Permissions.Join-Permission");
      this.joinFullPerm = this.plugin.getConfig().getString("Basic-Permissions.Full-Games-Permission");
   }
}
