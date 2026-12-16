package me.despical.oitc.events;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Stream;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.handlers.items.GameItem;
import me.despical.oitc.user.User;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.scheduler.BukkitRunnable;

public class GameItemEvents extends EventListener {
   private final Set<User> leaveConfirmations = new HashSet();

   public GameItemEvents(Main var1) {
      super(var1);
   }

   @EventHandler
   public void onLeaveItemClicked(PlayerInteractEvent var1) {
      final User var2 = this.plugin.getUserManager().getUser(var1.getPlayer());
      final Arena var3 = var2.getArena();
      if (var3 != null && var1.getItem() != null) {
         GameItem var4 = this.plugin.getGameItemManager().getGameItem("leave-item");
         if (var4 != null && !var4.checkAction(var1.getAction()) && var4.equals(var1.getItem())) {
            final Player var5 = var2.getPlayer();
            if (this.plugin.getOption(ConfigPreferences.Option.INSTANT_LEAVE)) {
               this.leaveArena(var5, var3);
            } else if (this.leaveConfirmations.contains(var2)) {
               this.leaveConfirmations.remove(var2);
               var5.sendMessage(this.chatManager.message("in_game.game_items.leave_item.teleport_cancelled"));
            } else {
               var5.sendMessage(this.chatManager.message("in_game.game_items.leave_item.returning_lobby"));
               this.leaveConfirmations.add(var2);
               (new BukkitRunnable() {
                  int ticks = 0;

                  public void run() {
                     if (!GameItemEvents.this.leaveConfirmations.contains(var2)) {
                        this.cancel();
                     } else if ((this.ticks += 2) == 60) {
                        this.cancel();
                        GameItemEvents.this.leaveArena(var5, var3);
                        GameItemEvents.this.leaveConfirmations.remove(var2);
                     }

                  }
               }).runTaskTimer(this.plugin, 0L, 2L);
            }
         }
      }

   }

   private void leaveArena(Player var1, Arena var2) {
      if (this.arenaRegistry.isInArena(var1)) {
         if (this.plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
            this.plugin.getBungeeManager().connectToHub(var1);
         } else {
            ArenaManager.leaveAttempt(var1, var2);
         }
      }

   }

   @EventHandler
   public void onHubItemClicked(PlayerInteractEvent var1) {
      if (this.plugin.getConfig().getBoolean("Hub-Item.Enabled", true)) {
         Player var2 = var1.getPlayer();
         if (!this.arenaRegistry.isInArena(var2)) {
            GameItem var3 = this.plugin.getGameItemManager().getGameItem("hub-item");
            if (var3 != null && !var3.checkAction(var1.getAction()) && var3.equals(var1.getItem())) {
               var1.setCancelled(true);
               var2.performCommand(this.plugin.getConfig().getString("Hub-Item.Command", "hub"));
            }

         }
      }
   }

   @EventHandler
   public void onForceStartItemClicked(PlayerInteractEvent var1) {
      User var2 = this.plugin.getUserManager().getUser(var1.getPlayer());
      Arena var3 = var2.getArena();
      if (var3 != null && var1.getItem() != null) {
         GameItem var4 = this.plugin.getGameItemManager().getGameItem("force-start-item");
         if (var4 != null && !var4.checkAction(var1.getAction()) && var4.equals(var1.getItem())) {
            if (var3.getPlayers().size() < 2) {
               var3.broadcastMessage(this.chatManager.formatMessage(var3, "in_game.messages.lobby_messages.waiting_for_players"));
            } else if (var3.isForceStart()) {
               var2.getPlayer().sendMessage(this.chatManager.message("in_game.messages.already-force-start"));
            } else if (var3.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING)) {
               var3.setArenaState(ArenaState.STARTING);
               var3.setTimer(0);
               var3.setForceStart(true);
               var3.broadcastMessage(this.chatManager.prefixedMessage("in_game.messages.admin_messages.set_starting_in_to_0"));
            }
         }
      }

   }

   @EventHandler
   public void onPlayAgain(PlayerInteractEvent var1) {
      Player var2 = var1.getPlayer();
      Arena var3 = this.arenaRegistry.getArena(var2);
      if (var3 != null && var1.getItem() != null) {
         GameItem var4 = this.plugin.getGameItemManager().getGameItem("play-again");
         if (var4 != null && !var4.checkAction(var1.getAction()) && var4.equals(var1.getItem())) {
            var1.setCancelled(true);
            ArenaManager.leaveAttempt(var2, var3);
            HashMap var5 = new HashMap();

            for(Arena var7 : this.arenaRegistry.getArenas()) {
               if (var7.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING) && var7.getPlayers().size() < 2) {
                  var5.put(var7, var7.getPlayers().size());
               }
            }

            if (!var5.isEmpty()) {
               Stream var8 = var5.entrySet().stream().sorted(Entry.comparingByValue());
               Arena var9 = (Arena)((Map.Entry)var8.findFirst().get()).getKey();
               if (var9 != null) {
                  ArenaManager.joinAttempt(var2, var9);
                  return;
               }
            }

            var2.sendMessage(this.chatManager.prefixedMessage("commands.no_free_arenas"));
         }
      }

   }
}
