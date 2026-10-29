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

package me.despical.oitc.arena;

import me.despical.commons.configuration.ConfigUtils;
import me.despical.commons.serializer.LocationSerializer;
import me.despical.oitc.Main;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * @author Despical
 * <p>
 * Created at 02.07.2020
 */
public class ArenaRegistry {

	@NotNull
	private final Main plugin;

	@NotNull
	private final Set<Arena> arenas;

	private int bungeeArena = -1;

	public ArenaRegistry(Main plugin) {
		this.plugin = plugin;
		this.arenas = new HashSet<>();

		this.registerArenas();
	}

	public void registerArena(final Arena arena) {
		this.arenas.add(arena);
	}

	public void unregisterArena(final Arena arena) {
		this.arenas.remove(arena);
	}

	/**
	 * Moves the arena's config section to a new id. The map name is left as it is.
	 *
	 * @return false when the saved section is missing
	 */
	public boolean renameArena(Arena arena, String newId) {
		String oldId = arena.getId();
		FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
		ConfigurationSection instances = config.getConfigurationSection("instances");

		if (instances == null || !instances.isConfigurationSection(oldId) || instances.isConfigurationSection(newId)) {
			return false;
		}

		copySection(instances.getConfigurationSection(oldId), instances.createSection(newId));
		instances.set(oldId, null);
		ConfigUtils.saveConfig(plugin, config, "arenas");
		arena.setId(newId);
		plugin.getGameItemManager().renameKit(oldId, newId);
		return true;
	}

	private static void copySection(ConfigurationSection from, ConfigurationSection to) {
		for (String key : from.getKeys(false)) {
			if (from.isConfigurationSection(key)) {
				copySection(from.getConfigurationSection(key), to.createSection(key));
			} else {
				to.set(key, from.get(key));
			}
		}
	}

	@NotNull
	public Set<Arena> getArenas() {
		return new HashSet<>(arenas);
	}

	@Nullable
	public Arena getArena(final String id) {
		if (id == null) return null;

		return this.arenas.stream().filter(arena -> arena.getId().equals(id)).findFirst().orElse(null);
	}

	@Nullable
	public Arena getArena(final Player player) {
		if (player == null) return null;

		return this.arenas.stream().filter(arena -> arena.getPlayers().contains(player)).findFirst().orElse(null);
	}

	public boolean isArena(final String arenaId) {
		return arenaId != null && getArena(arenaId) != null;
	}

	public boolean isInArena(final Player player) {
		return this.getArena(player) != null;
	}

	/**
	 * Solos arena whose map name matches. Duos rounds use that arena's spawn points.
	 */
	@Nullable
	public Arena getSolosArena(Arena duos) {
		if (duos == null) {
			return null;
		}

		String map = plainMap(duos.getMapName());

		if (map.isEmpty() || map.equals("undefined")) {
			return null;
		}

		Arena best = null;

		for (Arena arena : arenas) {
			if (arena == duos || arena.getMode() != ArenaMode.SOLOS) {
				continue;
			}

			if (!plainMap(arena.getMapName()).equals(map)) {
				continue;
			}

			if (arena.getPlayerSpawnPoints() == null || arena.getPlayerSpawnPoints().size() < arena.getMaximumPlayers()) {
				continue;
			}

			if (best == null || (arena.isReady() && !best.isReady()) || (arena.isReady() == best.isReady() && arena.getPlayerSpawnPoints().size() > best.getPlayerSpawnPoints().size())) {
				best = arena;
			}
		}

		return best;
	}

	private static String plainMap(String name) {
		if (name == null) {
			return "";
		}

		String stripped = ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', name));
		return stripped == null ? "" : stripped.trim().toLowerCase(Locale.ENGLISH);
	}

	/**
	 * Arenas of one mode, waiting games first and fuller games before empty ones.
	 * {@code default} and {@code all} return every ready arena.
	 */
	public List<Arena> getSortedArenas(String group) {
		List<Arena> sorted = new ArrayList<Arena>();
		boolean all = group == null || group.isEmpty() || group.equalsIgnoreCase("default") || group.equalsIgnoreCase("all");

		for (Arena arena : arenas) {
			if (!arena.isReady()) {
				continue;
			}

			if (all || group.equalsIgnoreCase(arena.getGroup())) {
				sorted.add(arena);
			}
		}

		sorted.sort(Comparator.<Arena>comparingInt(arena -> stateOrder(arena.getArenaState()))
			.thenComparing(Comparator.comparingInt((Arena arena) -> arena.getPlayers().size()).reversed()));

		return sorted;
	}

	private int stateOrder(ArenaState state) {
		switch (state) {
			case WAITING_FOR_PLAYERS:
				return 0;
			case STARTING:
				return 1;
			case IN_GAME:
				return 2;
			case ENDING:
				return 3;
			case RESTARTING:
				return 4;
			default:
				return 5;
		}
	}

	private void registerArenas() {
		this.arenas.clear();

		FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
		ConfigurationSection section = config.getConfigurationSection("instances");

		if (section == null) {
			plugin.getLogger().warning("Couldn't find 'instances' section in arena.yml, delete the file to regenerate it!");
			return;
		}

		for (String id : section.getKeys(false)) {
			if (id.equals("default")) continue;

			String path = "instances." + id + ".";
			Arena arena = new Arena(id);

			this.registerArena(arena);

			arena.setReady(config.getBoolean(path + "ready"));
			arena.setMapName(config.getString(path + "mapName", "undefined"));
			arena.setPlayerSpawnPoints(config.getStringList(path + "playersSpawnPoints").stream().map(LocationSerializer::fromString).collect(Collectors.toList()));

			ArenaMode mode = ArenaMode.fromString(config.getString(path + "mode", ""));

			if (mode == null) {
				mode = ArenaMode.fromMaximum(config.getInt(path + "maximumPlayers", ArenaMode.SOLOS.getMaximumPlayers()));
			}

			arena.setMode(mode);
			arena.setMinimumPlayers(config.getInt(path + "minimumPlayers", 2));
			arena.setMaximumPlayers(config.getInt(path + "maximumPlayers", mode.getMaximumPlayers()));

			if (!config.getString(path + "mode", "").equalsIgnoreCase(mode.getId())
				|| config.getInt(path + "maximumPlayers") != arena.getMaximumPlayers()
				|| config.getInt(path + "minimumPlayers") != arena.getMinimumPlayers()) {
				config.set(path + "mode", mode.getId());
				config.set(path + "minimumPlayers", arena.getMinimumPlayers());
				config.set(path + "maximumPlayers", arena.getMaximumPlayers());
				ConfigUtils.saveConfig(plugin, config, "arenas");
			}

			if (!arena.isReady()) {
				plugin.getLogger().log(Level.WARNING, "Setup of arena ''{0}'' is not finished yet!", id);
				continue;
			}

			arena.start();
		}
	}

	// Bungee methods
	public void shuffleBungeeArena() {
		bungeeArena = ThreadLocalRandom.current().nextInt(arenas.size());
	}

	public Arena getBungeeArena() {
		return new ArrayList<>(arenas).get(bungeeArena == -1 ? bungeeArena = ThreadLocalRandom.current().nextInt(arenas.size()) : bungeeArena);
	}
}