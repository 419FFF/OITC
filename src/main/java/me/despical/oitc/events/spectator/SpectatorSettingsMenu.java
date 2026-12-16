package me.despical.oitc.events.spectator;

import me.despical.inventoryframework.Gui;
import me.despical.inventoryframework.pane.StaticPane;
import me.despical.oitc.Main;
import me.despical.oitc.events.spectator.components.MiscComponents;
import me.despical.oitc.events.spectator.components.SpeedComponents;
import org.bukkit.entity.Player;

public class SpectatorSettingsMenu {
   private Gui gui;
   private final Player player;

   public SpectatorSettingsMenu(Player player, Main plugin) {
      this.player = player;
      this.prepareGui(plugin);
   }

   private void prepareGui(Main plugin) {
      this.gui = new Gui(plugin, 4, plugin.getChatManager().message("in_game.spectator.settings_menu.inventory_name"));
      this.gui.setOnGlobalClick((e) -> {
         e.setCancelled(true);
         e.getWhoClicked().closeInventory();
      });
      StaticPane pane = new StaticPane(9, 4);
      this.gui.addPane(pane);
      this.prepareComponents(pane);
   }

   private void prepareComponents(StaticPane pane) {
      SpeedComponents speedComponents = new SpeedComponents();
      speedComponents.registerComponent(this, pane);
      MiscComponents miscComponents = new MiscComponents();
      miscComponents.registerComponent(this, pane);
   }

   public void openInventory() {
      this.gui.show(this.player);
   }

   public Player getPlayer() {
      return this.player;
   }
}
