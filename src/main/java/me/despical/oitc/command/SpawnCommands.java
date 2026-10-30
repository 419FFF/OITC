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

package me.despical.oitc.command;

import me.despical.commandframework.CommandArguments;
import me.despical.commandframework.annotations.Command;
import me.despical.commons.configuration.ConfigUtils;
import me.despical.commons.serializer.LocationSerializer;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.spawn.WorldEditAnchor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Copies spawn points the way WorldEdit copies a build: relative to the //copy origin,
 * then placed where you //paste. Use it to fill another arena, including another mode of the same map.
 */
public class SpawnCommands extends AbstractCommandHandler implements Listener {

	private final Map<UUID, CopiedSpawns> clipboards = new HashMap<UUID, CopiedSpawns>();

	public SpawnCommands() {
		plugin.getServer().getPluginManager().registerEvents(this, plugin);
	}

	@Command(
		name = "oitc.spawns",
		permission = "oitc.admin.spawns",
		desc = "Copy spawn points with relative coordinates, lined up with WorldEdit //copy and //paste.",
		usage = "/oitc spawns <copy|paste> <arena> [all|append|-o]",
		senderType = Command.SenderType.PLAYER
	)
	public void spawnsCommand(CommandArguments arguments) {
		Player player = arguments.getSender();

		if (arguments.getArguments().length < 2) {
			player.sendMessage(chatManager.prefixedRawMessage("&cUsage: &e/oitc spawns <copy|paste> <arena> [all|append|-o]"));
			return;
		}

		String action = arguments.getArgument(0);

		if (action.equalsIgnoreCase("copy")) {
			copy(player, arguments.getArgument(1), arguments.getArguments());
			return;
		}

		if (action.equalsIgnoreCase("paste")) {
			paste(player, arguments.getArgument(1), arguments.getArguments());
			return;
		}

		player.sendMessage(chatManager.prefixedRawMessage("&cUsage: &e/oitc spawns <copy|paste> <arena> [all|append|-o]"));
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		clipboards.remove(event.getPlayer().getUniqueId());
	}

	private void copy(Player player, String arenaId, String[] args) {
		boolean all = false;

		for (int i = 2; i < args.length; i++) {
			if (args[i].equalsIgnoreCase("all")) {
				all = true;
			} else {
				player.sendMessage(chatManager.prefixedRawMessage("&cUnknown option &e" + args[i] + "&c. Use &eall &cto ignore the WorldEdit area."));
				return;
			}
		}

		Arena arena = arenaRegistry.getArena(arenaId);

		if (arena == null) {
			player.sendMessage(chatManager.prefixedMessage("Commands.no_arena_like_that"));
			return;
		}

		List<Location> spawns = arena.getPlayerSpawnPoints();

		if (spawns == null || spawns.isEmpty()) {
			player.sendMessage(chatManager.prefixedRawMessage("&e" + arena.getId() + " &chas no spawn points."));
			return;
		}

		WorldEditAnchor anchor = WorldEditAnchor.capture(player);
		WorldEditAnchor.Placement placement = WorldEditAnchor.placement(player);
		double originX;
		double originY;
		double originZ;
		String originWorld;
		boolean fromClipboard = anchor != null && anchor.isClipboard();

		if (fromClipboard) {
			double[] origin = anchor.worldOrigin();
			originX = origin[0];
			originY = origin[1];
			originZ = origin[2];
			originWorld = anchor.getWorldName() != null ? anchor.getWorldName() : player.getWorld().getName();
		} else if (placement != null) {
			originX = placement.getX();
			originY = placement.getY();
			originZ = placement.getZ();
			originWorld = player.getWorld().getName();
		} else {
			Location feet = player.getLocation();
			originX = feet.getBlockX();
			originY = feet.getBlockY();
			originZ = feet.getBlockZ();
			originWorld = feet.getWorld().getName();
		}

		List<Offset> offsets = new ArrayList<Offset>();
		String copiedWorld = null;
		int outside = 0;
		int wrongWorld = 0;

		for (Location spawn : spawns) {
			if (spawn == null || spawn.getWorld() == null) {
				continue;
			}

			if (anchor != null && !all) {
				if (!anchor.contains(spawn)) {
					if (anchor.getWorldName() != null && !anchor.getWorldName().equals(spawn.getWorld().getName())) {
						wrongWorld++;
					} else {
						outside++;
					}

					continue;
				}
			} else if (!spawn.getWorld().getName().equals(originWorld)) {
				wrongWorld++;
				continue;
			}

			if (copiedWorld == null) {
				copiedWorld = spawn.getWorld().getName();
			}

			offsets.add(new Offset(
				spawn.getX() - originX,
				spawn.getY() - originY,
				spawn.getZ() - originZ,
				spawn.getYaw(),
				spawn.getPitch()
			));
		}

		if (offsets.isEmpty()) {
			if (outside > 0) {
				player.sendMessage(chatManager.prefixedRawMessage("&cNone of &e" + arena.getId() + "&c's spawns are inside your WorldEdit copy."));
			} else if (wrongWorld > 0) {
				player.sendMessage(chatManager.prefixedRawMessage("&cStand in the same world as those spawns, or &e//copy &cthe area first."));
			} else {
				player.sendMessage(chatManager.prefixedRawMessage("&cNo spawn points could be copied from &e" + arena.getId() + "&c."));
			}

			return;
		}

		clipboards.put(player.getUniqueId(), new CopiedSpawns(arena.getId(), copiedWorld, originX, originY, originZ, fromClipboard, offsets));

		String label = arena.getId() + " &7(" + arena.getMode().getDisplayName() + ")";
		player.sendMessage(chatManager.prefixedRawMessage("&aCopied &e" + offsets.size() + " &aspawns from &e" + label + "&a."));

		String anchorPoint = formatPoint(originX, originY, originZ);

		if (fromClipboard && placement != null && placement.isPositionOne()) {
			player.sendMessage(chatManager.prefixedRawMessage("&7Relative to your &e//copy &7position &e" + anchorPoint + "&7. WorldEdit pastes at pos1, so set pos1 on the destination, then &e/oitc spawns paste <arena>&7."));
		} else if (fromClipboard) {
			player.sendMessage(chatManager.prefixedRawMessage("&7Relative to your &e//copy &7position &e" + anchorPoint + "&7. Stand where you would &e//paste&7, then &e/oitc spawns paste <arena>&7."));
		} else if (placement != null && placement.isPositionOne()) {
			player.sendMessage(chatManager.prefixedRawMessage("&7Relative to WorldEdit pos1 &e" + anchorPoint + "&7. Set pos1 on the destination, then &e/oitc spawns paste <arena>&7."));
		} else {
			player.sendMessage(chatManager.prefixedRawMessage("&7Relative to &e" + anchorPoint + "&7. Stand on the matching block, then &e/oitc spawns paste <arena>&7."));
		}

		if (outside > 0) {
			player.sendMessage(chatManager.prefixedRawMessage("&7Skipped &e" + outside + " &7spawns outside the copied area."));
		}

		if (wrongWorld > 0) {
			player.sendMessage(chatManager.prefixedRawMessage("&7Skipped &e" + wrongWorld + " &7spawns in another world."));
		}
	}

	private void paste(Player player, String arenaId, String[] args) {
		boolean append = false;
		boolean original = false;

		for (int i = 2; i < args.length; i++) {
			if (args[i].equalsIgnoreCase("append")) {
				append = true;
			} else if (args[i].equalsIgnoreCase("-o") || args[i].equalsIgnoreCase("original")) {
				original = true;
			} else {
				player.sendMessage(chatManager.prefixedRawMessage("&cUnknown option &e" + args[i] + "&c. Use &eappend &cor &e-o&c."));
				return;
			}
		}

		CopiedSpawns copied = clipboards.get(player.getUniqueId());

		if (copied == null || copied.offsets.isEmpty()) {
			player.sendMessage(chatManager.prefixedRawMessage("&cCopy spawns first with &e/oitc spawns copy <arena>&c."));
			return;
		}

		Arena arena = arenaRegistry.getArena(arenaId);

		if (arena == null) {
			player.sendMessage(chatManager.prefixedMessage("Commands.no_arena_like_that"));
			return;
		}

		if (!arena.getPlayers().isEmpty() || arena.isArenaState(ArenaState.STARTING, ArenaState.IN_GAME, ArenaState.ENDING, ArenaState.RESTARTING)) {
			player.sendMessage(chatManager.prefixedRawMessage("&cStop &e" + arena.getId() + " &cbefore changing its spawns."));
			return;
		}

		World world;
		double originX;
		double originY;
		double originZ;
		boolean positionOne = false;

		if (original) {
			world = Bukkit.getWorld(copied.sourceWorld);
			originX = copied.originX;
			originY = copied.originY;
			originZ = copied.originZ;

			if (world == null) {
				player.sendMessage(chatManager.prefixedRawMessage("&cWorld &e" + copied.sourceWorld + " &cis not loaded, so the original coordinates cannot be used."));
				return;
			}
		} else {
			Location feet = player.getLocation();
			WorldEditAnchor.Placement placement = WorldEditAnchor.placement(player);
			world = feet.getWorld();

			if (placement != null) {
				originX = placement.getX();
				originY = placement.getY();
				originZ = placement.getZ();
				positionOne = placement.isPositionOne();
			} else {
				originX = feet.getBlockX();
				originY = feet.getBlockY();
				originZ = feet.getBlockZ();
			}
		}

		WorldEditAnchor anchor = copied.fromClipboard ? WorldEditAnchor.capture(player) : null;
		boolean rotate = false;

		if (anchor != null && anchor.isClipboard()) {
			double[] live = anchor.worldOrigin();
			rotate = Math.abs(live[0] - copied.originX) < 0.001D
				&& Math.abs(live[1] - copied.originY) < 0.001D
				&& Math.abs(live[2] - copied.originZ) < 0.001D;
		}

		List<Location> locations = new ArrayList<Location>();

		if (append && arena.getPlayerSpawnPoints() != null) {
			for (Location existing : arena.getPlayerSpawnPoints()) {
				if (existing != null) {
					locations.add(existing.clone());
				}
			}
		}

		int added = 0;

		for (Offset offset : copied.offsets) {
			double dx = offset.dx;
			double dy = offset.dy;
			double dz = offset.dz;
			float yaw = offset.yaw;
			float pitch = offset.pitch;

			if (rotate) {
				double[] moved = anchor.transform(dx, dy, dz);
				double[] facing = look(yaw, pitch);
				double[] turned = anchor.transform(dx + facing[0], dy + facing[1], dz + facing[2]);
				dx = moved[0];
				dy = moved[1];
				dz = moved[2];
				float[] angles = angles(turned[0] - moved[0], turned[1] - moved[1], turned[2] - moved[2]);
				yaw = angles[0];
				pitch = angles[1];
			}

			Location location = new Location(world, originX + dx, originY + dy, originZ + dz, yaw, pitch);

			if (append && near(locations, location)) {
				continue;
			}

			locations.add(location);
			added++;
		}

		if (added == 0) {
			player.sendMessage(chatManager.prefixedRawMessage("&e" + arena.getId() + " &ealready has those spawn points."));
			return;
		}

		List<String> serialized = new ArrayList<String>();

		for (Location location : locations) {
			serialized.add(LocationSerializer.toString(location));
		}

		FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
		String path = "instances." + arena.getId() + ".";
		config.set(path + "playersSpawnPoints", serialized);

		boolean wasReady = arena.isReady();
		boolean enough = arena.getMode() == ArenaMode.DUOS || locations.size() >= arena.getMaximumPlayers();

		if (wasReady && !enough) {
			config.set(path + "ready", false);
			arena.setReady(false);
			arena.setArenaState(ArenaState.INACTIVE);
		}

		ConfigUtils.saveConfig(plugin, config, "arenas");
		arena.setPlayerSpawnPoints(locations);

		String label = arena.getId() + " &7(" + arena.getMode().getDisplayName() + ")";
		player.sendMessage(chatManager.prefixedRawMessage("&aPasted &e" + added + " &aspawns from &e" + copied.sourceId + " &ainto &e" + label + "&a. It now has &e" + locations.size() + "&a."));

		double shiftX = originX - copied.originX;
		double shiftY = originY - copied.originY;
		double shiftZ = originZ - copied.originZ;

		if (original) {
			player.sendMessage(chatManager.prefixedRawMessage("&7Placed at the original coordinates, like &e//paste -o&7."));
		} else if (Math.abs(shiftX) < 0.001D && Math.abs(shiftY) < 0.001D && Math.abs(shiftZ) < 0.001D) {
			player.sendMessage(chatManager.prefixedRawMessage("&eThe paste position &6" + formatPoint(originX, originY, originZ) + " &eis the same as the copy, so the coordinates did not change."));

			if (positionOne) {
				player.sendMessage(chatManager.prefixedRawMessage("&7WorldEdit pastes at pos1. Set pos1 on the destination, then run paste again."));
			} else {
				player.sendMessage(chatManager.prefixedRawMessage("&7Stand where you would &e//paste&7, or set pos1 there and turn on &e//toggleplace&7, then run paste again."));
			}
		} else {
			String where = positionOne ? "WorldEdit pos1" : "the //paste position";
			player.sendMessage(chatManager.prefixedRawMessage("&7Placed at " + where + " &e" + formatPoint(originX, originY, originZ) + "&7, shifted by &e" + formatPoint(shiftX, shiftY, shiftZ) + "&7."));
		}

		if (arena.getMode() == ArenaMode.DUOS) {
			Arena solos = arenaRegistry.getSolosArena(arena);

			if (solos != null) {
				player.sendMessage(chatManager.prefixedRawMessage("&eRounds here use &e" + solos.getId() + "&e's spawns. Paste into that arena to move where players spawn."));
			}
		}

		if (wasReady && !enough) {
			player.sendMessage(chatManager.prefixedRawMessage("&e" + arena.getId() + " &eneeds &e" + arena.getMaximumPlayers() + " &espawns, so it is no longer ready."));
		}
	}

	private static String formatPoint(double x, double y, double z) {
		return formatCoord(x) + ", " + formatCoord(y) + ", " + formatCoord(z);
	}

	private static String formatCoord(double value) {
		if (Math.abs(value - Math.rint(value)) < 0.001D) {
			return Long.toString(Math.round(value));
		}

		return String.format(java.util.Locale.US, "%.3f", value);
	}

	private static boolean near(List<Location> locations, Location location) {
		for (Location existing : locations) {
			if (existing.getWorld() == null || location.getWorld() == null || !existing.getWorld().equals(location.getWorld())) {
				continue;
			}

			if (existing.distanceSquared(location) < 0.05D) {
				return true;
			}
		}

		return false;
	}

	private static double[] look(float yaw, float pitch) {
		double yawRad = Math.toRadians(yaw);
		double pitchRad = Math.toRadians(pitch);
		double horizontal = Math.cos(pitchRad);

		return new double[] {
			-Math.sin(yawRad) * horizontal,
			-Math.sin(pitchRad),
			Math.cos(yawRad) * horizontal
		};
	}

	private static float[] angles(double dx, double dy, double dz) {
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);

		if (length < 1.0E-6D) {
			return new float[] {0F, 0F};
		}

		dx /= length;
		dy /= length;
		dz /= length;

		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1D, Math.min(1D, dy))));
		return new float[] {yaw, pitch};
	}

	private static final class CopiedSpawns {

		private final String sourceId;
		private final String sourceWorld;
		private final double originX;
		private final double originY;
		private final double originZ;
		private final boolean fromClipboard;
		private final List<Offset> offsets;

		private CopiedSpawns(String sourceId, String sourceWorld, double originX, double originY, double originZ, boolean fromClipboard, List<Offset> offsets) {
			this.sourceId = sourceId;
			this.sourceWorld = sourceWorld;
			this.originX = originX;
			this.originY = originY;
			this.originZ = originZ;
			this.fromClipboard = fromClipboard;
			this.offsets = offsets;
		}
	}

	private static final class Offset {

		private final double dx;
		private final double dy;
		private final double dz;
		private final float yaw;
		private final float pitch;

		private Offset(double dx, double dy, double dz, float yaw, float pitch) {
			this.dx = dx;
			this.dy = dy;
			this.dz = dz;
			this.yaw = yaw;
			this.pitch = pitch;
		}
	}
}
