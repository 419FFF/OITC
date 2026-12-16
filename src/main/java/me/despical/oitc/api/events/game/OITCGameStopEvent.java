package me.despical.oitc.api.events.game;

import me.despical.oitc.api.events.OITCEvent;
import me.despical.oitc.arena.Arena;
import org.bukkit.event.HandlerList;

public class OITCGameStopEvent extends OITCEvent {
   private static final HandlerList HANDLERS = new HandlerList();
   private final StopReason stopReason;

   public OITCGameStopEvent(Arena arena, StopReason stopReason) {
      super(arena);
      this.stopReason = stopReason;
   }

   public static HandlerList getHandlerList() {
      return HANDLERS;
   }

   public HandlerList getHandlers() {
      return HANDLERS;
   }

   public StopReason getStopReason() {
      return this.stopReason;
   }

   public static enum StopReason {
      COMMAND,
      DEFAULT;
   }
}
