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

import me.despical.oitc.Main;
import me.despical.oitc.handlers.ChatManager;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks players watching a match from outside it.
 * They are never added to {@link Arena#getPlayers()}.
 *
 * @author Despical
 * <p>
 * Created at 05.11.2026
 */
public final class SpectateManager {

	private static final Main plugin = JavaPlugin.getPlugin(Main.class);
	private static final ChatManager chatManager = plugin.getChatManager();
	private static final Map<UUID, Location> returnSpawns = new HashMap<>();

	private SpectateManager() {
	}

	public static boolean isSpectating(Player player) {
		return player != null && (returnSpawns.containsKey(player.getUniqueId()) || arenaOf(player) != null);
	}

	public static void spectate(Player player, Player target, Arena arena) {
		Arena current = arenaOf(player);

		if (current != null && current != arena) {
			current.removeMatchSpectator(player);
			ArenaUtils.hideMatchFrom(player, current);
		}

		returnSpawns.putIfAbsent(player.getUniqueId(), spawnOf(player.getWorld()));
		arena.addMatchSpectator(player);

		player.closeInventory();
		player.setGameMode(GameMode.SPECTATOR);
		player.setAllowFlight(true);
		player.setFlying(true);
		player.teleport(target.getLocation());
		ArenaUtils.showMatch(player, arena);

		plugin.getServer().getScheduler().runTask(plugin, () -> {
			if (!player.isOnline() || !isSpectating(player) || !target.isOnline() || target.isDead()) {
				return;
			}

			if (arenaOf(player) != arena || !arena.getPlayers().contains(target)) {
				return;
			}

			player.setSpectatorTarget(target);
		});

		player.sendMessage(text("commands.spectate.started", "&aYou are now spectating &e%player%&a. Use &e/oitc leave &ato return to spawn.").replace("%player%", target.getName()));
	}

	public static void leave(Player player) {
		if (player == null || !isSpectating(player)) {
			return;
		}

		Arena arena = arenaOf(player);
		Location spawn = returnSpawns.get(player.getUniqueId());

		if (spawn == null) {
			spawn = spawnOf(player.getWorld());
		}

		player.setSpectatorTarget(null);
		player.setGameMode(GameMode.ADVENTURE);
		player.setFlying(false);
		player.setAllowFlight(false);
		player.setFlySpeed(0.1F);
		player.setWalkSpeed(0.2F);
		player.setFallDistance(0F);
		player.setFireTicks(0);
		player.teleport(spawn);

		returnSpawns.remove(player.getUniqueId());

		if (arena != null) {
			arena.removeMatchSpectator(player);
		}

		ArenaUtils.restoreOutsideView(player);
		player.sendMessage(text("commands.spectate.left", "&aYou returned to spawn."));
	}

	public static void leaveArena(Arena arena) {
		for (Player spectator : arena.getMatchSpectators()) {
			leave(spectator);
		}
	}

	public static void leaveAll() {
		List<UUID> watching = new ArrayList<>(returnSpawns.keySet());

		for (UUID uuid : watching) {
			Player player = plugin.getServer().getPlayer(uuid);

			if (player == null) {
				returnSpawns.remove(uuid);
				continue;
			}

			leave(player);
		}

		for (Arena arena : plugin.getArenaRegistry().getArenas()) {
			leaveArena(arena);
		}
	}

	public static String text(String path, String fallback) {
		String configured = chatManager.message(path);

		if (configured == null || configured.isEmpty()) {
			return chatManager.prefixedRawMessage(fallback);
		}

		return chatManager.prefixedMessage(path);
	}

	private static Arena arenaOf(Player player) {
		for (Arena arena : plugin.getArenaRegistry().getArenas()) {
			if (arena.isMatchSpectator(player)) {
				return arena;
			}
		}

		return null;
	}

	private static Location spawnOf(World world) {
		Location spawn = world.getSpawnLocation().clone();
		spawn.setX(spawn.getBlockX() + 0.5D);
		spawn.setZ(spawn.getBlockZ() + 0.5D);
		return spawn;
	}
}
