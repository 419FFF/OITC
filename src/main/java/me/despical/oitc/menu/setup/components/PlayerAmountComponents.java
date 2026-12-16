package me.despical.oitc.menu.setup.components;

import me.despical.inventoryframework.GuiItem;
import me.despical.inventoryframework.pane.PaginatedPane;
import me.despical.inventoryframework.pane.StaticPane;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.item.ItemBuilder;
import me.despical.oitc.menu.Page;
import me.despical.oitc.menu.setup.AbstractComponent;
import me.despical.oitc.menu.setup.ArenaEditorMenu;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

public class PlayerAmountComponents extends AbstractComponent {
   public PlayerAmountComponents(ArenaEditorMenu menu) {
      super(menu);
   }

   public void registerComponents(PaginatedPane paginatedPane) {
      StaticPane pane = new StaticPane(9, 3);
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");
      ItemBuilder backgroundItem = (new ItemBuilder(XMaterial.LIME_STAINED_GLASS_PANE)).name("&aSet min/max player amounts!");
      ItemBuilder minPlayersItem = (new ItemBuilder(XMaterial.GLOWSTONE_DUST)).name("&e&l       Set Minimum Players").lore("&8• &7LEFT  click to increase").lore("&8• &7RIGHT click to decrease", "").lore("&8• &7How many players are needed for").lore("&7game to start the lobby countdown.").lore("", this.isOptionDone("minimumPlayers", config)).amount(this.minValueHigherThan("minimumPlayers", 2, config));
      ItemBuilder maxPlayersItem = (new ItemBuilder(XMaterial.GLOWSTONE_DUST)).name("&e&l      Set Maximum Players").lore("&8• &7LEFT  click to increase").lore("&8• &7RIGHT click to decrease", "").lore("&8• &7Maximum player amount that arena", "&7can hold.").lore("", this.isOptionDone("maximumPlayers", config)).amount(this.minValueHigherThan("maximumPlayers", this.arena.getMinimumPlayers(), config));
      pane.fillWith(backgroundItem.build(), (event) -> event.setCancelled(true));
      pane.addItem(GuiItem.of(mainMenuItem, (event) -> this.gui.restorePage()), 8, 2);
      pane.addItem(this.buildPinnedItem(this.user, 3), 0, 0);
      pane.addItem(GuiItem.of(minPlayersItem.build(), (event) -> {
         int amount = event.getCurrentItem().getAmount();
         ItemStack item = event.getCurrentItem();
         ClickType click = event.getClick();
         int var10001;
         if (click.isRightClick()) {
            --amount;
            var10001 = amount;
         } else if (click.isLeftClick()) {
            ++amount;
            var10001 = amount;
         } else {
            var10001 = amount;
         }

         item.setAmount(var10001);
         if (event.getCurrentItem().getAmount() < 2) {
            this.user.sendRawMessage("&c&l✘ Minimum player amount cannot be less than 2!");
            amount = 2;
            item.setAmount(2);
         }

         if (item.getAmount() > this.arena.getMode().getMaximumPlayers()) {
            this.user.sendRawMessage("&c&l✘ {0} arenas hold at most {1} players!", this.arena.getMode().getDisplayName(), this.arena.getMode().getMaximumPlayers());
            amount = this.arena.getMode().getMaximumPlayers();
            item.setAmount(amount);
         }

         if (item.getAmount() > this.arena.getMaximumPlayers()) {
            this.user.sendRawMessage("&c&l✘ Minimum player amount cannot be higher than maximum players amount! Setting both as the same value!");
            this.arena.setMaximumPlayers(amount);
            config.set(this.path() + "maximumPlayers", this.arena.getMaximumPlayers());
            item.setAmount(this.arena.getMaximumPlayers());
            amount = this.arena.getMaximumPlayers();
         }

         this.arena.setMinimumPlayers(amount);
         this.arena.updateSigns();
         config.set(this.path() + "minimumPlayers", amount);
         ConfigUtils.saveConfig(this.plugin, config, "arenas");
         (new ArenaEditorMenu(this.plugin, this.user, this.arena)).showGuiFromPage(new Page(this.arena, " Set MIN and MAX player amount", 3, 2));
      }), 3, 1);
      pane.addItem(GuiItem.of(maxPlayersItem.build(), (event) -> {
         ItemStack item = event.getCurrentItem();
         int amount = item.getAmount();
         ClickType click = event.getClick();
         int var10001;
         if (click.isRightClick()) {
            --amount;
            var10001 = amount;
         } else if (click.isLeftClick()) {
            ++amount;
            var10001 = amount;
         } else {
            var10001 = amount;
         }

         item.setAmount(var10001);
         if (item.getAmount() < 2) {
            this.user.sendRawMessage("&c&l✘ Maximum player amount cannot be less than 2!");
            amount = 2;
            item.setAmount(2);
         } else if (item.getAmount() > this.arena.getMode().getMaximumPlayers()) {
            this.user.sendRawMessage("&c&l✘ {0} arenas hold at most {1} players!", this.arena.getMode().getDisplayName(), this.arena.getMode().getMaximumPlayers());
            amount = this.arena.getMode().getMaximumPlayers();
            item.setAmount(amount);
         } else if (item.getAmount() < this.arena.getMinimumPlayers()) {
            this.user.sendRawMessage("&c&l✘ Maximum player amount cannot be less than minimum player amount! Setting both as the same value!");
            this.arena.setMinimumPlayers(amount);
            config.set(this.path() + "minimumPlayers", amount);
            item.setAmount(amount);
         }

         this.arena.setMaximumPlayers(amount);
         amount = this.arena.getMaximumPlayers();
         item.setAmount(amount);
         this.arena.updateSigns();
         config.set(this.path() + "maximumPlayers", amount);
         ConfigUtils.saveConfig(this.plugin, config, "arenas");
         (new ArenaEditorMenu(this.plugin, this.user, this.arena)).showGuiFromPage(new Page(this.arena, " Set MIN and MAX player amount", 3, 2));
      }), 5, 1);
      paginatedPane.addPane(2, pane);
   }
}
