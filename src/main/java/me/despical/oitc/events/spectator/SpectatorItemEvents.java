package me.despical.oitc.events.spectator;

import java.util.Collections;
import java.util.List;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.item.ItemUtils;
import me.despical.oitc.commons.number.NumberUtils;
import me.despical.oitc.events.EventListener;
import org.bukkit.ChatColor;
import org.bukkit.SkullType;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

public class SpectatorItemEvents extends EventListener {
   public SpectatorItemEvents(Main plugin) {
      super(plugin);
   }

   @EventHandler
   public void onSpectatorItemClick(PlayerInteractEvent e) {
      if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK || e.getAction() != Action.PHYSICAL) {
         if (!this.arenaRegistry.isInArena(e.getPlayer())) {
            return;
         }

         ItemStack stack = e.getPlayer().getInventory().getItem(e.getPlayer().getInventory().getHeldItemSlot());
         if (!ItemUtils.isNamed(stack)) {
            return;
         }

         e.setCancelled(true);
         if (stack.getItemMeta().getDisplayName().equalsIgnoreCase(this.chatManager.message("In-Game.Spectator.Spectator-Item-Name"))) {
            this.openSpectatorMenu(e.getPlayer().getWorld(), e.getPlayer());
         } else if (stack.getItemMeta().getDisplayName().equalsIgnoreCase(this.chatManager.message("In-Game.Spectator.Settings-Menu.Item-Name"))) {
            (new SpectatorSettingsMenu(e.getPlayer(), this.plugin)).openInventory();
         }
      }

   }

   private void openSpectatorMenu(World world, Player p) {
      List<Player> players = this.arenaRegistry.getArena(p).getPlayers();
      Inventory inventory = this.plugin.getServer().createInventory((InventoryHolder)null, NumberUtils.roundInteger(players.size(), 9), this.chatManager.message("In-Game.Spectator.Spectator-Menu-Name"));

      for(Player player : world.getPlayers()) {
         if (players.contains(player) && !this.userManager.getUser(player).isSpectator()) {
            ItemStack skull = XMaterial.PLAYER_HEAD.parseItem();
            SkullMeta meta = (SkullMeta)skull.getItemMeta();
            meta = ItemUtils.setPlayerHead(player, meta);
            meta.setDisplayName(player.getName());
            String score = this.chatManager.message("In-Game.Spectator.Target-Player-Score", p).replace("%score%", String.valueOf(this.arenaRegistry.getArena(p).getScoreboardManager().getRank(p)));
            meta.setLore(Collections.singletonList(score));
            skull.setDurability((short)SkullType.PLAYER.ordinal());
            skull.setItemMeta(meta);
            inventory.addItem(new ItemStack[]{skull});
         }
      }

      p.openInventory(inventory);
   }

   @EventHandler
   public void onSpectatorInventoryClick(InventoryClickEvent e) {
      Player p = (Player)e.getWhoClicked();
      if (this.arenaRegistry.isInArena(p)) {
         Arena arena = this.arenaRegistry.getArena(p);
         if (ItemUtils.isNamed(e.getCurrentItem())) {
            if (e.getView().getTitle().equalsIgnoreCase(this.chatManager.message("In-Game.Spectator.Spectator-Menu-Name", p))) {
               e.setCancelled(true);
               ItemMeta meta = e.getCurrentItem().getItemMeta();

               for(Player player : arena.getPlayers()) {
                  if (player.getName().equalsIgnoreCase(meta.getDisplayName()) || ChatColor.stripColor(meta.getDisplayName()).contains(player.getName())) {
                     p.sendMessage(this.chatManager.formatMessage(arena, this.chatManager.message("Commands.Admin-Commands.Teleported-To-Player"), player));
                     p.teleport(player);
                     p.closeInventory();
                     return;
                  }
               }

               p.sendMessage(this.chatManager.message("Commands.Admin-Commands.Player-Not-Found"));
            }
         }
      }
   }
}
