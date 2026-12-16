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

import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaState;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * The shared lobby is a safe zone. Players there do not lose hunger and do not take damage.
 * They also cannot break or place blocks unless they are in creative.
 * A round that is actually running is left alone, even if its map is in the lobby world.
 */
public class LobbyListener implements Listener {

	private final Main plugin;

	public LobbyListener(Main plugin) {
		this.plugin = plugin;
		plugin.getServer().getPluginManager().registerEvents(this, plugin);
		plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
			@Override
			public void run() {
				for (Player player : Bukkit.getOnlinePlayers()) {
					if (!isProtected(player)) {
						continue;
					}

					if (player.getFoodLevel() != 20) {
						player.setFoodLevel(20);
					}

					if (player.getSaturation() < 20F) {
						player.setSaturation(20F);
					}
				}
			}
		}, 20L, 20L);
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onDamage(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof Player)) {
			return;
		}

		Player player = (Player) event.getEntity();

		if (!isProtected(player)) {
			return;
		}

		event.setCancelled(true);
		player.setFireTicks(0);
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onHunger(FoodLevelChangeEvent event) {
		if (!(event.getEntity() instanceof Player)) {
			return;
		}

		Player player = (Player) event.getEntity();

		if (!isProtected(player)) {
			return;
		}

		event.setCancelled(true);
		event.setFoodLevel(20);
		player.setSaturation(20F);
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
	public void onBreak(BlockBreakEvent event) {
		if (canBuild(event.getPlayer())) {
			return;
		}

		event.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
	public void onPlace(BlockPlaceEvent event) {
		if (canBuild(event.getPlayer())) {
			return;
		}

		event.setCancelled(true);
	}

	@EventHandler(ignoreCancelled = true)
	public void onMove(PlayerMoveEvent event) {
		LobbyManager lobby = plugin.getLobbyManager();

		if (lobby == null || !lobby.isVoidTeleportEnabled() || event.getTo() == null) {
			return;
		}

		if (event.getTo().getY() > lobby.getVoidTeleportHeight()) {
			return;
		}

		Player player = event.getPlayer();

		if (!isProtected(player)) {
			return;
		}

		Location location = lobby.getLobbyLocation();

		if (location != null) {
			player.teleport(location);
		}
	}

	private boolean isProtected(Player player) {
		LobbyManager lobby = plugin.getLobbyManager();

		if (lobby == null || !lobby.isInLobbyWorld(player)) {
			return false;
		}

		Arena arena = plugin.getArenaRegistry().getArena(player);
		return arena == null || arena.getArenaState() != ArenaState.IN_GAME;
	}

	private boolean canBuild(Player player) {
		return !isProtected(player) || player.getGameMode() == GameMode.CREATIVE;
	}
}
