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

package me.despical.oitc.arena.spawn;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Locale;

/**
 * WorldEdit 6 clipboard origin, used so spawn offsets line up with //copy and //paste.
 * Loaded by reflection because the 1.8 plugin does not depend on WorldEdit.
 */
public final class WorldEditAnchor {

	private static final String VECTOR = "com.sk89q.worldedit.Vector";

	private final double x;
	private final double y;
	private final double z;
	private final String worldName;
	private final Object region;
	private final Object transform;
	private final boolean clipboard;

	private WorldEditAnchor(double x, double y, double z, String worldName, Object region, Object transform, boolean clipboard) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.worldName = worldName;
		this.region = region;
		this.transform = transform;
		this.clipboard = clipboard;
	}

	public double getX() {
		return x;
	}

	public double getY() {
		return y;
	}

	public double getZ() {
		return z;
	}

	public boolean isClipboard() {
		return clipboard;
	}

	public String getWorldName() {
		return worldName;
	}

	/**
	 * World position //copy stored. FastAsyncWorldEdit has returned this relative to the
	 * region minimum, or as the schematic offset, instead of the world coordinate.
	 */
	public double[] worldOrigin() {
		double[] min = point("getMinimumPoint");
		double[] max = point("getMaximumPoint");

		if (min == null || max == null) {
			return new double[] {x, y, z};
		}

		if (plausible(x, y, z, min, max)) {
			return new double[] {x, y, z};
		}

		if (plausible(min[0] + x, min[1] + y, min[2] + z, min, max)) {
			return new double[] {min[0] + x, min[1] + y, min[2] + z};
		}

		if (plausible(min[0] - x, min[1] - y, min[2] - z, min, max)) {
			return new double[] {min[0] - x, min[1] - y, min[2] - z};
		}

		return new double[] {x, y, z};
	}

	/**
	 * Where //paste would put the copy origin: selection pos1 when that placement is on,
	 * otherwise the block the player is standing in.
	 */
	public static Placement placement(Player player) {
		Plugin plugin = worldEdit();

		if (plugin == null || player == null) {
			return null;
		}

		try {
			Object session = plugin.getClass().getMethod("getSession", Player.class).invoke(plugin, player);

			if (session == null) {
				return null;
			}

			Method method = placementMethod(session.getClass());

			if (method == null) {
				return null;
			}

			Object actor = actor(plugin, player, method.getParameterTypes()[0]);

			if (actor == null) {
				return null;
			}

			Object vector = method.invoke(session, actor);

			if (vector == null) {
				return null;
			}

			return new Placement(coord(vector, "X"), coord(vector, "Y"), coord(vector, "Z"), positionOne(session));
		} catch (ReflectiveOperationException ignored) {
			return null;
		}
	}

	/**
	 * Clipboard from the player's //copy when one exists. Otherwise their selection,
	 * with the origin at the block they are standing in.
	 */
	public static WorldEditAnchor capture(Player player) {
		Plugin plugin = worldEdit();

		if (plugin == null) {
			return null;
		}

		try {
			Object session = plugin.getClass().getMethod("getSession", Player.class).invoke(plugin, player);
			Object holder = invoke(session, "getClipboard");

			if (holder != null) {
				Object transform = invoke(holder, "getTransform");
				Object clipboard = holder;

				try {
					Object inner = holder.getClass().getMethod("getClipboard").invoke(holder);

					if (inner != null) {
						clipboard = inner;
					}
				} catch (NoSuchMethodException ignored) {
					// Older clipboard objects are not wrapped.
				}

				Object origin = invoke(clipboard, "getOrigin");
				Object region = invoke(clipboard, "getRegion");
				String worldName = worldName(region);

				if (origin != null) {
					return new WorldEditAnchor(coord(origin, "X"), coord(origin, "Y"), coord(origin, "Z"), worldName, region, transform, true);
				}
			}
		} catch (ReflectiveOperationException ignored) {
			// No clipboard, or this WorldEdit build does not expose one.
		}

		try {
			Object selection = plugin.getClass().getMethod("getSelection", Player.class).invoke(plugin, player);

			if (selection == null) {
				return null;
			}

			Object world = selection.getClass().getMethod("getWorld").invoke(selection);
			String worldName = world instanceof org.bukkit.World ? ((org.bukkit.World) world).getName() : null;
			Location feet = player.getLocation();

			return new WorldEditAnchor(feet.getBlockX(), feet.getBlockY(), feet.getBlockZ(), worldName, selection, null, false);
		} catch (ReflectiveOperationException ignored) {
			return null;
		}
	}

	public boolean contains(Location location) {
		if (location == null || location.getWorld() == null) {
			return false;
		}

		if (worldName != null && !worldName.equals(location.getWorld().getName())) {
			return false;
		}

		if (region == null) {
			return true;
		}

		try {
			Method containsLocation = findContains(Location.class);

			if (containsLocation != null) {
				return Boolean.TRUE.equals(containsLocation.invoke(region, location));
			}

			Class<?> vectorClass = Class.forName(VECTOR);
			Object vector = vectorClass.getConstructor(double.class, double.class, double.class)
				.newInstance((double) location.getBlockX(), (double) location.getBlockY(), (double) location.getBlockZ());
			Method containsVector = findContains(vectorClass);

			if (containsVector != null) {
				return Boolean.TRUE.equals(containsVector.invoke(region, vector));
			}

			return insideBounds(location);
		} catch (ReflectiveOperationException ignored) {
			return insideBounds(location);
		}
	}

	/**
	 * Applies a //rotate or //flip that is still on this clipboard. The input is an offset from the copy origin.
	 */
	public double[] transform(double dx, double dy, double dz) {
		if (transform == null) {
			return new double[] {dx, dy, dz};
		}

		try {
			if (Boolean.TRUE.equals(invoke(transform, "isIdentity"))) {
				return new double[] {dx, dy, dz};
			}

			Class<?> vectorClass = Class.forName(VECTOR);
			Object input = vectorClass.getConstructor(double.class, double.class, double.class).newInstance(dx, dy, dz);
			Object output = transform.getClass().getMethod("apply", vectorClass).invoke(transform, input);

			if (output == null) {
				return new double[] {dx, dy, dz};
			}

			return new double[] {coord(output, "X"), coord(output, "Y"), coord(output, "Z")};
		} catch (ReflectiveOperationException ignored) {
			return new double[] {dx, dy, dz};
		}
	}

	private boolean insideBounds(Location location) {
		try {
			Object min = invoke(region, "getMinimumPoint");
			Object max = invoke(region, "getMaximumPoint");

			if (min == null || max == null) {
				return true;
			}

			int x = location.getBlockX();
			int y = location.getBlockY();
			int z = location.getBlockZ();

			return x >= block(min, "X") && x <= block(max, "X")
				&& y >= block(min, "Y") && y <= block(max, "Y")
				&& z >= block(min, "Z") && z <= block(max, "Z");
		} catch (ReflectiveOperationException ignored) {
			return true;
		}
	}

	private Method findContains(Class<?> parameter) {
		for (Method method : region.getClass().getMethods()) {
			if (!method.getName().equals("contains") || method.getParameterTypes().length != 1) {
				continue;
			}

			if (method.getParameterTypes()[0].isAssignableFrom(parameter)) {
				method.setAccessible(true);
				return method;
			}
		}

		return null;
	}

	private double[] point(String name) {
		try {
			Object vector = invoke(region, name);

			if (vector == null) {
				return null;
			}

			return new double[] {coord(vector, "X"), coord(vector, "Y"), coord(vector, "Z")};
		} catch (ReflectiveOperationException ignored) {
			return null;
		}
	}

	/**
	 * True when the point could be the //copy position for this region.
	 * A relative clipboard origin sits on the order of the region size, far from a build
	 * that lives thousands of blocks from the world origin.
	 */
	private static boolean plausible(double px, double py, double pz, double[] min, double[] max) {
		double reach = 256D;

		reach = Math.max(reach, Math.abs(max[0] - min[0]) * 4D);
		reach = Math.max(reach, Math.abs(max[1] - min[1]) * 4D);
		reach = Math.max(reach, Math.abs(max[2] - min[2]) * 4D);

		return px >= min[0] - reach && px <= max[0] + reach
			&& py >= min[1] - reach && py <= max[1] + reach
			&& pz >= min[2] - reach && pz <= max[2] + reach;
	}

	private static Method placementMethod(Class<?> type) {
		for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
			for (Method method : current.getDeclaredMethods()) {
				if (method.getName().equals("getPlacementPosition") && method.getParameterTypes().length == 1) {
					method.setAccessible(true);
					return method;
				}
			}
		}

		return null;
	}

	private static Object actor(Plugin plugin, Player player, Class<?> type) throws ReflectiveOperationException {
		if (type.isInstance(player)) {
			return player;
		}

		for (Method method : plugin.getClass().getMethods()) {
			if (method.getParameterTypes().length != 1) {
				continue;
			}

			String name = method.getName();

			if (!name.equals("wrapPlayer") && !name.equals("wrapCommandSender")) {
				continue;
			}

			Class<?> parameter = method.getParameterTypes()[0];

			if (!parameter.isAssignableFrom(Player.class) && !parameter.isAssignableFrom(CommandSender.class)) {
				continue;
			}

			Object wrapped = method.invoke(plugin, player);

			if (type.isInstance(wrapped)) {
				return wrapped;
			}
		}

		return null;
	}

	private static boolean positionOne(Object session) throws ReflectiveOperationException {
		Object flag = invoke(session, "isPlaceAtPos1");

		if (flag instanceof Boolean) {
			return (Boolean) flag;
		}

		Object placement = invoke(session, "getPlacement");

		if (placement == null) {
			return false;
		}

		Object type = invoke(placement, "placementType");
		return type != null && type.toString().toUpperCase(Locale.ENGLISH).contains("POS1");
	}

	private static Plugin worldEdit() {
		Plugin plugin = Bukkit.getPluginManager().getPlugin("WorldEdit");

		if (plugin == null || !plugin.isEnabled()) {
			plugin = Bukkit.getPluginManager().getPlugin("FastAsyncWorldEdit");
		}

		return plugin != null && plugin.isEnabled() ? plugin : null;
	}

	private static Object invoke(Object target, String name) throws ReflectiveOperationException {
		if (target == null) {
			return null;
		}

		try {
			return target.getClass().getMethod(name).invoke(target);
		} catch (InvocationTargetException exception) {
			if (exception.getCause() instanceof RuntimeException) {
				throw exception;
			}

			return null;
		} catch (NoSuchMethodException exception) {
			return null;
		}
	}

	private static String worldName(Object region) throws ReflectiveOperationException {
		if (region == null) {
			return null;
		}

		Object world = invoke(region, "getWorld");

		if (world == null) {
			return null;
		}

		Object name = invoke(world, "getName");
		return name instanceof String ? (String) name : null;
	}

	private static double coord(Object vector, String axis) throws ReflectiveOperationException {
		return ((Number) vector.getClass().getMethod("get" + axis).invoke(vector)).doubleValue();
	}

	private static int block(Object vector, String axis) throws ReflectiveOperationException {
		try {
			return ((Number) vector.getClass().getMethod("getBlock" + axis).invoke(vector)).intValue();
		} catch (NoSuchMethodException exception) {
			return (int) Math.floor(coord(vector, axis));
		}
	}

	/**
	 * The block //paste uses as its target.
	 */
	public static final class Placement {

		private final double x;
		private final double y;
		private final double z;
		private final boolean positionOne;

		private Placement(double x, double y, double z, boolean positionOne) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.positionOne = positionOne;
		}

		public double getX() {
			return x;
		}

		public double getY() {
			return y;
		}

		public double getZ() {
			return z;
		}

		public boolean isPositionOne() {
			return positionOne;
		}
	}
}
