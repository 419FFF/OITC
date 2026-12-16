package me.despical.oitc.arena.duos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.ArenaUtils;
import me.despical.oitc.arena.TabFormat;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class Duos {
   private static final Main plugin = (Main)JavaPlugin.getPlugin(Main.class);
   private final Arena arena;
   private final List<ArenaTeam> teams = new ArrayList();
   private final Map<UUID, ArenaTeam> byPlayer = new ConcurrentHashMap();
   private boolean contested;

   public Duos(Arena arena) {
      this.arena = arena;
   }

   public boolean active() {
      return this.arena.getMode() == ArenaMode.DUOS;
   }

   public ArenaTeam team(Player player) {
      return player == null ? null : (ArenaTeam)this.byPlayer.get(player.getUniqueId());
   }

   public boolean together(Player first, Player second) {
      ArenaTeam team = this.team(first);
      return team != null && team == this.team(second);
   }

   public boolean locked(Player player) {
      Player partner = this.partnerInArena(player);
      ArenaTeam team = this.team(player);
      return partner != null && team != null && team == this.team(partner);
   }

   public List<ArenaTeam> teams() {
      return new ArrayList(this.teams);
   }

   public void join(Player player) {
      if (this.active() && player != null) {
         this.ensureTeams();
         Player partner = this.partnerInArena(player);
         if (partner != null && this.pair(player, partner, true)) {
            String message = plugin.getChatManager().prefixedRawMessage("&aYou and &e" + partner.getName() + " &aare on the " + this.label(this.team(player)) + " &ateam.");
            player.sendMessage(message);
            partner.sendMessage(message);
            this.arena.getScoreboardManager().applyTeams();
            TeamSelector.refresh(this.arena);
         }

      }
   }

   public void leave(Player player) {
      if (player != null) {
         ArenaTeam team = (ArenaTeam)this.byPlayer.remove(player.getUniqueId());
         if (team != null) {
            team.remove(player);
         }

         player.setPlayerListName((String)null);
         if (this.active()) {
            this.arena.getScoreboardManager().applyTeams();
            TeamSelector.refresh(this.arena);
         }

      }
   }

   public void clear() {
      for(ArenaTeam team : this.teams) {
         team.clear();
      }

      this.teams.clear();
      this.byPlayer.clear();
      this.contested = false;
   }

   public boolean select(Player player, ArenaTeam team) {
      if (this.active() && player != null && team != null && this.teams.contains(team)) {
         if (this.locked(player)) {
            Player partner = this.partnerInArena(player);
            player.sendMessage(plugin.getChatManager().prefixedRawMessage("&cYou share a team with your party" + (partner == null ? "." : " &e" + partner.getName() + "&c.")));
            return false;
         } else if (this.team(player) == team) {
            player.sendMessage(plugin.getChatManager().prefixedRawMessage("&cYou are already on the " + this.label(team) + " &cteam."));
            return false;
         } else if (team.full()) {
            player.sendMessage(plugin.getChatManager().prefixedRawMessage("&cThe " + this.label(team) + " &cteam is full."));
            return false;
         } else {
            ArenaTeam current = (ArenaTeam)this.byPlayer.remove(player.getUniqueId());
            if (current != null) {
               current.remove(player, false);
            }

            team.add(player.getUniqueId());
            this.byPlayer.put(player.getUniqueId(), team);
            this.show(player, team);
            player.sendMessage(plugin.getChatManager().prefixedRawMessage("&aYou joined the " + this.label(team) + " &ateam."));
            this.arena.getScoreboardManager().applyTeams();
            TeamSelector.refresh(this.arena);
            return true;
         }
      } else {
         return false;
      }
   }

   public void assignForStart() {
      if (this.active()) {
         this.ensureTeams();
         List<Player> queued = new ArrayList();

         for(Player player : this.arena.getPlayers()) {
            if (!plugin.getUserManager().getUser(player).isSpectator()) {
               queued.add(player);
            }
         }

         for(Player player : queued) {
            if (!this.byPlayer.containsKey(player.getUniqueId())) {
               Player partner = this.partnerInArena(player);
               if (partner != null && queued.contains(partner)) {
                  this.pair(player, partner, false);
               }
            }
         }

         for(Player player : queued) {
            if (!this.byPlayer.containsKey(player.getUniqueId())) {
               Player partner = this.partnerInArena(player);
               if (partner == null || !queued.contains(partner) || this.byPlayer.containsKey(partner.getUniqueId())) {
                  ArenaTeam open = this.smallestOpen();
                  if (open == null) {
                     break;
                  }

                  open.add(player.getUniqueId());
                  this.byPlayer.put(player.getUniqueId(), open);
               }
            }
         }

         for(Player player : queued) {
            this.show(player, this.team(player));
         }

         this.contested = this.teamsLeft() >= 2;
         this.arena.getScoreboardManager().applyTeams();
      }
   }

   public boolean elimination() {
      return this.contested && this.teamsLeft() <= 1;
   }

   public void dress(Player player) {
      if (this.active() && this.arena.getArenaState() == ArenaState.IN_GAME) {
         ArenaTeam team = this.team(player);
         if (team != null) {
            ItemStack helmet = new ItemStack(Material.LEATHER_HELMET);
            LeatherArmorMeta meta = (LeatherArmorMeta)helmet.getItemMeta();
            meta.setColor(team.color().dye());
            helmet.setItemMeta(meta);
            player.getInventory().setHelmet(helmet);
            this.show(player, team);
         }
      }
   }

   public int teamsLeft() {
      int count = 0;

      for(ArenaTeam team : this.teams) {
         if (team.present(this.arena)) {
            ++count;
         }
      }

      return count;
   }

   public List<ArenaTeam> leaders() {
      List<ArenaTeam> present = this.presentTeams();
      if (present.isEmpty()) {
         return present;
      } else {
         present.sort(Comparator.comparingInt(ArenaTeam::score).reversed().thenComparingInt((teamx) -> teamx.color().ordinal()));
         int best = ((ArenaTeam)present.get(0)).score();
         List<ArenaTeam> leaders = new ArrayList();

         for(ArenaTeam team : present) {
            if (team.score() == best) {
               leaders.add(team);
            }
         }

         return leaders;
      }
   }

   public List<ArenaTeam> ranked() {
      List<ArenaTeam> present = this.presentTeams();
      present.sort(Comparator.comparingInt(ArenaTeam::score).reversed().thenComparingInt((team) -> team.color().ordinal()));
      return present;
   }

   public int rank(Player player) {
      ArenaTeam team = this.team(player);
      if (team == null) {
         return 0;
      } else {
         List<ArenaTeam> ranked = this.ranked();

         for(int i = 0; i < ranked.size(); ++i) {
            if (ranked.get(i) == team) {
               return i + 1;
            }
         }

         return 0;
      }
   }

   public String label(ArenaTeam team) {
      return team == null ? ChatColor.GRAY + "none" : team.color().chat() + team.color().getName();
   }

   private List<ArenaTeam> presentTeams() {
      List<ArenaTeam> present = new ArrayList();

      for(ArenaTeam team : this.teams) {
         if (team.present(this.arena)) {
            present.add(team);
         }
      }

      return present;
   }

   private void ensureTeams() {
      int needed = Math.max(1, (this.arena.getMaximumPlayers() + 1) / 2);
      needed = Math.min(needed, TeamColor.values().length);

      while(this.teams.size() < needed) {
         this.teams.add(new ArenaTeam(TeamColor.values()[this.teams.size()]));
      }

   }

   private boolean pair(Player first, Player second, boolean announce) {
      ArenaTeam firstTeam = this.team(first);
      ArenaTeam secondTeam = this.team(second);
      if (firstTeam != null && firstTeam == secondTeam) {
         return false;
      } else {
         ArenaTeam destination = null;
         if (firstTeam != null && !firstTeam.full() && secondTeam == null) {
            destination = firstTeam;
         } else if (secondTeam != null && !secondTeam.full() && firstTeam == null) {
            destination = secondTeam;
         } else {
            destination = this.emptyTeam();
         }

         if (destination == null) {
            if (announce) {
               first.sendMessage(plugin.getChatManager().prefixedRawMessage("&cCouldn't put your party on the same team."));
            }

            return false;
         } else {
            if (firstTeam != null && firstTeam != destination) {
               firstTeam.remove(first, false);
               this.byPlayer.remove(first.getUniqueId());
            }

            if (secondTeam != null && secondTeam != destination) {
               secondTeam.remove(second, false);
               this.byPlayer.remove(second.getUniqueId());
            }

            this.place(first, destination);
            this.place(second, destination);
            return true;
         }
      }
   }

   private void place(Player player, ArenaTeam team) {
      if (this.team(player) == team) {
         this.show(player, team);
      } else {
         team.add(player.getUniqueId());
         this.byPlayer.put(player.getUniqueId(), team);
         this.show(player, team);
      }
   }

   private ArenaTeam emptyTeam() {
      for(ArenaTeam team : this.teams) {
         if (team.size() == 0) {
            return team;
         }
      }

      return null;
   }

   private ArenaTeam smallestOpen() {
      ArenaTeam open = null;

      for(ArenaTeam team : this.teams) {
         if (!team.full() && (open == null || team.size() < open.size())) {
            open = team;
         }
      }

      return open;
   }

   private Player partnerInArena(Player player) {
      Player partner = PartyHook.partner(player);
      return partner != null && this.arena.getPlayers().contains(partner) ? partner : null;
   }

   private void show(Player player, ArenaTeam team) {
      if (TabFormat.enabled(plugin)) {
         String list = player.getPlayerListName();
         if (list != null && !list.equals(player.getName())) {
            player.setPlayerListName((String)null);
         }

         ArenaUtils.updateNameTagsVisibility(player);
      } else if (team == null) {
         player.setPlayerListName((String)null);
      } else {
         String colored = team.color().chat() + player.getName();
         if (colored.length() > 16) {
            colored = colored.substring(0, 16);
         }

         player.setPlayerListName(colored);
      }
   }
}
