package me.despical.oitc.arena.duos;

import me.despical.oitc.arena.SlopParties;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * The other player in a slopCore party of two, for pairing them up in duos.
 */
public final class PartyHook {

	private PartyHook() {
	}

	public static Player partner(Player player) {
		if (player == null) {
			return null;
		}

		List<UUID> members = SlopParties.members(player);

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

}
