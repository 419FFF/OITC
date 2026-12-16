package me.despical.oitc.api.events.player;

import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.api.events.OITCEvent;
import me.despical.oitc.arena.Arena;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public class OITCPlayerStatisticChangeEvent extends OITCEvent {
   private static final HandlerList HANDLERS = new HandlerList();
   private final Player player;
   private final StatsStorage.StatisticType statisticType;
   private final int number;

   public OITCPlayerStatisticChangeEvent(Arena eventArena, Player player, StatsStorage.StatisticType statisticType, int number) {
      super(eventArena);
      this.player = player;
      this.statisticType = statisticType;
      this.number = number;
   }

   public static HandlerList getHandlerList() {
      return HANDLERS;
   }

   public HandlerList getHandlers() {
      return HANDLERS;
   }

   public Player getPlayer() {
      return this.player;
   }

   public StatsStorage.StatisticType getStatisticType() {
      return this.statisticType;
   }

   public int getNumber() {
      return this.number;
   }
}
