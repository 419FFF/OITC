package me.despical.oitc.events;

import me.clip.placeholderapi.PlaceholderAPI;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.commons.compat.Titles;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.miscellaneous.AttributeUtils;
import me.despical.oitc.commons.miscellaneous.PlayerUtils;
import me.despical.oitc.commons.serializer.InventorySerializer;
import me.despical.oitc.commons.util.Collections;
import me.despical.oitc.handlers.lobby.LogoutLocation;
import me.despical.oitc.handlers.rewards.Reward;
import me.despical.oitc.user.User;
import me.despical.oitc.util.Utils;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.EntityEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerLoginEvent.Result;
import org.bukkit.potion.PotionEffectType;

public class Events extends EventListener {
   public Events(Main var1) {
      super(var1);
   }

   @EventHandler
   public void onLogin(PlayerLoginEvent var1) {
      if (this.plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED) && var1.getResult() == Result.KICK_WHITELIST && var1.getPlayer().hasPermission(this.plugin.getPermissionsManager().getJoinPerm())) {
         var1.setResult(Result.ALLOWED);
      }

   }

   @EventHandler
   public void onJoin(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();
      this.userManager.addUser(var2);
      if (!this.plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
         this.sendToLobby(var2);
         this.giveHubItem(var2);
      }

      if (this.plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
         this.arenaRegistry.getBungeeArena().teleportToLobby(var2);
      } else {
         for(Player var4 : this.plugin.getServer().getOnlinePlayers()) {
            if (this.arenaRegistry.isInArena(var4)) {
               PlayerUtils.hidePlayer(var4, var2, this.plugin);
               PlayerUtils.hidePlayer(var2, var4, this.plugin);
            }
         }

         if (this.plugin.getOption(ConfigPreferences.Option.INVENTORY_MANAGER_ENABLED)) {
            InventorySerializer.loadInventory(this.plugin, var2);
         }
      }

   }

   @EventHandler
   public void onLobbyDamage(EntityDamageEvent var1) {
      if (var1.getEntity() instanceof Player) {
         Player var2 = (Player)var1.getEntity();
         Arena var3 = this.arenaRegistry.getArena(var2);
         if (var3 != null && var3.getArenaState() != ArenaState.IN_GAME) {
            var1.setCancelled(true);
            var2.setFireTicks(0);
         }
      }

   }

   @EventHandler
   public void onQuit(PlayerQuitEvent var1) {
      this.handleQuit(var1.getPlayer());
   }

   @EventHandler
   public void onKick(PlayerKickEvent var1) {
      this.handleQuit(var1.getPlayer());
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void onLoginSpawnLobby(PlayerLoginEvent var1) {
      if (var1.getResult() == Result.ALLOWED) {
         Location var2 = this.lobby();
         if (var2 != null) {
            LogoutLocation.apply(var1.getPlayer(), var2);
         }
      }

   }

   private void handleQuit(Player var1) {
      Arena var2 = this.arenaRegistry.getArena(var1);
      if (var2 != null) {
         ArenaManager.leaveAttempt(var1, var2, true);
      }

      this.userManager.removeUser(var1);
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void onQuitSaveLobby(PlayerQuitEvent var1) {
      Location var2 = this.lobby();
      if (var2 != null) {
         LogoutLocation.apply(var1.getPlayer(), var2);
      }

   }

   private void sendToLobby(Player var1) {
      this.teleportLobby(var1);
      long[] var2 = new long[]{1L, 15L};

      for(long var6 : var2) {
         this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> this.teleportLobby(var1), var6);
      }

   }

   private void giveHubItem(Player var1) {
      if (var1 != null && var1.isOnline() && !this.arenaRegistry.isInArena(var1) && this.plugin.getConfig().getBoolean("Hub-Item.Enabled", true)) {
         User var2 = this.userManager.getUser(var1);
         if (var2 != null) {
            var2.addGameItem("hub-item");
         }
      }

   }

   private void teleportLobby(Player var1) {
      if (var1.isOnline() && this.arenaRegistry.getArena(var1) == null) {
         Location var2 = this.lobby();
         if (var2 != null) {
            var1.teleport(var2);
            var1.setFallDistance(0.0F);
            this.giveHubItem(var1);
         }
      }

   }

   private boolean creativeInLobby(Player var1) {
      if (var1.getGameMode() != GameMode.CREATIVE) {
         return false;
      } else {
         Arena var2 = this.arenaRegistry.getArena(var1);
         return var2 == null || var2.getArenaState() != ArenaState.IN_GAME;
      }
   }

   private Location lobby() {
      return this.plugin.getLobbyManager() != null && this.plugin.getLobbyManager().isSet() ? this.plugin.getLobbyManager().getLobbyLocation() : null;
   }

   @EventHandler
   public void onCommandExecute(PlayerCommandPreprocessEvent var1) {
      if (this.arenaRegistry.isInArena(var1.getPlayer()) && this.plugin.getOption(ConfigPreferences.Option.BLOCK_COMMANDS)) {
         for(String var3 : this.plugin.getConfig().getStringList("Whitelisted-Commands")) {
            if (var1.getMessage().contains(var3)) {
               return;
            }
         }

         if (!var1.getPlayer().hasPermission("oitc.admin") && !Collections.contains(var1.getMessage(), "/oneinthechamber", "/oitc", "/oitc leave", "/oitc stats")) {
            var1.setCancelled(true);
            var1.getPlayer().sendMessage(this.chatManager.prefixedMessage("In-Game.Only-Command-Ingame-Is-Leave"));
         }
      }

   }

   @EventHandler
   public void onInGameInteract(PlayerInteractEvent var1) {
      if (this.arenaRegistry.isInArena(var1.getPlayer()) && var1.getClickedBlock() != null) {
         var1.setCancelled(Collections.contains(var1.getClickedBlock().getType(), XMaterial.PAINTING.parseMaterial(), XMaterial.FLOWER_POT.parseMaterial()));
      }

   }

   @EventHandler
   public void onInGameBedEnter(PlayerBedEnterEvent var1) {
      if (this.arenaRegistry.isInArena(var1.getPlayer())) {
         var1.setCancelled(true);
      }

   }

   @EventHandler
   public void onFoodLevelChange(FoodLevelChangeEvent var1) {
      if (var1.getEntity().getType() == EntityType.PLAYER && this.arenaRegistry.isInArena((Player)var1.getEntity())) {
         var1.setFoodLevel(20);
         var1.setCancelled(true);
      }

   }

   @EventHandler
   public void onBlockBreak(BlockBreakEvent var1) {
      if (this.arenaRegistry.isInArena(var1.getPlayer()) && !this.creativeInLobby(var1.getPlayer())) {
         var1.setCancelled(true);
      }

   }

   @EventHandler
   public void onBuild(BlockPlaceEvent var1) {
      if (this.arenaRegistry.isInArena(var1.getPlayer()) && !this.creativeInLobby(var1.getPlayer())) {
         var1.setCancelled(true);
      }

   }

   @EventHandler
   public void onHangingBreak(HangingBreakByEntityEvent var1) {
      if (var1.getEntity() instanceof ItemFrame || var1.getEntity() instanceof Painting) {
         if (var1.getRemover() instanceof Player && this.arenaRegistry.isInArena((Player)var1.getRemover())) {
            var1.setCancelled(true);
            return;
         }

         if (!(var1.getRemover() instanceof Arrow)) {
            return;
         }

         Arrow var2 = (Arrow)var1.getRemover();
         if (var2.getShooter() instanceof Player && this.arenaRegistry.isInArena((Player)var2.getShooter())) {
            var1.setCancelled(true);
         }
      }

   }

   @EventHandler
   public void onDamageEntity(EntityDamageByEntityEvent var1) {
      if (var1.getEntity() instanceof Player && var1.getDamager() instanceof Player) {
         Player var2 = (Player)var1.getEntity();
         Player var3 = (Player)var1.getDamager();
         if (this.arenaRegistry.isInArena(var2) && this.arenaRegistry.isInArena(var3)) {
            Arena var4 = this.arenaRegistry.getArena(var2);
            if (var4 != null && var4.duos().together(var2, var3)) {
               var1.setCancelled(true);
               return;
            }

            User var5 = this.plugin.getUserManager().getUser(var2);
            if (var5.getCooldown("respawn_protection") > (double)0.0F) {
               var1.setDamage((double)0.0F);
               var1.setCancelled(true);
            }
         }
      }

   }

   @EventHandler
   public void onArrowDamage(EntityDamageByEntityEvent var1) {
      if (var1.getEntity() instanceof Player && var1.getDamager() instanceof Arrow) {
         Player var2 = (Player)var1.getEntity();
         Arrow var3 = (Arrow)var1.getDamager();
         if (var3.getShooter() instanceof Player) {
            Player var4 = (Player)var3.getShooter();
            if (this.arenaRegistry.isInArena(var2) && this.arenaRegistry.isInArena(var4)) {
               if (!var2.getUniqueId().equals(var4.getUniqueId())) {
                  Arena var5 = this.arenaRegistry.getArena(var2);
                  if (var5 != null && var5.duos().together(var2, var4)) {
                     var1.setCancelled(true);
                     this.plugin.getGameItemManager().giveArrow(var4, var5);
                     return;
                  }

                  User var6 = this.plugin.getUserManager().getUser(var2);
                  if (var6.getCooldown("respawn_protection") > (double)0.0F) {
                     var1.setCancelled(true);
                     return;
                  }

                  var1.setDamage((double)100.0F);
               } else {
                  var1.setCancelled(true);
               }
            }
         }
      }

   }

   @EventHandler
   public void onDeath(PlayerDeathEvent var1) {
      Player var2 = var1.getEntity();
      Arena var3 = this.arenaRegistry.getArena(var1.getEntity());
      if (var3 != null) {
         var1.setDeathMessage("");
         var1.getDrops().clear();
         var1.setDroppedExp(0);
         var1.getEntity().getLocation().getWorld().playEffect(var1.getEntity().getLocation(), Effect.STEP_SOUND, Material.REDSTONE_BLOCK);
         var1.getEntity().playEffect(EntityEffect.HURT);
         User var4 = this.userManager.getUser(var2);
         var4.setStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK, 0);
         var4.addStat(StatsStorage.StatisticType.LOCAL_DEATHS, 1);
         var4.addStat(StatsStorage.StatisticType.DEATHS, 1);
         var4.performReward(Reward.RewardType.DEATH);
         var4.setCooldown("respawn_protection", (double)this.plugin.getConfig().getInt("Respawn-Protection.Invulnerable"));
         this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> var2.spigot().respawn(), 5L);
         Player var5 = var2.getKiller();
         if (var5 == null) {
            var3.broadcastMessage(this.chatManager.prefixedMessage("in_game.messages.unknown_death").replace("%player%", var2.getName()));
            var3.getScoreboardManager().refresh();
         } else {
            User var6 = this.userManager.getUser(var2.getKiller());
            var6.sendTitle("", this.chatManager.message("in_game.messages.score_subtitle"));
            var6.addStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK, 1);
            var6.addStat(StatsStorage.StatisticType.LOCAL_KILLS, 1);
            var6.addStat(StatsStorage.StatisticType.KILLS, 1);
            var6.performReward(Reward.RewardType.KILL);
            if (this.plugin.getOption(ConfigPreferences.Option.HEAL_ON_KILL)) {
               AttributeUtils.healPlayer(var5);
            }

            int var7 = var6.getStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK);
            if (var7 == 1) {
               var3.broadcastMessage(this.chatManager.prefixedFormattedMessage(var3, this.chatManager.message("in_game.messages.death").replace("%killer%", var2.getKiller().getName()), var2));
            } else {
               var3.broadcastMessage(this.chatManager.prefixedFormattedMessage(var3, this.chatManager.getStreakMessage(var7).replace("%killer%", var2.getKiller().getName()), var2));
            }

            this.plugin.getGameItemManager().giveArrow(var5, var3);
            var3.getScoreboardManager().refresh();
            int var8 = this.plugin.getConfig().getInt("Winning-Score", 25);
            if (var3.getMode() == ArenaMode.DUOS) {
               ArenaTeam var9 = var3.duos().team(var5);
               if (var9 != null && var9.score() >= var8) {
                  ArenaManager.stopGame(false, var3);
               }
            } else if (StatsStorage.getUserStats(var5, StatsStorage.StatisticType.LOCAL_KILLS) == var8) {
               ArenaManager.stopGame(false, var3);
            }
         }
      }

   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onRespawn(PlayerRespawnEvent var1) {
      Player var2 = var1.getPlayer();
      Arena var3 = this.arenaRegistry.getArena(var2);
      if (var3 != null && var3.getArenaState() == ArenaState.IN_GAME) {
         var1.setRespawnLocation(var3.getRandomSpawnPoint());
         int var5 = this.plugin.getConfig().getInt("Respawn-Protection.Invisibility");
         if (var5 != 0) {
            this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> Utils.addPotionEffect(var2, PotionEffectType.INVISIBILITY, var5, 0), 1L);
         }

         Titles.sendTitle(var2, 10, 40, 10, "", this.chatManager.message("in_game.messages.death_subtitle"));
         this.plugin.getGameItemManager().giveKit(var2, var3);
         var3.duos().dress(var2);
      } else {
         Location var4 = this.lobby();
         this.plugin.getServer().getScheduler().runTask(this.plugin, () -> this.giveHubItem(var2));
         if (var4 != null) {
            var1.setRespawnLocation(var4);
         }
      }

   }

   @EventHandler
   public void onHealthRegen(EntityRegainHealthEvent var1) {
      if (var1.getEntity() instanceof Player && this.arenaRegistry.isInArena((Player)var1.getEntity()) && !this.plugin.getOption(ConfigPreferences.Option.REGEN_ENABLED)) {
         var1.setCancelled(true);
      }

   }

   @EventHandler
   public void onInteractWithArmorStand(PlayerArmorStandManipulateEvent var1) {
      if (this.arenaRegistry.isInArena(var1.getPlayer())) {
         var1.setCancelled(true);
      }

   }

   @EventHandler
   public void onItemMove(InventoryClickEvent var1) {
      if (var1.getWhoClicked() instanceof Player) {
         Player var2 = (Player)var1.getWhoClicked();
         if (this.userManager.getUser(var2).getArena() != null && (var1.getView().getType() == InventoryType.CRAFTING || var1.getView().getType() == InventoryType.PLAYER)) {
            var1.setResult(org.bukkit.event.Event.Result.DENY);
         }
      }

   }

   @EventHandler
   public void playerCommandExecution(PlayerCommandPreprocessEvent var1) {
      if (this.plugin.getOption(ConfigPreferences.Option.ENABLE_SHORT_COMMANDS)) {
         Player var2 = var1.getPlayer();
         if (var1.getMessage().equalsIgnoreCase("/start")) {
            var2.performCommand("oitc forcestart");
            var1.setCancelled(true);
            return;
         }

         if (var1.getMessage().equalsIgnoreCase("/leave")) {
            var2.performCommand("oitc leave");
            var1.setCancelled(true);
         }
      }

   }

   @EventHandler
   public void onFallDamage(EntityDamageEvent var1) {
      if (var1.getEntity() instanceof Player) {
         Player var2 = (Player)var1.getEntity();
         if (this.arenaRegistry.isInArena(var2) && var1.getCause().equals(DamageCause.FALL)) {
            if (this.plugin.getOption(ConfigPreferences.Option.DISABLE_FALL_DAMAGE)) {
               return;
            }

            var1.setCancelled(true);
         }
      }

   }

   @EventHandler
   public void onPickupItem(PlayerPickupItemEvent var1) {
      if (!this.plugin.getOption(ConfigPreferences.Option.ENABLE_ARROW_PICKUPS) && this.arenaRegistry.isInArena(var1.getPlayer())) {
         var1.setCancelled(true);
         var1.getItem().remove();
      }

   }

   @EventHandler
   public void onDrop(PlayerDropItemEvent var1) {
      if (this.arenaRegistry.isInArena(var1.getPlayer())) {
         var1.setCancelled(true);
      }

   }

   @EventHandler
   public void onChatInGame(AsyncPlayerChatEvent var1) {
      Player var2 = var1.getPlayer();
      Arena var3 = this.arenaRegistry.getArena(var2);
      if (var3 == null) {
         if (!this.plugin.getOption(ConfigPreferences.Option.DISABLE_SEPARATE_CHAT)) {
            this.arenaRegistry.getArenas().forEach((var1x) -> var1x.getPlayers().forEach((var1xx) -> var1.getRecipients().remove(var1xx)));
         }
      } else if (this.plugin.getOption(ConfigPreferences.Option.CHAT_FORMAT_ENABLED)) {
         String var4 = this.formatChatPlaceholders(this.chatManager.message("In-Game.Game-Chat-Format"), var2, var1.getMessage());
         if (!this.plugin.getOption(ConfigPreferences.Option.DISABLE_SEPARATE_CHAT)) {
            var1.setCancelled(true);
            boolean var5 = this.userManager.getUser(var2).isSpectator();

            for(Player var7 : var3.getPlayers()) {
               if (!var5 || !var3.getPlayersLeft().contains(var7)) {
                  var7.sendMessage(var5 ? this.formatChatPlaceholders(this.chatManager.message("In-Game.Game-Death-Format"), var2, var4) : var4);
               }
            }

            this.plugin.getServer().getConsoleSender().sendMessage(var4);
         } else {
            var1.setMessage(var4);
         }
      }

   }

   private String formatChatPlaceholders(String var1, Player var2, String var3) {
      String var4 = var2.getName();
      Arena var5 = this.arenaRegistry.getArena(var2);
      if (var5 != null) {
         ArenaTeam var6 = var5.duos().team(var2);
         if (var6 != null) {
            var4 = var6.color().code() + var4 + "&7";
         }
      }

      String var7 = var1.replace("%player%", var4);
      var7 = var7.replace("%message%", ChatColor.stripColor(var3));
      if (this.chatManager.isPapiEnabled()) {
         var7 = PlaceholderAPI.setPlaceholders(var2, var7);
      }

      return this.chatManager.coloredRawMessage(var7);
   }
}
