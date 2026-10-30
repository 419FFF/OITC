package me.despical.oitc.arena.duos;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Reads a slopCore party from the shared database. A missing or older slopCore returns no party.
 */
public final class PartyHook {

	private PartyHook() {
	}

	public static Player partner(Player player) {
		if (player == null) {
			return null;
		}

		List<UUID> members = members(player.getUniqueId());

		if (members.size() != 2) {
			return null;
		}

		for (UUID id : members) {
			if (!id.equals(player.getUniqueId())) {
				return Bukkit.getPlayer(id);
			}
		}

		return null;
	}

	private static List<UUID> members(UUID uuid) {
		Plugin plugin = Bukkit.getPluginManager().getPlugin("slopCore");

		if (plugin == null || !plugin.isEnabled()) {
			return Collections.emptyList();
		}

		try {
			Class<?> api = Class.forName("com.slop.core.api.NetworkAPI");
			Method getter = api.getMethod("get");
			Object instance = getter.invoke(null);
			Object result = api.getMethod("partyMembers", UUID.class).invoke(instance, uuid);

			if (!(result instanceof List)) {
				return Collections.emptyList();
			}

			List<UUID> members = new ArrayList<UUID>();

			for (Object value : (List<?>) result) {
				if (value instanceof UUID) {
					members.add((UUID) value);
				}
			}

			return members;
		} catch (ReflectiveOperationException exception) {
			return Collections.emptyList();
		}
	}
}
