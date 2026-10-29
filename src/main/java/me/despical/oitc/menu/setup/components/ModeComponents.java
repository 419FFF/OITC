/*
 * OITC - Kill your opponents and reach 25 points to win!
 * Copyright (C) 2024 Despical
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package me.despical.oitc.menu.setup.components;

import me.despical.commons.compat.XMaterial;
import me.despical.commons.configuration.ConfigUtils;
import me.despical.commons.item.ItemBuilder;
import me.despical.inventoryframework.GuiItem;
import me.despical.inventoryframework.pane.PaginatedPane;
import me.despical.inventoryframework.pane.StaticPane;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.menu.Page;
import me.despical.oitc.menu.setup.AbstractComponent;
import me.despical.oitc.menu.setup.ArenaEditorMenu;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;

/**
 * Mode presets. Solos holds 6, 1v1 holds 2, Duos holds 12.
 */
public class ModeComponents extends AbstractComponent {

	public ModeComponents(ArenaEditorMenu menu) {
		super(menu);
	}

	@Override
	public void registerComponents(PaginatedPane paginatedPane) {
		final StaticPane pane = new StaticPane(9, 3);
		final FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
		final ItemBuilder backgroundItem = new ItemBuilder(XMaterial.LIME_STAINED_GLASS_PANE)
			.name("&aGame mode: &f" + arena.getMode().getDisplayName());

		pane.fillWith(backgroundItem.build(), event -> event.setCancelled(true));
		pane.addItem(GuiItem.of(mainMenuItem, event -> this.gui.restorePage()), 8, 2);
		pane.addItem(buildPinnedItem(user, 1), 0, 0);
		pane.addItem(modeItem(ArenaMode.SOLOS, XMaterial.LIME_WOOL, config), 2, 1);
		pane.addItem(modeItem(ArenaMode.ONE_V_ONE, XMaterial.YELLOW_WOOL, config), 4, 1);
		pane.addItem(modeItem(ArenaMode.DUOS, XMaterial.LIGHT_BLUE_WOOL, config), 6, 1);

		paginatedPane.addPane(1, pane);
	}

	private GuiItem modeItem(final ArenaMode mode, XMaterial material, final FileConfiguration config) {
		ItemBuilder item = new ItemBuilder(material)
			.name("&e&l" + mode.getDisplayName())
			.lore("&7Maximum players: &f" + mode.getMaximumPlayers())
			.lore("")
			.lore(arena.getMode() == mode ? "&aSelected" : "&7Click to use this preset.");

		if (arena.getMode() == mode) {
			item.enchantment(Enchantment.ARROW_INFINITE).flag(ItemFlag.HIDE_ENCHANTS);
		}

		return GuiItem.of(item.build(), event -> {
			arena.applyMode(mode);
			config.set(path() + "mode", mode.getId());
			config.set(path() + "minimumPlayers", arena.getMinimumPlayers());
			config.set(path() + "maximumPlayers", arena.getMaximumPlayers());
			ConfigUtils.saveConfig(plugin, config, "arenas");
			arena.updateSigns();
			user.sendRawMessage("&e✔ Completed | &aMode of arena &e{0} &aset to &e{1} &a(max {2}).", arena.getId(), mode.getDisplayName(), mode.getMaximumPlayers());
			new ArenaEditorMenu(plugin, user, arena).showGuiFromPage(new Page(arena, "        Set the game mode", 3, 1));
		});
	}
}
