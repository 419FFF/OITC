package me.despical.oitc.arena.duos;

import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Two players, one color, one shared score.
 */
public final class ArenaTeam {

	static final int SIZE = 2;

	private final TeamColor color;
	private final List<UUID> members = new ArrayList<UUID>();
	private int banked;

	ArenaTeam(TeamColor color) {
		this.color = color;
	}

	public TeamColor color() {
		return color;
	}

	public int size() {
		return members.size();
	}

	public boolean full() {
		return members.size() >= SIZE;
	}

	public boolean contains(UUID id) {
		return members.contains(id);
	}

	void add(UUID id) {
		if (!members.contains(id) && members.size() < SIZE) {
			members.add(id);
		}
	}

	/**
	 * Drops the player and keeps the points they already scored.
	 */
	void remove(Player player) {
		remove(player, true);
	}

	/**
	 * @param bank keep this player's points on the team after they go. Switching teams must not bank,
	 *             or the same kills would count on both teams.
	 */
	void remove(Player player, boolean bank) {
		if (members.remove(player.getUniqueId()) && bank) {
			banked += StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_KILLS);
		}
	}

	void clear() {
		members.clear();
		banked = 0;
	}

	public int score() {
		int total = banked;

		for (UUID id : members) {
			Player player = Bukkit.getPlayer(id);

			if (player != null) {
				total += StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_KILLS);
			}
		}

		return total;
	}

	public boolean present(Arena arena) {
		for (Player player : online()) {
			if (arena.getPlayersLeft().contains(player)) {
				return true;
			}
		}

		return false;
	}

	public List<Player> online() {
		List<Player> players = new ArrayList<Player>();

		for (UUID id : members) {
			Player player = Bukkit.getPlayer(id);

			if (player != null && player.isOnline()) {
				players.add(player);
			}
		}

		return players;
	}
}
