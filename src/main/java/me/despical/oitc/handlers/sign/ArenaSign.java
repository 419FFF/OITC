package me.despical.oitc.handlers.sign;

import me.despical.oitc.arena.Arena;
import org.bukkit.block.Sign;

public class ArenaSign {
   private final Sign sign;
   private final Arena arena;

   public ArenaSign(Sign sign, Arena arena) {
      this.sign = sign;
      this.arena = arena;
   }

   public Sign getSign() {
      return this.sign;
   }

   public Arena getArena() {
      return this.arena;
   }
}
