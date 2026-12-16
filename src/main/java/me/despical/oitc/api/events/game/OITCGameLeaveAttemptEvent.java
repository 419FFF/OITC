package me.despical.oitc.api.events.game;

import me.despical.oitc.api.events.OITCEvent;
import me.despical.oitc.arena.Arena;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public class OITCGameLeaveAttemptEvent extends OITCEvent {
   private static final HandlerList HANDLERS = new HandlerList();
   private final Player player;

   public OITCGameLeaveAttemptEvent(Player player, Arena targetArena) {
      super(targetArena);
      this.player = player;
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
}
