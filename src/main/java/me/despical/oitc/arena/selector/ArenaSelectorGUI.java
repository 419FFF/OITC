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

package me.despical.oitc.arena.selector;

import me.despical.commons.configuration.ConfigUtils;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Arena selector ported from Murder Mystery. Arenas are placed in fixed slots
 * and grouped by mode, so Solos, 1v1 and Duos each have their own list.
 */
public class ArenaSelectorGUI implements Listener {

	private final Main plugin;
	private final Map<UUID, Long> joinCooldown = new HashMap<UUID, Long>();
	private FileConfiguration config;

	public ArenaSelectorGUI(Main plugin) {
		this.plugin = plugin;
		this.config = ConfigUtils.getConfig(plugin, "arena_selector");
		plugin.getServer().getPluginManager().registerEvents(this, plugin);
		plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
			@Override
			public void run() {
				refreshOpenInventories();
			}
		}, 40L, 20L);
	}

	public void reload() {
		this.config = ConfigUtils.getConfig(plugin, "arena_selector");
	}

	public boolean isEnabled() {
		return config.getBoolean("Arena-Selector.Enabled", true);
	}

	public void open(Player player, String group) {
		if (!isEnabled()) {
			player.sendMessage(ChatColor.RED + "The arena selector is disabled.");
			return;
		}

		if (plugin.getArenaRegistry().getArena(player) != null) {
			player.sendMessage(ChatColor.RED + "You are already in a game!");
			return;
		}

		String selectedGroup = normalizeGroup(group);
		int size = normalizeSize(config.getInt("Arena-Selector.Inventory-Size", 54));
		String title = colorize(config.getString("Arena-Selector.Title", "&8Arena Selector &7(%group%)")
			.replace("%group%", displayGroup(selectedGroup)));

		if (title.length() > 32) {
			title = title.substring(0, 32);
		}

		ArenaSelectorHolder holder = new ArenaSelectorHolder(selectedGroup);
		Inventory inventory = Bukkit.createInventory(holder, size, title);
		holder.setInventory(inventory);
		fill(holder);
		player.openInventory(inventory);
	}

	public void refreshOpenInventories() {
		if (!isEnabled()) {
			return;
		}

		for (Player player : Bukkit.getOnlinePlayers()) {
			Inventory topInventory = player.getOpenInventory().getTopInventory();

			if (topInventory == null || !(topInventory.getHolder() instanceof ArenaSelectorHolder)) {
				continue;
			}

			ArenaSelectorHolder holder = (ArenaSelectorHolder) topInventory.getHolder();

			if (holder.getInventory() != null && holder.getInventory().equals(topInventory)) {
				fill(holder);
			}
		}
	}

	private void fill(ArenaSelectorHolder holder) {
		Inventory inventory = holder.getInventory();

		if (inventory == null) {
			return;
		}

		inventory.clear();
		holder.getArenaSlots().clear();
		holder.getModeSlots().clear();

		ItemStack filler = createFiller();

		if (filler != null) {
			for (int slot = 0; slot < inventory.getSize(); slot++) {
				inventory.setItem(slot, filler);
			}
		}

		List<Arena> arenas = plugin.getArenaRegistry().getSortedArenas(holder.getGroup());
		List<Integer> slots = getUsedSlots(inventory.getSize());
		boolean showPlaying = config.getBoolean("Arena-Selector.Show-Playing", true);
		int index = 0;

		for (Arena arena : arenas) {
			if (index >= slots.size()) {
				break;
			}

			if (!arena.isReady()) {
				continue;
			}

			ArenaState state = arena.getArenaState();

			if (!showPlaying && (state == ArenaState.IN_GAME || state == ArenaState.ENDING)) {
				continue;
			}

			int slot = slots.get(index);
			inventory.setItem(slot, createArenaItem(arena));
			holder.getArenaSlots().put(slot, arena.getId());
			index++;
		}

		placeModeButtons(holder);
	}

	private void placeModeButtons(ArenaSelectorHolder holder) {
		if (!config.getBoolean("Modes.Enabled", true)) {
			return;
		}

		ConfigurationSection section = config.getConfigurationSection("Modes");

		if (section == null) {
			return;
		}

		Inventory inventory = holder.getInventory();

		for (String key : section.getKeys(false)) {
			if (key.equalsIgnoreCase("Enabled")) {
				continue;
			}

			ArenaMode mode = ArenaMode.fromString(key);

			if (mode == null) {
				continue;
			}

			int slot = config.getInt("Modes." + key + ".Slot", -1);

			if (slot < 0 || slot >= inventory.getSize()) {
				continue;
			}

			holder.getArenaSlots().remove(slot);
			inventory.setItem(slot, createModeItem(key, mode, holder.getGroup()));
			holder.getModeSlots().put(slot, mode.getId());
		}
	}

	private ItemStack createModeItem(String key, ArenaMode mode, String openGroup) {
		String path = "Modes." + key + ".";
		Material material = matchMaterial(config.getString(path + "Material", "WOOL"), Material.WOOL);
		ItemStack item = new ItemStack(material, 1, (short) config.getInt(path + "Data", 0));
		ItemMeta meta = item.getItemMeta();

		if (meta != null) {
			meta.setDisplayName(colorize(config.getString(path + "Name", "&e" + mode.getDisplayName())));
			List<String> lore = new ArrayList<String>();

			for (String line : config.getStringList(path + "Lore")) {
				lore.add(colorize(line));
			}

			if (!lore.isEmpty()) {
				meta.setLore(lore);
			}

			if (mode.getId().equalsIgnoreCase(openGroup)) {
				meta.addEnchant(Enchantment.DURABILITY, 1, true);
				meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
			}

			item.setItemMeta(meta);
		}

		return item;
	}

	private ItemStack createArenaItem(Arena arena) {
		String stateName = displayState(arena);
		String path = "Arena-Selector.States." + stateName + ".";

		if (!config.contains(path + "Material")) {
			path = "Arena-Selector.States.WAITING_FOR_PLAYERS.";
		}

		Material material = matchMaterial(config.getString(path + "Material", "WOOL"), Material.WOOL);
		ItemStack item = new ItemStack(material, 1, (short) config.getInt(path + "Data", 0));
		ItemMeta meta = item.getItemMeta();

		if (meta != null) {
			meta.setDisplayName(applyPlaceholders(arena, config.getString(path + "Name", "&e%arena%")));
			List<String> lore = new ArrayList<String>();

			for (String line : config.getStringList(path + "Lore")) {
				lore.add(applyPlaceholders(arena, line));
			}

			if (!lore.isEmpty()) {
				meta.setLore(lore);
			}

			item.setItemMeta(meta);
		}

		return item;
	}

	private String displayState(Arena arena) {
		if (arena.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING)
			&& arena.getPlayers().size() >= arena.getMaximumPlayers()) {
			return "FULL_GAME";
		}

		return arena.getArenaState().name();
	}

	private String applyPlaceholders(Arena arena, String text) {
		if (text == null) {
			return "";
		}

		String stateName = displayState(arena);
		String status = config.getString("Arena-Selector.Status." + stateName, stateName);

		return colorize(text
			.replace("%arena%", arena.getId())
			.replace("%map%", arena.getMapName())
			.replace("%mode%", arena.getMode().getDisplayName())
			.replace("%group%", arena.getGroup())
			.replace("%players%", String.valueOf(arena.getPlayers().size()))
			.replace("%maxplayers%", String.valueOf(arena.getMaximumPlayers()))
			.replace("%status%", status));
	}

	private ItemStack createFiller() {
		if (!config.getBoolean("Arena-Selector.Filler.Enabled", true)) {
			return null;
		}

		Material material = matchMaterial(config.getString("Arena-Selector.Filler.Material", "STAINED_GLASS_PANE"), Material.STAINED_GLASS_PANE);
		ItemStack item = new ItemStack(material, 1, (short) config.getInt("Arena-Selector.Filler.Data", 15));
		ItemMeta meta = item.getItemMeta();

		if (meta != null) {
			meta.setDisplayName(colorize(config.getString("Arena-Selector.Filler.Name", "&r")));
			item.setItemMeta(meta);
		}

		return item;
	}

	@EventHandler
	public void onInventoryClick(InventoryClickEvent event) {
		if (!(event.getWhoClicked() instanceof Player)) {
			return;
		}

		Inventory topInventory = event.getView().getTopInventory();

		if (topInventory == null || !(topInventory.getHolder() instanceof ArenaSelectorHolder)) {
			return;
		}

		event.setCancelled(true);

		ArenaSelectorHolder holder = (ArenaSelectorHolder) topInventory.getHolder();
		Player player = (Player) event.getWhoClicked();
		String modeId = holder.getModeSlots().get(event.getRawSlot());

		if (modeId != null) {
			if (!modeId.equalsIgnoreCase(holder.getGroup())) {
				open(player, modeId);
			}

			return;
		}

		String arenaId = holder.getArenaSlots().get(event.getRawSlot());

		if (arenaId == null) {
			return;
		}

		long now = System.currentTimeMillis();
		Long cooldown = joinCooldown.get(player.getUniqueId());

		if (cooldown != null && cooldown > now) {
			return;
		}

		joinCooldown.put(player.getUniqueId(), now + 2000L);

		Arena arena = plugin.getArenaRegistry().getArena(arenaId);

		if (arena == null || !arena.isReady()) {
			player.sendMessage(ChatColor.RED + "That arena is not ready yet.");
			return;
		}

		if (!config.getBoolean("Arena-Selector.Show-Playing", true)
			&& (arena.getArenaState() == ArenaState.IN_GAME || arena.getArenaState() == ArenaState.ENDING)) {
			player.sendMessage(ChatColor.RED + "That arena is already playing.");
			return;
		}

		player.closeInventory();
		ArenaManager.joinAttempt(player, arena);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		joinCooldown.remove(event.getPlayer().getUniqueId());
	}

	private List<Integer> getUsedSlots(int inventorySize) {
		List<Integer> slots = new ArrayList<Integer>();
		String raw = config.getString("Arena-Selector.Use-Slots", "10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34");

		for (String part : raw.split(",")) {
			try {
				int slot = Integer.parseInt(part.trim());

				if (slot >= 0 && slot < inventorySize && !slots.contains(slot)) {
					slots.add(slot);
				}
			} catch (NumberFormatException ignored) {
				// ignore broken slot entries
			}
		}

		return slots;
	}

	private int normalizeSize(int size) {
		int normalized = Math.max(9, Math.min(54, size));
		int rest = normalized % 9;

		if (rest != 0) {
			normalized += 9 - rest;
		}

		return Math.min(54, normalized);
	}

	private String normalizeGroup(String group) {
		if (group == null || group.trim().isEmpty() || group.equalsIgnoreCase("default") || group.equalsIgnoreCase("all")) {
			return "default";
		}

		ArenaMode mode = ArenaMode.fromString(group);
		return mode == null ? "default" : mode.getId();
	}

	private String displayGroup(String group) {
		if (group == null || group.equalsIgnoreCase("default")) {
			return "All";
		}

		ArenaMode mode = ArenaMode.fromString(group);
		return mode == null ? group : mode.getDisplayName();
	}

	private Material matchMaterial(String name, Material fallback) {
		if (name == null || name.isEmpty()) {
			return fallback;
		}

		try {
			Material material = Material.matchMaterial(name.toUpperCase(Locale.ENGLISH));
			return material == null ? fallback : material;
		} catch (Exception ignored) {
			return fallback;
		}
	}

	private String colorize(String text) {
		return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
	}

	public static class ArenaSelectorHolder implements InventoryHolder {

		private final String group;
		private final Map<Integer, String> arenaSlots = new HashMap<Integer, String>();
		private final Map<Integer, String> modeSlots = new HashMap<Integer, String>();
		private Inventory inventory;

		public ArenaSelectorHolder(String group) {
			this.group = group;
		}

		public String getGroup() {
			return group;
		}

		public Map<Integer, String> getArenaSlots() {
			return arenaSlots;
		}

		public Map<Integer, String> getModeSlots() {
			return modeSlots;
		}

		public Inventory getInventory() {
			return inventory;
		}

		public void setInventory(Inventory inventory) {
			this.inventory = inventory;
		}
	}
}
