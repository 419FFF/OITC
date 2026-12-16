package me.despical.oitc.arena;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.api.events.game.OITCGameStartEvent;
import me.despical.oitc.api.events.game.OITCGameStateChangeEvent;
import me.despical.oitc.arena.duos.Duos;
import me.despical.oitc.arena.duos.TeamSelector;
import me.despical.oitc.arena.managers.GameBarManager;
import me.despical.oitc.arena.managers.ScoreboardManager;
import me.despical.oitc.arena.options.ArenaOption;
import me.despical.oitc.commons.miscellaneous.PlayerUtils;
import me.despical.oitc.commons.serializer.InventorySerializer;
import me.despical.oitc.handlers.ChatManager;
import me.despical.oitc.handlers.rewards.Reward;
import me.despical.oitc.user.User;
import me.despical.oitc.util.ArrowCleanup;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

public class Arena extends BukkitRunnable {
   private static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
   private static final ChatManager chatManager;
   private String id;
   private final GameBarManager gameBarManager;
   private final ScoreboardManager scoreboardManager;
   private final Duos duos = new Duos(this);
   private final Set<Player> players;
   private final Map<ArenaOption, Integer> arenaOptions;
   private boolean forceStart;
   private boolean ready;
   private boolean taskStarted;
   private String mapName = "";
   private ArenaMode mode;
   private ArenaState arenaState;
   private List<Location> playerSpawnPoints;

   public Arena(String var1) {
      this.mode = ArenaMode.SOLOS;
      this.arenaState = ArenaState.INACTIVE;
      this.id = var1;
      this.players = new HashSet();
      this.playerSpawnPoints = new ArrayList();
      this.arenaOptions = new EnumMap(ArenaOption.class);
      this.scoreboardManager = new ScoreboardManager(plugin, this);
      this.gameBarManager = new GameBarManager(this, plugin);

      for(ArenaOption var5 : ArenaOption.values()) {
         this.arenaOptions.put(var5, var5.value());
      }

   }

   public String getId() {
      return this.id;
   }

   public void setId(String var1) {
      this.id = var1;
   }

   public boolean isReady() {
      return this.ready;
   }

   public void setReady(boolean var1) {
      this.ready = var1;
   }

   public void setForceStart(boolean var1) {
      this.forceStart = var1;
   }

   public boolean isForceStart() {
      return this.forceStart;
   }

   public ScoreboardManager getScoreboardManager() {
      return this.scoreboardManager;
   }

   public Duos duos() {
      return this.duos;
   }

   public GameBarManager getGameBar() {
      return this.gameBarManager;
   }

   public int getMinimumPlayers() {
      return OitcParty.minPlayers(this, this.getOption(ArenaOption.MINIMUM_PLAYERS));
   }

   public void setMinimumPlayers(int var1) {
      this.setOptionValue(ArenaOption.MINIMUM_PLAYERS, Math.max(2, var1));
   }

   public String getMapName() {
      return this.mapName;
   }

   public void setMapName(String var1) {
      this.mapName = var1;
   }

   public int getTimer() {
      return this.getOption(ArenaOption.TIMER);
   }

   public void setTimer(int var1) {
      this.setOptionValue(ArenaOption.TIMER, var1);
   }

   public int getMaximumPlayers() {
      return this.getOption(ArenaOption.MAXIMUM_PLAYERS);
   }

   public void setMaximumPlayers(int var1) {
      int var2 = this.mode == null ? var1 : this.mode.getMaximumPlayers();
      this.setOptionValue(ArenaOption.MAXIMUM_PLAYERS, Math.max(2, Math.min(var2, var1)));
   }

   public ArenaMode getMode() {
      return this.mode;
   }

   public String getGroup() {
      return this.mode.getId();
   }

   public void applyMode(ArenaMode var1) {
      this.mode = var1 == null ? ArenaMode.SOLOS : var1;
      this.setOptionValue(ArenaOption.MAXIMUM_PLAYERS, this.mode.getMaximumPlayers());
      if (this.getMinimumPlayers() > this.getMaximumPlayers()) {
         this.setMinimumPlayers(this.getMaximumPlayers());
      }

   }

   public void setMode(ArenaMode var1) {
      this.mode = var1 == null ? ArenaMode.SOLOS : var1;
      if (this.getMaximumPlayers() > this.mode.getMaximumPlayers()) {
         this.setOptionValue(ArenaOption.MAXIMUM_PLAYERS, this.mode.getMaximumPlayers());
      }

      if (this.getMinimumPlayers() > this.getMaximumPlayers()) {
         this.setMinimumPlayers(this.getMaximumPlayers());
      }

   }

   public Location getLobbyLocation() {
      return plugin.getLobbyManager() == null ? null : plugin.getLobbyManager().getLobbyLocation();
   }

   public Location getEndLocation() {
      return this.getLobbyLocation();
   }

   public int getGameplayTime() {
      return this.getOption(ArenaOption.GAMEPLAY_TIME);
   }

   public ArenaState getArenaState() {
      return this.arenaState;
   }

   public void setArenaState(ArenaState var1) {
      this.arenaState = var1;
      this.gameBarManager.handleGameBar();
      plugin.getServer().getPluginManager().callEvent(new OITCGameStateChangeEvent(this, var1));
      this.updateSigns();
   }

   public boolean isArenaState(ArenaState var1, ArenaState... var2) {
      if (this.arenaState == var1) {
         return true;
      } else {
         for(ArenaState var6 : var2) {
            if (this.arenaState == var6) {
               return true;
            }
         }

         return false;
      }
   }

   private int getOption(ArenaOption var1) {
      return (Integer)this.arenaOptions.get(var1);
   }

   private void setOptionValue(ArenaOption var1, int var2) {
      this.arenaOptions.put(var1, var2);
   }

   public void teleportToLobby(Player var1) {
      var1.setFoodLevel(20);
      var1.setFlying(false);
      var1.setAllowFlight(false);
      var1.getActivePotionEffects().forEach((var1x) -> var1.removePotionEffect(var1x.getType()));
      var1.setFlySpeed(0.1F);
      var1.setWalkSpeed(0.2F);
      Location var2 = this.getLobbyLocation();
      if (var2 == null) {
         plugin.getLogger().warning("The global lobby is not set. Use /oitc setlobby");
      } else {
         var1.teleport(var2);
         var1.setFoodLevel(20);
         var1.setSaturation(20.0F);
         var1.setFireTicks(0);
      }

   }

   public Location getRandomSpawnPoint() {
      List var1 = this.getEffectiveSpawnPoints();
      return (Location)var1.get(ThreadLocalRandom.current().nextInt(var1.size()));
   }

   public void teleportToStartLocation(Player var1) {
      var1.teleport(this.getRandomSpawnPoint());
   }

   public void teleportAllToStartLocation() {
      List var1 = this.getEffectiveSpawnPoints();
      if (var1.isEmpty()) {
         plugin.getLogger().warning("Arena '" + this.id + "' has no spawn points.");
      } else {
         int var2 = 0;

         for(Player var4 : this.getPlayers()) {
            var4.teleport((Location)var1.get(var2 % var1.size()));
            ++var2;
         }
      }

   }

   public List<Location> getEffectiveSpawnPoints() {
      return this.playerSpawnPoints == null ? Collections.emptyList() : this.playerSpawnPoints;
   }

   public void teleportAllToEndLocation() {
      for(Player var2 : this.players) {
         this.teleportToEndLocation(var2);
      }

   }

   public void broadcastMessage(String var1) {
      for(Player var3 : this.players) {
         var3.sendMessage(var1);
      }

   }

   public void updateSigns() {
      Optional.ofNullable(plugin.getSignManager()).ifPresent((var1) -> var1.updateSign(this));
   }

   public void teleportToEndLocation(Player var1) {
      if (plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
         plugin.getBungeeManager().connectToHub(var1);
      } else {
         Location var2 = this.getLobbyLocation();
         if (var2 == null) {
            plugin.getLogger().warning(String.format("Couldn't find the configured OITC lobby for %s; sending them to the current world's spawn. Set it with /oitc setlobby.", var1.getName()));
            var2 = var1.getWorld().getSpawnLocation();
         }

         final Location target = var2;
         if (!var1.teleport(target)) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
               if (var1.isOnline()) {
                  var1.teleport(target);
               }

            }, 1L);
         }

         var1.setFoodLevel(20);
         var1.setSaturation(20.0F);
         var1.setFireTicks(0);
      }

   }

   public List<Location> getPlayerSpawnPoints() {
      return this.playerSpawnPoints;
   }

   public void setPlayerSpawnPoints(List<Location> var1) {
      this.playerSpawnPoints = var1;
   }

   public void start() {
      if (!this.taskStarted) {
         this.taskStarted = true;
         this.runTaskTimer(plugin, 20L, 20L);
         this.setArenaState(ArenaState.RESTARTING);
      }

   }

   public void stop() {
      if (this.taskStarted) {
         this.cancel();
      }

   }

   public void addPlayer(Player var1) {
      this.players.add(var1);
   }

   public void removePlayer(Player var1) {
      this.players.remove(var1);
      this.duos.leave(var1);
      ArenaUtils.releaseTab(var1);
   }

   public Set<Player> getPlayersLeft() {
      return (Set)plugin.getUserManager().getUsers(this).stream().filter((var0) -> !var0.isSpectator()).map(User::getPlayer).collect(Collectors.toSet());
   }

   public List<Player> getPlayers() {
      return (List)this.players.stream().filter((var0) -> var0 != null && var0.isOnline()).collect(Collectors.toList());
   }

   public void showPlayers() {
      if (ArenaUtils.shouldHide()) {
         List<Player> var1 = this.getPlayers();

         for(Player var3 : var1) {
            for(Player var5 : var1) {
               if (!var3.equals(var5)) {
                  PlayerUtils.showPlayer(var3, var5, plugin);
                  PlayerUtils.showPlayer(var5, var3, plugin);
               }
            }
         }
      }

   }

   public void run() {
      if (!this.players.isEmpty() || this.arenaState != ArenaState.WAITING_FOR_PLAYERS) {
         this.scoreboardManager.refresh();
         if (this.arenaState != ArenaState.RESTARTING) {
            this.gameBarManager.handleGameBar();
         }

         int var1 = this.getMinimumPlayers();
         int var2 = this.getOption(ArenaOption.LOBBY_WAITING_TIME);
         int var3 = this.getOption(ArenaOption.LOBBY_STARTING_TIME);
         switch (this.arenaState) {
            case WAITING_FOR_PLAYERS:
               if (this.players.size() < var1) {
                  if (this.getTimer() <= 0) {
                     this.setTimer(45);
                     this.broadcastMessage(chatManager.formatMessage(this, "in_game.messages.lobby_messages.waiting_for_players"));
                  }

                  this.setTimer(this.getTimer() - 1);
               } else {
                  this.showPlayers();
                  this.setTimer(var2);
                  this.setArenaState(ArenaState.STARTING);
                  this.broadcastMessage(chatManager.message("in_game.messages.lobby_messages.enough_players_to_start"));
               }
               break;
            case STARTING:
               if (plugin.getOption(ConfigPreferences.Option.LEVEL_COUNTDOWN_ENABLED)) {
                  for(Player var15 : this.getPlayers()) {
                     var15.setLevel(this.getTimer());
                  }
               }

               if (this.players.size() < var1) {
                  this.setTimer(var2);
                  this.setArenaState(ArenaState.WAITING_FOR_PLAYERS);
                  this.broadcastMessage(chatManager.prefixedFormattedMessage(this, "in_game.messages.lobby_messages.waiting_for_players", var1));

                  for(Player var16 : this.getPlayers()) {
                     var16.setExp(1.0F);
                     var16.setLevel(0);
                  }
               } else {
                  if (this.players.size() >= this.getMaximumPlayers() && this.getTimer() >= var3 && !this.forceStart) {
                     this.setTimer(var3);
                     if (this.getTimer() == 15 || this.getTimer() == 10 || this.getTimer() <= 5) {
                        this.broadcastMessage(chatManager.prefixedMessage("in_game.messages.lobby_messages.start_in", this.getTimer()));
                     }
                  }

                  if (this.getTimer() == 0 || this.forceStart) {
                     this.duos.assignForStart();
                     this.setArenaState(ArenaState.IN_GAME);
                     plugin.getServer().getPluginManager().callEvent(new OITCGameStartEvent(this));
                     this.setTimer(this.getGameplayTime());
                     this.teleportAllToStartLocation();

                     for(Player var17 : this.getPlayers()) {
                        ArenaUtils.updateNameTagsVisibility(var17);
                        ArenaUtils.hidePlayersOutsideTheGame(var17, this);
                        plugin.getUserManager().getUser(var17).addStat(StatsStorage.StatisticType.GAMES_PLAYED, 1);
                        var17.setGameMode(GameMode.ADVENTURE);
                        var17.sendMessage(chatManager.prefixedMessage("in_game.messages.lobby_messages.game_started"));
                        plugin.getGameItemManager().giveKit(var17, this);
                        this.duos.dress(var17);
                        TeamSelector.close(var17);
                     }

                     this.scoreboardManager.applyTeams();
                     this.scoreboardManager.refresh();
                     if (this.forceStart) {
                        this.forceStart = false;
                     }
                  }

                  this.setTimer(this.getTimer() - 1);
               }
               break;
            case IN_GAME:
               boolean var4 = this.getMode() == ArenaMode.DUOS ? this.duos.elimination() : this.getPlayersLeft().size() < 2;
               if (var4 || this.getTimer() <= 0) {
                  ArenaManager.stopGame(false, this);
                  return;
               }

               if (this.getTimer() == 30 || this.getTimer() == 60) {
                  String var14 = chatManager.message("in_game.messages.seconds_left_title").replace("%time%", Integer.toString(this.getTimer()));
                  String var19 = chatManager.message("in_game.messages.seconds_left_subtitle").replace("%time%", Integer.toString(this.getTimer()));
                  plugin.getUserManager().getUsers(this).forEach((var2x) -> var2x.sendTitle(var14, var19));
               }

               this.setTimer(this.getTimer() - 1);
               break;
            case ENDING:
               if (this.getTimer() != 0) {
                  this.setTimer(this.getTimer() - 1);
                  return;
               }

               this.scoreboardManager.stopAllScoreboards();
               this.gameBarManager.removeAll();

               for(Player var18 : this.getPlayers()) {
                  ArenaUtils.showPlayersOutsideTheGame(var18, this);

                  for(User var8 : plugin.getUserManager().getUsers()) {
                     Player var9 = var8.getPlayer();
                     if (var9 != null) {
                        PlayerUtils.showPlayer(var18, var9, plugin);
                        if (!plugin.getArenaRegistry().isInArena(var9) || this.players.contains(var9)) {
                           PlayerUtils.showPlayer(var9, var18, plugin);
                        }
                     }
                  }

                  var18.setPlayerListName((String)null);
                  var18.setSpectatorTarget((Entity)null);
                  var18.setGameMode(GameMode.SURVIVAL);
                  var18.setFlySpeed(0.1F);
                  var18.setWalkSpeed(0.2F);
                  var18.setFlying(false);
                  var18.setAllowFlight(false);
                  var18.getInventory().clear();
                  var18.getInventory().setArmorContents((ItemStack[])null);
                  var18.getActivePotionEffects().forEach((var1x) -> var18.removePotionEffect(var1x.getType()));
                  ArrowCleanup.clear(var18);
                  this.teleportToEndLocation(var18);
                  User var21 = plugin.getUserManager().getUser(var18);
                  var21.resetAttackCooldown();
                  var21.performReward(Reward.RewardType.END_GAME);
                  var21.removeScoreboard();
                  this.gameBarManager.doBarAction(var21, 0);
               }

               if (plugin.getOption(ConfigPreferences.Option.INVENTORY_MANAGER_ENABLED)) {
                  this.getPlayers().forEach((var0) -> InventorySerializer.loadInventory(plugin, var0));
               }

               if (plugin.getConfig().getBoolean("Hub-Item.Enabled", true)) {
                  this.getPlayers().forEach((var0) -> plugin.getUserManager().getUser(var0).addGameItem("hub-item"));
               }

               if (plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED) && plugin.getBungeeManager().isShutdownWhenGameEnds()) {
                  plugin.getServer().shutdown();
               }

               this.setArenaState(ArenaState.RESTARTING);
               break;
            case RESTARTING:
               this.duos.clear();
               plugin.getUserManager().getUsers(this).forEach((var0) -> var0.setSpectator(false));
               this.players.clear();
               if (plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
                  ArenaRegistry var5 = plugin.getArenaRegistry();
                  var5.shuffleBungeeArena();

                  for(Player var7 : plugin.getServer().getOnlinePlayers()) {
                     ArenaManager.joinAttempt(var7, var5.getBungeeArena());
                  }
               }

               this.setArenaState(ArenaState.WAITING_FOR_PLAYERS);
         }
      }

   }

   static {
      chatManager = plugin.getChatManager();
   }
}
