package me.despical.oitc.menu.setup.components;

import me.despical.inventoryframework.GuiItem;
import me.despical.inventoryframework.pane.PaginatedPane;
import me.despical.inventoryframework.pane.StaticPane;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.item.ItemBuilder;
import me.despical.oitc.menu.Page;
import me.despical.oitc.menu.setup.AbstractComponent;
import me.despical.oitc.menu.setup.ArenaEditorMenu;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;

public class ModeComponents extends AbstractComponent {
   public ModeComponents(ArenaEditorMenu menu) {
      super(menu);
   }

   public void registerComponents(PaginatedPane paginatedPane) {
      StaticPane pane = new StaticPane(9, 3);
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");
      ItemBuilder backgroundItem = (new ItemBuilder(XMaterial.LIME_STAINED_GLASS_PANE)).name("&aGame mode: &f" + this.arena.getMode().getDisplayName());
      pane.fillWith(backgroundItem.build(), (event) -> event.setCancelled(true));
      pane.addItem(GuiItem.of(mainMenuItem, (event) -> this.gui.restorePage()), 8, 2);
      pane.addItem(this.buildPinnedItem(this.user, 1), 0, 0);
      pane.addItem(this.modeItem(ArenaMode.SOLOS, XMaterial.LIME_WOOL, config), 2, 1);
      pane.addItem(this.modeItem(ArenaMode.ONE_V_ONE, XMaterial.YELLOW_WOOL, config), 4, 1);
      pane.addItem(this.modeItem(ArenaMode.DUOS, XMaterial.LIGHT_BLUE_WOOL, config), 6, 1);
      paginatedPane.addPane(1, pane);
   }

   private GuiItem modeItem(ArenaMode mode, XMaterial material, FileConfiguration config) {
      ItemBuilder item = (new ItemBuilder(material)).name("&e&l" + mode.getDisplayName()).lore("&7Maximum players: &f" + mode.getMaximumPlayers()).lore("").lore(this.arena.getMode() == mode ? "&aSelected" : "&7Click to use this preset.");
      if (this.arena.getMode() == mode) {
         item.enchantment(Enchantment.ARROW_INFINITE).flag(ItemFlag.HIDE_ENCHANTS);
      }

      return GuiItem.of(item.build(), (event) -> {
         this.arena.applyMode(mode);
         config.set(this.path() + "mode", mode.getId());
         config.set(this.path() + "minimumPlayers", this.arena.getMinimumPlayers());
         config.set(this.path() + "maximumPlayers", this.arena.getMaximumPlayers());
         ConfigUtils.saveConfig(this.plugin, config, "arenas");
         this.arena.updateSigns();
         this.user.sendRawMessage("&e✔ Completed | &aMode of arena &e{0} &aset to &e{1} &a(max {2}).", this.arena.getId(), mode.getDisplayName(), mode.getMaximumPlayers());
         (new ArenaEditorMenu(this.plugin, this.user, this.arena)).showGuiFromPage(new Page(this.arena, "        Set the game mode", 3, 1));
      });
   }
}
