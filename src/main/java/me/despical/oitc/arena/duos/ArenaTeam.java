package me.despical.oitc.arena.duos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class ArenaTeam {
   static final int SIZE = 2;
   private final TeamColor color;
   private final List<UUID> members = new ArrayList();
   private int banked;

   ArenaTeam(TeamColor color) {
      this.color = color;
   }

   public TeamColor color() {
      return this.color;
   }

   public int size() {
      return this.members.size();
   }

   public boolean full() {
      return this.members.size() >= 2;
   }

   public boolean contains(UUID id) {
      return this.members.contains(id);
   }

   void add(UUID id) {
      if (!this.members.contains(id) && this.members.size() < 2) {
         this.members.add(id);
      }

   }

   void remove(Player player) {
      this.remove(player, true);
   }

   void remove(Player player, boolean bank) {
      if (this.members.remove(player.getUniqueId()) && bank) {
         this.banked += StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_KILLS);
      }

   }

   void clear() {
      this.members.clear();
      this.banked = 0;
   }

   public int score() {
      int total = this.banked;

      for(UUID id : this.members) {
         Player player = Bukkit.getPlayer(id);
         if (player != null) {
            total += StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_KILLS);
         }
      }

      return total;
   }

   public boolean present(Arena arena) {
      for(Player player : this.online()) {
         if (arena.getPlayersLeft().contains(player)) {
            return true;
         }
      }

      return false;
   }

   public List<Player> online() {
      List<Player> players = new ArrayList();

      for(UUID id : this.members) {
         Player player = Bukkit.getPlayer(id);
         if (player != null && player.isOnline()) {
            players.add(player);
         }
      }

      return players;
   }
}
