package me.despical.oitc;

import java.io.File;
import me.despical.oitc.addons.AddonManager;
import me.despical.oitc.addons.OitcAchievements;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaRegistry;
import me.despical.oitc.arena.ArenaUtils;
import me.despical.oitc.arena.TabFormat;
import me.despical.oitc.arena.duos.TeamSelector;
import me.despical.oitc.arena.selector.ArenaSelectorGUI;
import me.despical.oitc.command.AdminCommands;
import me.despical.oitc.command.CommandFramework;
import me.despical.oitc.command.PlayerCommands;
import me.despical.oitc.command.SpawnCommands;
import me.despical.oitc.commons.scoreboard.ScoreboardLib;
import me.despical.oitc.commons.serializer.InventorySerializer;
import me.despical.oitc.commons.util.Collections;
import me.despical.oitc.commons.util.UpdateChecker;
import me.despical.oitc.events.EventListener;
import me.despical.oitc.handlers.BungeeManager;
import me.despical.oitc.handlers.ChatManager;
import me.despical.oitc.handlers.ClearWeather;
import me.despical.oitc.handlers.PermissionsManager;
import me.despical.oitc.handlers.PlaceholderManager;
import me.despical.oitc.handlers.items.GameItemManager;
import me.despical.oitc.handlers.language.LanguageManager;
import me.despical.oitc.handlers.lobby.LobbyListener;
import me.despical.oitc.handlers.lobby.LobbyManager;
import me.despical.oitc.handlers.lobby.LogoutLocation;
import me.despical.oitc.handlers.rewards.RewardsFactory;
import me.despical.oitc.handlers.sign.SignManager;
import me.despical.oitc.user.User;
import me.despical.oitc.user.UserManager;
import me.despical.oitc.user.data.AbstractDatabase;
import me.despical.oitc.user.data.MySQLStatistics;
import me.despical.oitc.util.bukkit.Metrics;
import me.despical.oitc.util.charts.SimplePie;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class Main extends JavaPlugin {
   private ArenaRegistry arenaRegistry;
   private ArenaSelectorGUI arenaSelectorGUI;
   private LobbyManager lobbyManager;
   private BungeeManager bungeeManager;
   private RewardsFactory rewardsFactory;
   private SignManager signManager;
   private ConfigPreferences configPreferences;
   private ChatManager chatManager;
   private AddonManager addonManager;
   private UserManager userManager;
   private PermissionsManager permissionsManager;
   private GameItemManager gameItemManager;
   private LanguageManager languageManager;
   private CommandFramework commandFramework;

   public void onEnable() {
      if (!this.supportedServer()) {
         this.getLogger().severe("OITC requires Spigot 1.8. Detected Bukkit version " + Bukkit.getBukkitVersion() + ".");
         this.getServer().getPluginManager().disablePlugin(this);
      } else {
         this.initializeClasses();
         this.checkUpdate();
         this.getLogger().info("Initialization finished.");
         this.getLogger().info("Join our Discord server: https://discord.gg/uXVU8jmtpU");
      }
   }

   private boolean supportedServer() {
      String version = Bukkit.getBukkitVersion();
      if (!version.startsWith("1.8.8") && !version.startsWith("1.8.9")) {
         return false;
      } else {
         try {
            Class.forName("org.bukkit.entity.Player$Spigot");
            return true;
         } catch (ClassNotFoundException var3) {
            return false;
         }
      }
   }

   public void onDisable() {
      if (this.arenaRegistry != null) {
         this.saveAllUserStatistics();

         for(Arena arena : this.arenaRegistry.getArenas()) {
            arena.getScoreboardManager().stopAllScoreboards();

            for(Player player : arena.getPlayers()) {
               User user = this.userManager.getUser(player);
               user.resetAttackCooldown();
               arena.teleportToEndLocation(player);
               LogoutLocation.apply(player, arena.getEndLocation());
               arena.getGameBar().doBarAction(user, 0);
               arena.getScoreboardManager().removeScoreboard(player);
               user.removeScoreboard();
               player.setPlayerListName((String)null);
               player.setFlySpeed(0.1F);
               player.setWalkSpeed(0.2F);
               player.getInventory().clear();
               player.getInventory().setArmorContents((ItemStack[])null);
               player.getActivePotionEffects().forEach((effect) -> player.removePotionEffect(effect.getType()));
               if (this.configPreferences.getOption(ConfigPreferences.Option.INVENTORY_MANAGER_ENABLED)) {
                  InventorySerializer.loadInventory(this, player);
               }
            }

            arena.teleportAllToEndLocation();
         }

         if (this.lobbyManager != null && this.lobbyManager.isSet()) {
            Location lobby = this.lobbyManager.getLobbyLocation();

            for(Player player : this.getServer().getOnlinePlayers()) {
               player.teleport(lobby);
               LogoutLocation.apply(player, lobby);
            }
         }

      }
   }

   private void initializeClasses() {
      this.setupConfigurationFiles();
      this.configPreferences = new ConfigPreferences(this);
      this.chatManager = new ChatManager(this);
      this.lobbyManager = new LobbyManager(this);
      new LobbyListener(this);
      new ClearWeather(this);
      this.addonManager = new AddonManager(this);
      this.addonManager.register(new OitcAchievements(this));
      this.languageManager = new LanguageManager(this);
      this.userManager = new UserManager(this);
      this.signManager = new SignManager(this);
      this.arenaRegistry = new ArenaRegistry(this);
      this.arenaSelectorGUI = new ArenaSelectorGUI(this);
      this.signManager.loadSigns();
      this.rewardsFactory = new RewardsFactory(this);
      this.permissionsManager = new PermissionsManager(this);
      this.gameItemManager = new GameItemManager(this);
      this.commandFramework = new CommandFramework(this);
      if (this.configPreferences.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
         this.bungeeManager = new BungeeManager(this);
      }

      if (this.chatManager.isPapiEnabled()) {
         new PlaceholderManager(this);
      }

      ScoreboardLib.setPluginInstance(this);
      new TeamSelector(this);
      EventListener.registerEvents(this);
      User.cooldownHandlerTask();
      this.startPluginMetrics();
      new AdminCommands();
      new PlayerCommands();
      new SpawnCommands();
      this.getServer().getScheduler().runTaskTimer(this, () -> this.getServer().getOnlinePlayers().forEach(ArenaUtils::updateNameTagsVisibility), 60L, 140L);
   }

   private void startPluginMetrics() {
      Metrics metrics = new Metrics(this, 8118);
      metrics.addCustomChart(new SimplePie("database_enabled", () -> String.valueOf(this.configPreferences.getOption(ConfigPreferences.Option.DATABASE_ENABLED))));
      metrics.addCustomChart(new SimplePie("bungeecord_hooked", () -> String.valueOf(this.configPreferences.getOption(ConfigPreferences.Option.BUNGEE_ENABLED))));
      metrics.addCustomChart(new SimplePie("update_notifier", () -> String.valueOf(this.configPreferences.getOption(ConfigPreferences.Option.UPDATE_NOTIFIER_ENABLED))));
   }

   private void checkUpdate() {
      if (this.getOption(ConfigPreferences.Option.UPDATE_NOTIFIER_ENABLED)) {
         UpdateChecker.init(this, 81185).onNewUpdate((result) -> this.getLogger().info("Found a new version available: v" + result.getNewestVersion()));
      }
   }

   private void setupConfigurationFiles() {
      this.saveDefaultConfig();
      Collections.streamOf("arenas", "bungee", "rewards", "stats", "items", "mysql", "messages", "lobby", "arena_selector").filter((name) -> !(new File(this.getDataFolder(), name + ".yml")).exists()).forEach((name) -> this.saveResource(name + ".yml", false));
      TabFormat.install(this);
   }

   public @NotNull RewardsFactory getRewardsFactory() {
      return this.rewardsFactory;
   }

   public @NotNull BungeeManager getBungeeManager() {
      return this.bungeeManager;
   }

   public SignManager getSignManager() {
      return this.signManager;
   }

   public @NotNull ChatManager getChatManager() {
      return this.chatManager;
   }

   public @NotNull AddonManager getAddonManager() {
      return this.addonManager;
   }

   public @NotNull UserManager getUserManager() {
      return this.userManager;
   }

   public @NotNull PermissionsManager getPermissionsManager() {
      return this.permissionsManager;
   }

   public @NotNull GameItemManager getGameItemManager() {
      return this.gameItemManager;
   }

   public @NotNull CommandFramework getCommandFramework() {
      return this.commandFramework;
   }

   public @NotNull ArenaRegistry getArenaRegistry() {
      return this.arenaRegistry;
   }

   public @NotNull LobbyManager getLobbyManager() {
      return this.lobbyManager;
   }

   public @NotNull ArenaSelectorGUI getArenaSelectorGUI() {
      return this.arenaSelectorGUI;
   }

   public @NotNull LanguageManager getLanguageManager() {
      return this.languageManager;
   }

   public boolean getOption(ConfigPreferences.Option option) {
      return this.configPreferences.getOption(option);
   }

   public void reload() {
      this.reloadConfig();
      this.configPreferences.reload();
      this.chatManager.reload();
      this.permissionsManager.loadPermissions();
      this.gameItemManager.reloadItems();
      this.addonManager.reload();
      this.rewardsFactory.reload();
      if (this.lobbyManager != null) {
         this.lobbyManager.reload();
      }

      if (this.arenaSelectorGUI != null) {
         this.arenaSelectorGUI.reload();
      }

   }

   private void saveAllUserStatistics() {
      AbstractDatabase userDatabase = this.userManager.getDatabase();

      for(User user : this.userManager.getUsers()) {
         if (userDatabase instanceof MySQLStatistics) {
            MySQLStatistics mysqlManager = (MySQLStatistics)userDatabase;
            StringBuilder builder = new StringBuilder(" SET ");

            for(StatsStorage.StatisticType stat : StatsStorage.StatisticType.values()) {
               if (stat.isPersistent()) {
                  int value = user.getStat(stat);
                  String name = stat.getName();
                  if (builder.toString().equalsIgnoreCase(" SET ")) {
                     builder.append(name).append("=").append(value);
                  }

                  builder.append(", ").append(name).append("=").append(value);
               }
            }

            String update = builder.toString();
            mysqlManager.getDatabase().executeUpdate(String.format("UPDATE %s%s WHERE UUID='%s';", mysqlManager.getTableName(), update, user.getUniqueId().toString()));
         } else {
            userDatabase.saveAllStatistic(user);
         }
      }

      userDatabase.shutdown();
   }
}
