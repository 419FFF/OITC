package me.despical.oitc.menu.setup;

import me.despical.inventoryframework.Gui;
import me.despical.inventoryframework.GuiItem;
import me.despical.inventoryframework.pane.PaginatedPane;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.item.ItemBuilder;
import me.despical.oitc.commons.serializer.LocationSerializer;
import me.despical.oitc.menu.AbstractMenu;
import me.despical.oitc.menu.Page;
import me.despical.oitc.user.User;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public abstract class AbstractComponent {
   protected static final ItemStack mainMenuItem;
   protected final AbstractMenu gui;
   protected final User user;
   protected final Arena arena;
   protected final Main plugin;

   public AbstractComponent(AbstractMenu gui) {
      this.gui = gui;
      this.user = gui.getUser();
      this.arena = gui.getArena();
      this.plugin = gui.getPlugin();
   }

   protected String path() {
      return "instances." + this.arena.getId() + ".";
   }

   public abstract void registerComponents(PaginatedPane var1);

   protected String isOptionDone(String path, FileConfiguration config) {
      path = String.format("instances.%s.%s", this.arena.getId(), path);
      return config.isSet(path) ? "&a✔ &lCompleted &7(value: &8" + config.getString(path) + "&7)" : "&c✘ &lNot Completed";
   }

   protected String isOptionDoneList(String path, int minimum, FileConfiguration config) {
      path = String.format("instances.%s.%s", this.arena.getId(), path);
      if (config.isSet(path)) {
         int size = config.getStringList(path).size();
         return size < minimum ? "&c✘ &lNot Completed &c| &lAdd more spawns" : "&a✔ &lCompleted &7(value: &8" + size + "&7)";
      } else {
         return "&c✘ &lNot Completed";
      }
   }

   protected boolean isOptionDoneListBoolean(String path, int minimum, FileConfiguration config) {
      path = String.format("instances.%s.%s", this.arena.getId(), path);
      return config.isSet(path) && config.getStringList(path).size() >= minimum;
   }

   protected String isOptionDoneBool(String path, FileConfiguration config) {
      path = String.format("instances.%s.%s", this.arena.getId(), path);
      return config.isSet(path) ? (LocationSerializer.isDefaultLocation(config.getString(path)) ? "&c✘ &lNot Completed" : "&a✔ &lCompleted") : "&c✘ &lNot Completed";
   }

   protected boolean isOptionDoneBoolean(String path, FileConfiguration config) {
      path = String.format("instances.%s.%s", this.arena.getId(), path);
      return config.isSet(path) && !LocationSerializer.isDefaultLocation(config.getString(path));
   }

   protected int minValueHigherThan(String path, int higher, FileConfiguration config) {
      path = String.format("instances.%s.%s", this.arena.getId(), path);
      return Math.max(higher, config.getInt(path));
   }

   protected GuiItem buildPinnedItem(User user, int page) {
      Page pinnedPage = user.getPinnedPage();
      boolean isPinnedPage = pinnedPage.getPage() == page;
      Arena arena = this.gui.getArena();
      ItemBuilder pinnedItem = (new ItemBuilder(isPinnedPage ? XMaterial.ENDER_EYE : XMaterial.ENDER_PEARL)).name(isPinnedPage ? "          &c&lUnpin This Page" : "           &c&lPin This Page").lore(" &7When you open the arena editor", "&7&nlast pinned page&r&7 will be displayed.").flag(ItemFlag.HIDE_ENCHANTS);
      return GuiItem.of(pinnedItem.build(), (event) -> {
         Gui menu = this.gui.getGui();
         user.setPinnedPage(new Page(arena, menu.getTitle(), menu.getRows(), isPinnedPage ? 0 : page));
         (new ArenaEditorMenu(this.plugin, user, arena)).showGuiFromPage(new Page(arena, menu.getTitle(), menu.getRows(), page));
      });
   }

   static {
      mainMenuItem = (new ItemBuilder(XMaterial.REDSTONE)).name("&c&lReturn Main Menu").build();
   }
}
