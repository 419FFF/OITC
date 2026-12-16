package me.despical.oitc.arena;

import java.util.Locale;

public enum ArenaMode {
   SOLOS("solos", "Solos", 6),
   ONE_V_ONE("1v1", "1v1", 2),
   DUOS("duos", "Duos", 12);

   private final String id;
   private final String displayName;
   private final int maximumPlayers;

   private ArenaMode(String id, String displayName, int maximumPlayers) {
      this.id = id;
      this.displayName = displayName;
      this.maximumPlayers = maximumPlayers;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getMaximumPlayers() {
      return this.maximumPlayers;
   }

   public static ArenaMode fromString(String raw) {
      if (raw != null && !raw.trim().isEmpty()) {
         String value = raw.trim().toLowerCase(Locale.ENGLISH).replace("_", "").replace("-", "").replace(" ", "");
         if (!value.equals("solo") && !value.equals("solos") && !value.equals("ffa")) {
            if (!value.equals("1v1") && !value.equals("onevone") && !value.equals("duel") && !value.equals("duels")) {
               return !value.equals("duo") && !value.equals("duos") && !value.equals("2v2") ? null : DUOS;
            } else {
               return ONE_V_ONE;
            }
         } else {
            return SOLOS;
         }
      } else {
         return null;
      }
   }

   public static ArenaMode fromMaximum(int maximumPlayers) {
      if (maximumPlayers <= ONE_V_ONE.maximumPlayers) {
         return ONE_V_ONE;
      } else {
         return maximumPlayers <= SOLOS.maximumPlayers ? SOLOS : DUOS;
      }
   }
}
