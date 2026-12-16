package me.despical.oitc.handlers.rewards;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.engine.ScriptEngine;
import me.despical.oitc.user.User;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class RewardsFactory {
   private final Main plugin;
   private final Set<Reward> rewards;

   public RewardsFactory(Main plugin) {
      this.plugin = plugin;
      this.rewards = new HashSet();
      this.registerRewards();
   }

   public void performReward(User user, Reward.RewardType type) {
      List<Reward> rewardList = (List)this.rewards.stream().filter((rew) -> rew.getType() == type).collect(Collectors.toList());
      if (!rewardList.isEmpty()) {
         for(Reward mainRewards : rewardList) {
            for(Reward.SubReward reward : mainRewards.getRewards()) {
               if (ThreadLocalRandom.current().nextInt(0, 100) <= reward.getChance()) {
                  Arena arena = user.getArena();
                  Player player = user.getPlayer();
                  String command = this.formatCommandPlaceholders(reward, user);
                  switch (reward.getExecutor()) {
                     case 1:
                        this.plugin.getServer().dispatchCommand(this.plugin.getServer().getConsoleSender(), command);
                        break;
                     case 2:
                        player.performCommand(command);
                        break;
                     case 3:
                        ScriptEngine engine = new ScriptEngine();
                        engine.setValue("player", player);
                        engine.setValue("server", this.plugin.getServer());
                        engine.setValue("arena", arena);
                        engine.execute(command);
                  }
               }
            }
         }

      }
   }

   public void reload() {
      this.rewards.clear();
      this.registerRewards();
   }

   private String formatCommandPlaceholders(Reward.SubReward reward, User user) {
      Arena arena = user.getArena();
      String formatted = reward.getExecutableCode();
      formatted = formatted.replace("%arena%", arena.getId());
      formatted = formatted.replace("%map_name%", arena.getMapName());
      formatted = formatted.replace("%player%", user.getName());
      formatted = formatted.replace("%players%", Integer.toString(arena.getPlayers().size()));
      return formatted;
   }

   private void registerRewards() {
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "rewards");
      if (config.getBoolean("Rewards-Enabled")) {
         for(Reward.RewardType rewardType : Reward.RewardType.values()) {
            this.rewards.add(new Reward(this.plugin, rewardType, config.getStringList(rewardType.path)));
         }

      }
   }
}
