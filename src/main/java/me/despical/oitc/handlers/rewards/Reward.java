package me.despical.oitc.handlers.rewards;

import java.util.ArrayList;
import java.util.List;
import me.despical.oitc.Main;

public class Reward {
   private final RewardType type;
   private final List<SubReward> rewards;

   public Reward(Main plugin, RewardType type, List<String> rawCodes) {
      this.type = type;
      this.rewards = new ArrayList();

      for(String rawCode : rawCodes) {
         this.rewards.add(new SubReward(plugin, rawCode));
      }

   }

   public List<SubReward> getRewards() {
      return this.rewards;
   }

   public RewardType getType() {
      return this.type;
   }

   public static final class SubReward {
      private String executableCode;
      private final int chance;
      private final int executor;

      public SubReward(Main plugin, String rawCode) {
         String processedCode = rawCode;
         if (rawCode.contains("p:")) {
            this.executor = 2;
            processedCode = rawCode.replace("p:", "");
         } else if (rawCode.contains("script:")) {
            this.executor = 3;
            processedCode = rawCode.replace("script:", "");
         } else {
            this.executor = 1;
         }

         if (processedCode.contains("chance(")) {
            int loc = processedCode.indexOf(")");
            if (loc == -1) {
               plugin.getLogger().warning(String.format("Second '')'' is not found in chance condition! Command: %s", rawCode));
               this.chance = 101;
               return;
            }

            String chanceStr = processedCode.substring(0, loc).replaceAll("[^0-9]+", "");
            processedCode = processedCode.replace(String.format("chance(%s):", chanceStr), "");
            this.chance = Integer.parseInt(chanceStr);
         } else {
            this.chance = 100;
         }

         this.executableCode = processedCode;
      }

      public String getExecutableCode() {
         return this.executableCode;
      }

      public int getExecutor() {
         return this.executor;
      }

      public int getChance() {
         return this.chance;
      }
   }

   public static enum RewardType {
      KILL("kill"),
      DEATH("death"),
      END_GAME("endgame"),
      LOSE("lose"),
      WIN("win");

      final String path;

      private RewardType(String path) {
         this.path = "rewards." + path;
      }
   }
}
