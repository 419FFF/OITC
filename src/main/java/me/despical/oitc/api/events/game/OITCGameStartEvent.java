package me.despical.oitc.api.events.game;

import me.despical.oitc.api.events.OITCEvent;
import me.despical.oitc.arena.Arena;
import org.bukkit.event.HandlerList;

public class OITCGameStartEvent extends OITCEvent {
   private static final HandlerList HANDLERS = new HandlerList();

   public OITCGameStartEvent(Arena arena) {
      super(arena);
   }

   public static HandlerList getHandlerList() {
      return HANDLERS;
   }

   public HandlerList getHandlers() {
      return HANDLERS;
   }
}
