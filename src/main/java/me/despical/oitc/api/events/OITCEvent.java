package me.despical.oitc.api.events;

import me.despical.oitc.arena.Arena;
import org.bukkit.event.Event;

public abstract class OITCEvent extends Event {
   protected final Arena arena;

   public OITCEvent(Arena eventArena) {
      this.arena = eventArena;
   }

   public Arena getArena() {
      return this.arena;
   }
}
