package me.despical.oitc.menu;

import me.despical.oitc.arena.Arena;
import org.jetbrains.annotations.Nullable;

public class Page {
   private final Arena arena;
   private final String title;
   private final int rows;
   private final int page;

   public Page(String title, int rows, int page) {
      this((Arena)null, title, rows, page);
   }

   public Page(Arena arena, String title, int rows, int page) {
      this.arena = arena;
      this.title = title;
      this.rows = rows;
      this.page = page;
   }

   public @Nullable Arena getArena() {
      return this.arena;
   }

   public String getTitle() {
      return this.title;
   }

   public int getRows() {
      return this.rows;
   }

   public int getPage() {
      return this.page;
   }
}
