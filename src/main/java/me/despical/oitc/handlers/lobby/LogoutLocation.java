package me.despical.oitc.handlers.lobby;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Writes a location into the data Spigot saves when a player disconnects.
 * {@link Player#teleport(Location)} returns false once the connection is closed,
 * so a quit during a round otherwise reloads the player where they were standing.
 */
public final class LogoutLocation {

	private LogoutLocation() {
	}

	public static void apply(Player player, Location location) {
		if (player == null || location == null || location.getWorld() == null) {
			return;
		}

		try {
			Object handle = player.getClass().getMethod("getHandle").invoke(player);
			Object world = location.getWorld().getClass().getMethod("getHandle").invoke(location.getWorld());
			Object provider = field(world.getClass(), "worldProvider").get(world);
			int dimension = ((Number) provider.getClass().getMethod("getDimension").invoke(provider)).intValue();

			field(handle.getClass(), "world").set(handle, world);
			field(handle.getClass(), "dimension").setInt(handle, dimension);
			field(handle.getClass(), "fallDistance").setFloat(handle, 0F);

			Method setLocation = handle.getClass().getMethod("setLocation", double.class, double.class, double.class, float.class, float.class);
			setLocation.invoke(handle, location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
		} catch (ReflectiveOperationException exception) {
			Bukkit.getLogger().warning("Could not save " + player.getName() + "'s logout location: " + exception.getMessage());
		}
	}

	private static Field field(Class<?> type, String name) throws NoSuchFieldException {
		Class<?> current = type;

		while (current != null) {
			try {
				Field found = current.getDeclaredField(name);
				found.setAccessible(true);
				return found;
			} catch (NoSuchFieldException ignored) {
				current = current.getSuperclass();
			}
		}

		throw new NoSuchFieldException(name);
	}
}
