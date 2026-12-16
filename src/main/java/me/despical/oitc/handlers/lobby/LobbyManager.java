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

package me.despical.oitc.handlers.lobby;

import me.despical.commons.configuration.ConfigUtils;
import me.despical.commons.serializer.LocationSerializer;
import me.despical.oitc.Main;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

/**
 * One lobby for every arena. Set it with {@code /oitc setlobby}.
 */
public class LobbyManager {

	private final Main plugin;
	private Location lobbyLocation;
	private boolean voidTeleportEnabled;
	private int voidTeleportHeight;

	public LobbyManager(Main plugin) {
		this.plugin = plugin;
		reload();
	}

	public void reload() {
		FileConfiguration config = config();
		lobbyLocation = LocationSerializer.fromString(config.getString("Location", ""));
		voidTeleportEnabled = config.getBoolean("Void-Teleport.Enabled", true);
		voidTeleportHeight = config.getInt("Void-Teleport.Height", 0);

		if (isSet()) {
			Bukkit.getScheduler().runTask(plugin, new Runnable() {
				@Override
				public void run() {
					applyWorldSpawn();
				}
			});
		}
	}

	public boolean isSet() {
		return getLobbyLocation() != null;
	}

	public Location getLobbyLocation() {
		if (lobbyLocation == null || lobbyLocation.getWorld() == null) {
			lobbyLocation = LocationSerializer.fromString(config().getString("Location", ""));
		}

		return lobbyLocation == null ? null : lobbyLocation.clone();
	}

	public String getWorldName() {
		Location location = getLobbyLocation();
		return location == null || location.getWorld() == null ? "" : location.getWorld().getName();
	}

	public boolean isInLobbyWorld(Player player) {
		Location location = getLobbyLocation();
		return location != null && player != null && player.getWorld() != null && player.getWorld().equals(location.getWorld());
	}

	public boolean isVoidTeleportEnabled() {
		return voidTeleportEnabled;
	}

	public int getVoidTeleportHeight() {
		return voidTeleportHeight;
	}

	public void applyWorldSpawn() {
		Location location = getLobbyLocation();

		if (location == null || location.getWorld() == null) {
			return;
		}

		location.getWorld().setSpawnLocation(location.getBlockX(), location.getBlockY(), location.getBlockZ());
	}

	public boolean setLobbyLocation(Location location) {
		if (location == null || location.getWorld() == null) {
			return false;
		}

		lobbyLocation = location.clone();
		FileConfiguration config = config();
		config.set("Location", LocationSerializer.toString(lobbyLocation));
		ConfigUtils.saveConfig(plugin, config, "lobby");
		applyWorldSpawn();
		return true;
	}

	private FileConfiguration config() {
		return ConfigUtils.getConfig(plugin, "lobby");
	}
}
