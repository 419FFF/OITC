package me.despical.oitc.user;

import java.text.MessageFormat;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.api.events.player.OITCPlayerStatisticChangeEvent;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.commons.compat.Titles;
import me.despical.oitc.commons.miscellaneous.AttributeUtils;
import me.despical.oitc.handlers.items.GameItem;
import me.despical.oitc.handlers.rewards.Reward;
import me.despical.oitc.menu.Page;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;

public class User {
   private static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
   private static long cooldownCounter = 0L;
   private final UUID uuid;
   private final String name;
   private final Map<String, Double> cooldowns;
   private final Map<StatsStorage.StatisticType, Integer> stats;
   private Page pinnedPage;
   private boolean spectator;
   private Scoreboard cachedScoreboard;

   User(Player player) {
      this.uuid = player.getUniqueId();
      this.name = player.getName();
      this.pinnedPage = new Page((Arena)null, "", 0, 0);
      this.cooldowns = new HashMap();
      this.stats = new EnumMap(StatsStorage.StatisticType.class);
   }

   public Arena getArena() {
      return plugin.getArenaRegistry().getArena(this.getPlayer());
   }

   public Player getPlayer() {
      return plugin.getServer().getPlayer(this.uuid);
   }

   public String getName() {
      return this.name;
   }

   public UUID getUniqueId() {
      return this.uuid;
   }

   public boolean isSpectator() {
      return this.spectator;
   }

   public void setSpectator(boolean spectating) {
      this.spectator = spectating;
   }

   public int getStat(StatsStorage.StatisticType statisticType) {
      return (Integer)this.stats.computeIfAbsent(statisticType, (stat) -> 0);
   }

   public void setStat(StatsStorage.StatisticType stat, int value) {
      this.stats.put(stat, value);
      plugin.getServer().getScheduler().runTask(plugin, () -> plugin.getServer().getPluginManager().callEvent(new OITCPlayerStatisticChangeEvent(this.getArena(), this.getPlayer(), stat, value)));
   }

   public void addStat(StatsStorage.StatisticType stat, int value) {
      this.setStat(stat, this.getStat(stat) + value);
   }

   public void addGameItems(String... ids) {
      this.getPlayer().getInventory().clear();

      for(String id : ids) {
         this.addGameItem(id);
      }

      this.getPlayer().updateInventory();
   }

   public void addGameItem(String id) {
      GameItem gameItem = plugin.getGameItemManager().getGameItem(id);
      if (gameItem != null) {
         this.getPlayer().getInventory().setItem(gameItem.getSlot(), gameItem.getItemStack());
      }
   }

   public void resetStats() {
      for(StatsStorage.StatisticType statistic : StatsStorage.StatisticType.values()) {
         if (!statistic.isPersistent()) {
            this.setStat(statistic, 0);
         }
      }

   }

   public void performReward(Reward.RewardType rewardType) {
      plugin.getRewardsFactory().performReward(this, rewardType);
   }

   public void heal() {
      if (plugin.getOption(ConfigPreferences.Option.HEAL_PLAYER)) {
         AttributeUtils.healPlayer(this.getPlayer());
      }

   }

   public void cacheScoreboard() {
      this.cachedScoreboard = this.getPlayer().getScoreboard();
   }

   public void removeScoreboard() {
      if (this.cachedScoreboard != null) {
         this.getPlayer().setScoreboard(this.cachedScoreboard);
         this.cachedScoreboard = null;
      }

   }

   public void sendTitle(String title, String subTitle) {
      Titles.sendTitle(this.getPlayer(), 10, 40, 10, title, subTitle);
   }

   public void updateAttackCooldown() {
   }

   public void resetAttackCooldown() {
   }

   public void setPinnedPage(Page pinnedPage) {
      this.pinnedPage = pinnedPage;
   }

   public Page getPinnedPage() {
      return this.pinnedPage;
   }

   public Location getLocation() {
      return this.getPlayer().getLocation();
   }

   public void closeOpenedInventory() {
      plugin.getServer().getScheduler().runTaskLater(plugin, () -> this.getPlayer().closeInventory(), 1L);
   }

   public void sendMessage(String path) {
      Optional.ofNullable(this.getPlayer()).ifPresent((player) -> player.sendMessage(plugin.getChatManager().prefixedMessage(path, player)));
   }

   public void sendRawMessage(String message) {
      this.getPlayer().sendMessage(plugin.getChatManager().coloredRawMessage(message));
   }

   public void sendRawMessage(String message, Object... args) {
      this.getPlayer().sendMessage(plugin.getChatManager().coloredRawMessage(MessageFormat.format(message, args)));
   }

   public void setCooldown(String s, double seconds) {
      this.cooldowns.put(s, seconds + (double)cooldownCounter);
   }

   public double getCooldown(String s) {
      Double cooldown = (Double)this.cooldowns.get(s);
      return cooldown != null && !(cooldown <= (double)cooldownCounter) ? cooldown - (double)cooldownCounter : (double)0.0F;
   }

   public static void cooldownHandlerTask() {
      plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> ++cooldownCounter, 20L, 20L);
   }
}
