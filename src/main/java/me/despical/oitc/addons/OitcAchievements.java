package me.despical.oitc.addons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.api.events.game.OITCGameStartEvent;
import me.despical.oitc.api.events.game.OITCGameStopEvent;
import me.despical.oitc.api.events.player.OITCPlayerStatisticChangeEvent;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.duos.ArenaTeam;
import org.bukkit.Location;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;

public class OitcAchievements extends Addon<Main> {
   private final Map<Arena, Integer> startSize = new HashMap();
   private final Set<Arena> firstDeath = new HashSet();
   private final Set<Arena> firstBlood = new HashSet();
   private final Set<UUID> usedSword = new HashSet();
   private final Set<UUID> usedBow = new HashSet();
   private final Map<UUID, Long> lastGround = new HashMap();
   private final Map<UUID, List<Long>> killTimes = new HashMap();
   private final Map<UUID, Location> shots = new HashMap();

   public OitcAchievements(Main plugin) {
      super(plugin, "Achievements", Main.class);
   }

   @EventHandler
   public void onStart(OITCGameStartEvent event) {
      Arena arena = event.getArena();
      this.startSize.put(arena, arena.getPlayers().size());
      this.firstDeath.remove(arena);
      this.firstBlood.remove(arena);

      for(Player player : arena.getPlayers()) {
         play(player);
      }

   }

   @EventHandler
   public void onStop(OITCGameStopEvent event) {
      final Arena arena = event.getArena();
      final List<UUID> playing = new ArrayList();

      for(Player player : arena.getPlayers()) {
         playing.add(player.getUniqueId());
      }

      this.plugin.getServer().getScheduler().runTaskLater(this.plugin, new Runnable() {
         public void run() {
            OitcAchievements.this.startSize.remove(arena);
            OitcAchievements.this.firstDeath.remove(arena);
            OitcAchievements.this.firstBlood.remove(arena);

            for(UUID uuid : playing) {
               OitcAchievements.this.clear(uuid);
            }

         }
      }, 2L);
   }

   @EventHandler
   public void onDeath(PlayerDeathEvent event) {
      Player killer = event.getEntity().getKiller();
      if (killer != null) {
         EntityDamageEvent last = event.getEntity().getLastDamageCause();
         if (last != null) {
            if (last.getCause() == DamageCause.ENTITY_ATTACK && sword(killer.getItemInHand())) {
               this.usedSword.add(killer.getUniqueId());
            }

            if (last.getCause() == DamageCause.PROJECTILE) {
               this.usedBow.add(killer.getUniqueId());
            }

         }
      }
   }

   @EventHandler
   public void onStat(OITCPlayerStatisticChangeEvent event) {
      Player player = event.getPlayer();
      if (player != null) {
         StatsStorage.StatisticType type = event.getStatisticType();
         int number = event.getNumber();
         if (type == StatsStorage.StatisticType.LOCAL_DEATHS && number == 1 && this.firstDeath.add(event.getArena())) {
            unlock(player, "oitc.first-death");
         }

         if (type == StatsStorage.StatisticType.LOCAL_KILLS && number == 1 && this.firstBlood.add(event.getArena())) {
            unlock(player, "oitc.first-blood");
         }

         if (type == StatsStorage.StatisticType.LOCAL_KILLS && number > 0) {
            this.noteKill(player);
            if (!player.isOnGround()) {
               Long ground = (Long)this.lastGround.get(player.getUniqueId());
               if (ground != null && System.currentTimeMillis() - ground >= 1000L) {
                  unlock(player, "oitc.trickshot");
               }
            }
         }

         if (type == StatsStorage.StatisticType.LOCAL_KILL_STREAK) {
            if (number >= 3) {
               unlock(player, "oitc.bloodthirsty");
            }

            if (number >= 5) {
               unlock(player, "oitc.ruthless");
            }

            if (number >= 10) {
               unlock(player, "oitc.brutal");
            }

            Integer size = (Integer)this.startSize.get(event.getArena());
            if (number >= 25 && size != null && size == 12) {
               unlock(player, "oitc.serial-killer");
            }
         }

         if (type == StatsStorage.StatisticType.KILLS) {
            if (number >= 25) {
               unlock(player, "oitc.kills.25");
            }

            if (number >= 100) {
               unlock(player, "oitc.kills.100");
            }

            if (number >= 250) {
               unlock(player, "oitc.kills.250");
            }

            if (number >= 500) {
               unlock(player, "oitc.kills.500");
            }

            if (number >= 1000) {
               unlock(player, "oitc.kills.1000");
            }
         }

         int score = this.plugin.getConfig().getInt("Winning-Score", 25);
         Arena arena = event.getArena();
         boolean duos = arena != null && arena.getMode() == ArenaMode.DUOS;
         if (type == StatsStorage.StatisticType.LOCAL_KILLS && number >= score && !duos) {
            this.win(player, arena, score);
         }

         if (type == StatsStorage.StatisticType.WINS && duos) {
            this.win(player, arena, score);
         }

      }
   }

   @EventHandler
   public void onMove(PlayerMoveEvent event) {
      if (event.getPlayer().isOnGround()) {
         this.lastGround.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
      }

   }

   @EventHandler
   public void onLaunch(ProjectileLaunchEvent event) {
      if (event.getEntity() instanceof Arrow) {
         if (event.getEntity().getShooter() instanceof Player) {
            Player player = (Player)event.getEntity().getShooter();
            this.usedBow.add(player.getUniqueId());
            this.shots.put(event.getEntity().getUniqueId(), player.getLocation().clone());
         }
      }
   }

   @EventHandler
   public void onDamage(EntityDamageByEntityEvent event) {
      if (event.getEntity() instanceof Player) {
         Player victim = (Player)event.getEntity();
         if (event.getDamager() instanceof Player) {
            Player attacker = (Player)event.getDamager();
            if (sword(attacker.getItemInHand())) {
               this.usedSword.add(attacker.getUniqueId());
            }

         } else if (event.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile)event.getDamager();
            Location from = (Location)this.shots.remove(projectile.getUniqueId());
            if (from != null && from.getWorld() != null && from.getWorld().equals(victim.getWorld()) && from.distance(victim.getLocation()) > (double)40.0F) {
               unlock(shooter(projectile), "oitc.sniper");
            }

         }
      }
   }

   private void win(Player player, Arena arena, int score) {
      unlock(player, "oitc.first");
      winGame(player);
      int wins = add(player, "oitc.wins", 1);
      if (wins >= 10) {
         unlock(player, "oitc.wins.10");
      }

      if (wins >= 50) {
         unlock(player, "oitc.wins.50");
      }

      if (wins >= 100) {
         unlock(player, "oitc.wins.100");
      }

      if (wins >= 250) {
         unlock(player, "oitc.wins.250");
      }

      if (wins >= 500) {
         unlock(player, "oitc.wins.500");
      }

      if (!this.usedSword.contains(player.getUniqueId())) {
         unlock(player, "oitc.gunslinger");
      }

      if (!this.usedBow.contains(player.getUniqueId())) {
         unlock(player, "oitc.no-bow");
      }

      if (StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_DEATHS) == 0) {
         unlock(player, "oitc.the-one");
      }

      Integer size = (Integer)this.startSize.get(arena);
      int players = size == null ? arena.getPlayers().size() : size;
      int bit = 0;
      if (players == 2) {
         bit |= 1;
         int duels = add(player, "oitc.duels", 1);
         if (duels >= 5) {
            unlock(player, "oitc.duel.5");
         }

         if (duels >= 10) {
            unlock(player, "oitc.duel.10");
         }

         if (duels >= 25) {
            unlock(player, "oitc.duel.25");
         }

         if (duels >= 50) {
            unlock(player, "oitc.duel.50");
         }

         if (duels >= 100) {
            unlock(player, "oitc.duel.100");
         }
      }

      if (players >= 2 && players <= 6) {
         bit |= 2;
      }

      if (players >= 3 && players <= 12) {
         bit |= 4;
      }

      this.grantBit(player, bit);
      if (arena != null && arena.getMode() == ArenaMode.DUOS) {
         List<ArenaTeam> leaders = arena.duos().leaders();

         for(ArenaTeam team : arena.duos().ranked()) {
            if (!leaders.contains(team) && team.score() == score - 1) {
               for(Player other : team.online()) {
                  unlock(other, "oitc.so-close");
               }
            }
         }

      } else {
         for(Player other : arena.getPlayers()) {
            if (!other.equals(player) && StatsStorage.getUserStats(other, StatsStorage.StatisticType.LOCAL_KILLS) == score - 1) {
               unlock(other, "oitc.so-close");
            }
         }

      }
   }

   private void noteKill(Player player) {
      List<Long> times = (List)this.killTimes.get(player.getUniqueId());
      if (times == null) {
         times = new ArrayList();
         this.killTimes.put(player.getUniqueId(), times);
      }

      long now = System.currentTimeMillis();
      times.add(now);
      int recent = 0;

      for(Long time : times) {
         if (now - time <= 5000L) {
            ++recent;
         }
      }

      if (recent >= 5) {
         unlock(player, "oitc.killimanjaro");
      }

   }

   private void grantBit(Player player, int bit) {
      if (bit != 0) {
         int mask = get(player, "oitc.modes");
         if ((mask & bit) != bit) {
            add(player, "oitc.modes", bit & ~mask);
            mask |= bit;
         }

         if ((mask & 7) == 7) {
            unlock(player, "oitc.serial-winner");
         }

      }
   }

   private void clear(UUID uuid) {
      this.usedSword.remove(uuid);
      this.usedBow.remove(uuid);
      this.killTimes.remove(uuid);
      this.lastGround.remove(uuid);
   }

   private static Player shooter(Projectile projectile) {
      Object source = projectile.getShooter();
      return source instanceof Player ? (Player)source : null;
   }

   private static boolean sword(ItemStack stack) {
      if (stack != null && stack.getType() != null) {
         String name = stack.getType().name();
         return name.endsWith("SWORD");
      } else {
         return false;
      }
   }

   private static void unlock(Player player, String id) {
      if (player != null) {
         invoke("unlockAchievement", new Class[]{Player.class, String.class}, new Object[]{player, id});
      }
   }

   private static int add(Player player, String id, int amount) {
      Object value = invoke("addProgress", new Class[]{Player.class, String.class, Integer.TYPE}, new Object[]{player, id, amount});
      return value instanceof Integer ? (Integer)value : 0;
   }

   private static int get(Player player, String id) {
      Object value = invoke("getProgress", new Class[]{Player.class, String.class}, new Object[]{player, id});
      return value instanceof Integer ? (Integer)value : 0;
   }

   private static void play(Player player) {
      invoke("noteMinigameStart", new Class[]{Player.class}, new Object[]{player});
   }

   private static void winGame(Player player) {
      invoke("noteMinigameWin", new Class[]{Player.class}, new Object[]{player});
   }

   private static Object invoke(String name, Class[] types, Object[] args) {
      try {
         Class apiClass = Class.forName("com.slop.core.api.NetworkAPI");
         Object api = apiClass.getMethod("get").invoke((Object)null);
         return apiClass.getMethod(name, types).invoke(api, args);
      } catch (Throwable var5) {
         return null;
      }
   }
}
