package me.despical.oitc.arena;

import java.util.HashSet;
import java.util.List;
import me.clip.placeholderapi.PlaceholderAPI;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.api.events.game.OITCGameJoinAttemptEvent;
import me.despical.oitc.api.events.game.OITCGameLeaveAttemptEvent;
import me.despical.oitc.api.events.game.OITCGameStopEvent;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.arena.duos.TeamSelector;
import me.despical.oitc.arena.options.ArenaOption;
import me.despical.oitc.commons.miscellaneous.MiscUtils;
import me.despical.oitc.commons.miscellaneous.PlayerUtils;
import me.despical.oitc.commons.serializer.InventorySerializer;
import me.despical.oitc.handlers.ChatManager;
import me.despical.oitc.handlers.rewards.Reward;
import me.despical.oitc.user.User;
import me.despical.oitc.util.ArrowCleanup;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class ArenaManager {
   private static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
   private static final ChatManager chatManager;

   private ArenaManager() {
   }

   public static void joinAttempt(Player var0, Arena var1) {
      if (!OitcParty.intercept(var0, var1)) {
         OITCGameJoinAttemptEvent var2 = new OITCGameJoinAttemptEvent(var0, var1);
         plugin.getServer().getPluginManager().callEvent(var2);
         if (!var1.isReady()) {
            var0.sendMessage(chatManager.prefixedMessage("In-Game.Arena-Not-Configured"));
         } else if (var2.isCancelled()) {
            var0.sendMessage(chatManager.prefixedMessage("In-Game.Join-Cancelled-Via-API"));
         } else if (plugin.getArenaRegistry().isInArena(var0)) {
            var0.sendMessage(chatManager.prefixedMessage("In-Game.Already-Playing"));
         } else if (!var1.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING) || plugin.getLobbyManager() != null && plugin.getLobbyManager().isSet()) {
            User var3 = plugin.getUserManager().getUser(var0);
            if (!plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
               if (!plugin.getPermissionsManager().hasJoinPerm(var0, var1.getId())) {
                  var0.sendMessage(chatManager.prefixedMessage("In-Game.Join-No-Permission").replace("%permission%", plugin.getPermissionsManager().getJoinPerm().replace("<arena>", var1.getId())));
                  return;
               }
            } else if (plugin.getOption(ConfigPreferences.Option.DISABLE_SPECTATING_ON_BUNGEE) && var1.getArenaState() == ArenaState.IN_GAME && var3.isSpectator()) {
               var0.sendMessage(chatManager.prefixedMessage("In-Game.Spectating-Disabled-On-Bungee"));
               return;
            }

            if (var1.getArenaState() != ArenaState.RESTARTING) {
               if (var1.getPlayers().size() >= var1.getMaximumPlayers() && var1.getArenaState() == ArenaState.STARTING) {
                  String var4 = plugin.getPermissionsManager().getJoinFullPerm();
                  if (!var0.hasPermission(var4)) {
                     var0.sendMessage(chatManager.prefixedMessage("In-Game.Full-Game-No-Permission"));
                     return;
                  }

                  boolean var5 = false;

                  for(Player var7 : var1.getPlayers()) {
                     if (!var7.hasPermission(var4)) {
                        leaveAttempt(var7, var1);
                        var7.sendMessage(chatManager.prefixedMessage("In-Game.Messages.Lobby-Messages.You-Were-Kicked-For-Premium-Slot"));
                        var1.broadcastMessage(chatManager.prefixedFormattedMessage(var1, chatManager.message("In-Game.Messages.Lobby-Messages.Kicked-For-Premium-Slot"), var7));
                        var5 = true;
                        break;
                     }
                  }

                  if (!var5) {
                     var0.sendMessage(chatManager.prefixedMessage("In-Game.No-Slots-For-Premium"));
                     return;
                  }
               }

               if (plugin.getOption(ConfigPreferences.Option.INVENTORY_MANAGER_ENABLED)) {
                  InventorySerializer.saveInventoryToFile(plugin, var0);
               }

               var3.cacheScoreboard();
               var1.addPlayer(var0);
               var1.getScoreboardManager().createScoreboard(var0);
               var0.setLevel(0);
               var0.setExp(0.0F);
               var0.setFoodLevel(20);
               var0.getInventory().clear();
               var0.getInventory().setHeldItemSlot(0);
               var0.getInventory().setArmorContents((ItemStack[])null);
               var0.setGameMode(GameMode.ADVENTURE);
               ArenaUtils.hidePlayersOutsideTheGame(var0, var1);
               var3.addGameItem("leave-item");
               var3.resetStats();
               var3.heal();
               var3.updateAttackCooldown();
               if (var1.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING) && var0.isOp()) {
                  var3.addGameItem("force-start-item");
               }

               if (!var1.isArenaState(ArenaState.IN_GAME, ArenaState.ENDING)) {
                  var1.teleportToLobby(var0);
                  var1.getGameBar().doBarAction(var3, 1);
                  var1.showPlayers();
                  ArenaUtils.showPlayer(var0, var1);
                  if (var1.getMode() == ArenaMode.DUOS && var1.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING)) {
                     var1.duos().join(var0);
                     TeamSelector.give(var0, var1);
                  }

                  ArenaUtils.refreshTab(var1);
                  var1.getScoreboardManager().refresh();
                  chatManager.broadcastAction(var1, var3, ChatManager.ActionType.JOIN);
                  plugin.getSignManager().updateSigns();
               } else {
                  var3.setSpectator(true);
                  var3.addGameItems("leave-item", "settings-item");
                  var1.teleportToStartLocation(var0);
                  var0.sendMessage(chatManager.prefixedMessage("In-Game.You-Are-Spectator"));
                  var0.getActivePotionEffects().forEach((var1x) -> var0.removePotionEffect(var1x.getType()));
                  var0.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false));
                  var0.setAllowFlight(true);
                  var0.setFlying(true);
                  ArenaUtils.hidePlayer(var0, var1);
                  var1.getScoreboardManager().refresh();
                  ArenaUtils.refreshTab(var1);
                  if (ArenaUtils.shouldHide()) {
                     for(Player var9 : var1.getPlayers()) {
                        if (plugin.getUserManager().getUser(var9).isSpectator()) {
                           PlayerUtils.hidePlayer(var0, var9, plugin);
                        } else {
                           PlayerUtils.showPlayer(var0, var9, plugin);
                        }
                     }
                  }
               }
            }
         } else {
            var0.sendMessage(chatManager.prefixedRawMessage("&cThe lobby is not set yet. An admin has to run &e/oitc setlobby&c."));
         }

      }
   }

   public static void spectate(Player var0, Player var1) {
      if (var0.equals(var1)) {
         var0.sendMessage(chatManager.prefixedRawMessage("&cYou can't spectate yourself."));
      } else {
         Arena var2 = plugin.getArenaRegistry().getArena(var1);
         if (var2 != null && var2.isArenaState(ArenaState.IN_GAME, ArenaState.ENDING)) {
            if (plugin.getUserManager().getUser(var1).isSpectator()) {
               var0.sendMessage(chatManager.prefixedRawMessage("&c" + var1.getName() + " &cis spectating, not playing."));
            } else {
               User var3 = plugin.getUserManager().getUser(var0);
               Arena var4 = plugin.getArenaRegistry().getArena(var0);
               if (var4 != null && var4 != var2 && !var3.isSpectator()) {
                  var0.sendMessage(chatManager.prefixedRawMessage("&cLeave your game before spectating."));
               } else {
                  if (var4 != null && var4 != var2) {
                     leaveAttempt(var0, var4);
                  }

                  if (plugin.getArenaRegistry().getArena(var0) != var2) {
                     enterSpectator(var0, var2);
                  }

                  var0.setGameMode(GameMode.SPECTATOR);
                  var0.teleport(var1);
                  var0.setSpectatorTarget(var1);
                  var0.sendMessage(chatManager.prefixedRawMessage("&aSpectating &e" + var1.getName() + "&a. &7/oitc leave &asends you back to spawn."));
               }
            }
         } else {
            var0.sendMessage(chatManager.prefixedRawMessage("&c" + var1.getName() + " &cisn't in a match."));
         }
      }

   }

   private static void enterSpectator(Player var0, Arena var1) {
      User var2 = plugin.getUserManager().getUser(var0);
      if (plugin.getOption(ConfigPreferences.Option.INVENTORY_MANAGER_ENABLED)) {
         InventorySerializer.saveInventoryToFile(plugin, var0);
      }

      var2.cacheScoreboard();
      var1.addPlayer(var0);
      var1.getScoreboardManager().createScoreboard(var0);
      var0.setLevel(0);
      var0.setExp(0.0F);
      var0.setFoodLevel(20);
      var0.getInventory().clear();
      var0.getInventory().setHeldItemSlot(0);
      var0.getInventory().setArmorContents((ItemStack[])null);
      var0.getActivePotionEffects().forEach((var1x) -> var0.removePotionEffect(var1x.getType()));
      ArenaUtils.hidePlayersOutsideTheGame(var0, var1);
      var2.setSpectator(true);
      var2.addGameItems("leave-item", "settings-item");
      var2.resetStats();
      var2.heal();
      var0.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false));
      ArenaUtils.hidePlayer(var0, var1);
      var1.getScoreboardManager().refresh();
      ArenaUtils.refreshTab(var1);
      if (ArenaUtils.shouldHide()) {
         for(Player var4 : var1.getPlayers()) {
            if (plugin.getUserManager().getUser(var4).isSpectator()) {
               PlayerUtils.hidePlayer(var0, var4, plugin);
            } else {
               PlayerUtils.showPlayer(var0, var4, plugin);
            }
         }
      }

   }

   public static void leaveAttempt(Player var0, Arena var1) {
      leaveAttempt(var0, var1, false);
   }

   public static void leaveAttempt(Player var0, Arena var1, boolean var2) {
      OITCGameLeaveAttemptEvent var3 = new OITCGameLeaveAttemptEvent(var0, var1);
      plugin.getServer().getPluginManager().callEvent(var3);
      User var4 = plugin.getUserManager().getUser(var0);
      int var5 = var4.getStat(StatsStorage.StatisticType.LOCAL_KILLS);
      if (var5 > var4.getStat(StatsStorage.StatisticType.HIGHEST_SCORE)) {
         var4.setStat(StatsStorage.StatisticType.HIGHEST_SCORE, var5);
      }

      plugin.getUserManager().saveAllStatistic(var4);
      var1.removePlayer(var0);
      if (var1.getArenaState() == ArenaState.IN_GAME && !var4.isSpectator()) {
         boolean var6 = var1.getMode() == ArenaMode.DUOS ? var1.duos().elimination() && !var1.getPlayers().isEmpty() : var1.getPlayersLeft().size() == 1;
         if (var6) {
            stopGame(false, var1);
         }
      }

      var1.teleportToEndLocation(var0);
      chatManager.broadcastAction(var1, var4, ChatManager.ActionType.LEAVE);
      var4.heal();
      var4.resetAttackCooldown();
      var4.setSpectator(false);
      var1.getScoreboardManager().removeScoreboard(var0);
      var1.getGameBar().doBarAction(var4, 0);
      var4.removeScoreboard();
      var0.getInventory().clear();
      var0.getInventory().setArmorContents((ItemStack[])null);
      var0.setFoodLevel(20);
      var0.setLevel(0);
      var0.setExp(0.0F);
      var0.setFlying(false);
      var0.setAllowFlight(false);
      var0.getActivePotionEffects().forEach((var1x) -> var0.removePotionEffect(var1x.getType()));
      var0.setFlySpeed(0.1F);
      var0.setWalkSpeed(0.2F);
      var0.setFireTicks(0);
      var0.setSpectatorTarget((Entity)null);
      var0.setGameMode(GameMode.SURVIVAL);
      var0.getInventory().setHeldItemSlot(4);
      if (!var1.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING) && var1.getPlayers().isEmpty()) {
         var1.setArenaState(ArenaState.ENDING);
         var1.setTimer(0);
      }

      var1.teleportToEndLocation(var0);
      ArrowCleanup.clear(var0);
      ArenaUtils.showPlayersOutsideTheGame(var0, var1);
      if (!var2 && plugin.getOption(ConfigPreferences.Option.INVENTORY_MANAGER_ENABLED)) {
         InventorySerializer.loadInventory(plugin, var0);
      }

      if (!var2 && plugin.getConfig().getBoolean("Hub-Item.Enabled", true)) {
         var4.addGameItem("hub-item");
      }

      plugin.getUserManager().saveAllStatistic(var4);
      var1.getScoreboardManager().refresh();
      plugin.getSignManager().updateSigns();
   }

   public static void stopGame(boolean var0, final Arena var1) {
      OITCGameStopEvent var2 = new OITCGameStopEvent(var1, var0 ? OITCGameStopEvent.StopReason.COMMAND : OITCGameStopEvent.StopReason.DEFAULT);
      plugin.getServer().getPluginManager().callEvent(var2);
      var1.setArenaState(ArenaState.ENDING);
      if (var0) {
         var1.setTimer(2);
         var1.broadcastMessage(chatManager.prefixedMessage("in_game.messages.admin_messages.stopped_game"));
      } else {
         var1.setTimer(ArenaOption.LOBBY_ENDING_TIME.value());
         var1.showPlayers();
         String var3 = winnerLabel(var1);
         HashSet var4 = new HashSet();
         if (var1.getMode() != ArenaMode.DUOS) {
            for(Player var12 : var1.getPlayers()) {
               if (var3.equals(var12.getName())) {
                  var4.add(var12.getUniqueId());
               }
            }
         } else {
            for(ArenaTeam var6 : var1.duos().leaders()) {
               for(Player var8 : var6.online()) {
                  if (var1.getPlayers().contains(var8) && !plugin.getUserManager().getUser(var8).isSpectator()) {
                     var4.add(var8.getUniqueId());
                  }
               }
            }
         }

         for(final Player var13 : var1.getPlayers()) {
            var1.getScoreboardManager().stopAllScoreboards();
            User var14 = plugin.getUserManager().getUser(var13);
            if (var4.contains(var13.getUniqueId())) {
               var14.addStat(StatsStorage.StatisticType.WINS, 1);
               var14.performReward(Reward.RewardType.WIN);
               var14.sendTitle(chatManager.message("in_game.messages.game_end_messages.titles.win"), chatManager.message("in_game.messages.game_end_messages.subtitles.win").replace("%winner%", var3));
            } else {
               var14.sendTitle(chatManager.message("in_game.messages.game_end_messages.titles.lose"), chatManager.message("in_game.messages.game_end_messages.subtitles.lose").replace("%winner%", var3));
               if (!var14.isSpectator()) {
                  var14.addStat(StatsStorage.StatisticType.LOSES, 1);
                  var14.performReward(Reward.RewardType.LOSE);
               }
            }

            plugin.getUserManager().saveAllStatistic(var14);
            var13.getInventory().clear();

            for(String var9 : chatManager.getStringList("in_game.messages.game_end_messages.summary_message")) {
               MiscUtils.sendCenteredMessage(var13, formatSummaryPlaceholders(var9, var1, var13));
            }

            if (plugin.getConfig().getBoolean("Firework-When-Game-Ends", true)) {
               (new BukkitRunnable() {
                  private int i = 0;

                  public void run() {
                     if (this.i == 4 || !var1.getPlayers().contains(var13)) {
                        this.cancel();
                     }

                     MiscUtils.spawnRandomFirework(var1.getRandomSpawnPoint());
                     ++this.i;
                  }
               }).runTaskTimer(plugin, 30L, 30L);
            }
         }
      }

   }

   private static String winnerLabel(Arena var0) {
      if (var0.getMode() != ArenaMode.DUOS) {
         return var0.getScoreboardManager().getTopPlayerName(0);
      } else {
         List var1 = var0.duos().leaders();
         if (var1.isEmpty()) {
            return "Nobody";
         } else {
            StringBuilder var2 = new StringBuilder();

            for(int var3 = 0; var3 < var1.size(); ++var3) {
               if (var3 > 0) {
                  var2.append(ChatColor.GRAY).append(", ");
               }

               var2.append(var0.duos().label((ArenaTeam)var1.get(var3)));
            }

            return var2.toString();
         }
      }
   }

   private static int winnerScore(Arena var0, String var1) {
      if (var0.getMode() == ArenaMode.DUOS) {
         List var2 = var0.duos().leaders();
         return var2.isEmpty() ? 0 : ((ArenaTeam)var2.get(0)).score();
      } else {
         return StatsStorage.getUserStats(plugin.getServer().getPlayer(var1), StatsStorage.StatisticType.LOCAL_KILLS);
      }
   }

   private static String formatSummaryPlaceholders(String var0, Arena var1, Player var2) {
      String var3 = winnerLabel(var1);
      User var4 = plugin.getUserManager().getUser(var2);
      String var5 = var0.replace("%score%", StatsStorage.StatisticType.LOCAL_KILLS.from(var4));
      var5 = var5.replace("%deaths%", StatsStorage.StatisticType.LOCAL_DEATHS.from(var4));
      var5 = var5.replace("%rank%", Integer.toString(var1.getScoreboardManager().getRank(var2)));
      var5 = var5.replace("%winner%", var3);
      var5 = var5.replace("%winner_score%", Integer.toString(winnerScore(var1, var3)));
      if (chatManager.isPapiEnabled()) {
         var5 = PlaceholderAPI.setPlaceholders(var2, var5);
      }

      return var5;
   }

   static {
      chatManager = plugin.getChatManager();
   }
}
