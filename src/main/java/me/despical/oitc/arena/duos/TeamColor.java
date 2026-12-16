package me.despical.oitc.arena.duos;

import org.bukkit.ChatColor;
import org.bukkit.Color;

public enum TeamColor {
   RED(ChatColor.RED, "Red", (short)14, Color.fromRGB(255, 85, 85)),
   BLUE(ChatColor.BLUE, "Blue", (short)11, Color.fromRGB(85, 85, 255)),
   GREEN(ChatColor.DARK_GREEN, "Green", (short)13, Color.fromRGB(0, 170, 0)),
   YELLOW(ChatColor.YELLOW, "Yellow", (short)4, Color.fromRGB(255, 255, 85)),
   AQUA(ChatColor.AQUA, "Aqua", (short)9, Color.fromRGB(85, 255, 255)),
   WHITE(ChatColor.WHITE, "White", (short)0, Color.fromRGB(255, 255, 255)),
   GOLD(ChatColor.GOLD, "Gold", (short)1, Color.fromRGB(255, 170, 0)),
   PINK(ChatColor.LIGHT_PURPLE, "Pink", (short)6, Color.fromRGB(255, 85, 255));

   private final ChatColor chat;
   private final String name;
   private final short wool;
   private final Color dye;

   private TeamColor(ChatColor chat, String name, short wool, Color dye) {
      this.chat = chat;
      this.name = name;
      this.wool = wool;
      this.dye = dye;
   }

   public ChatColor chat() {
      return this.chat;
   }

   public String code() {
      return this.chat.toString().replace('§', '&');
   }

   public String getName() {
      return this.name;
   }

   public short wool() {
      return this.wool;
   }

   public Color dye() {
      return this.dye;
   }
}
