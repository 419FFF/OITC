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

import me.despical.commons.miscellaneous.PlayerUtils;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.arena.managers.Sidebar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.NameTagVisibility;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author Despical
 * <p>
 * Created at 02.07.2020
 */
public class ArenaUtils {

	private static final Main plugin = JavaPlugin.getPlugin(Main.class);

	public static void hidePlayer(Player p, Arena arena) {
		if (!hide) return;

		for (Player player : arena.getPlayers()) {
			PlayerUtils.hidePlayer(player, p, plugin);
		}
	}

	public static void showPlayer(Player p, Arena arena) {
		if (!hide) return;

		for (Player player : arena.getPlayers()) {
			PlayerUtils.showPlayer(player, p, plugin);
		}
	}

	public static void hidePlayersOutsideTheGame(Player player, Arena arena) {
		if (!hide) return;

		for (Player players : plugin.getServer().getOnlinePlayers()) {
			if (arena.getPlayers().contains(players)) {
				continue;
			}

			PlayerUtils.hidePlayer(player, players, plugin);
			PlayerUtils.hidePlayer(players, player, plugin);
		}
	}

	public static void showPlayersOutsideTheGame(Player player, Arena arena) {
		if (!hide) return;

		for (Player players : plugin.getServer().getOnlinePlayers()) {
			if (arena.getPlayers().contains(players)) {
				PlayerUtils.hidePlayer(player, players, plugin);
				PlayerUtils.hidePlayer(players, player, plugin);
				continue;
			}

			PlayerUtils.showPlayer(player, players, plugin);
			PlayerUtils.showPlayer(players, player, plugin);
		}
	}

	private final static boolean hide = plugin.getOption(ConfigPreferences.Option.HIDE_PLAYERS);
	private final static boolean nameTagsHidden = plugin.getOption(ConfigPreferences.Option.NAME_TAGS_HIDDEN);
	private static final Map<UUID, Scoreboard> nametagBoards = new HashMap<UUID, Scoreboard>();

	public static boolean shouldHide() {
		return hide;
	}

	public static void updateNameTagsVisibility(Player subject) {
		if (subject == null) {
			return;
		}

		for (Player viewer : plugin.getServer().getOnlinePlayers()) {
			Arena arena = plugin.getArenaRegistry().getArena(viewer);

			if (arena == null) {
				continue;
			}

			Sidebar sidebar = arena.getScoreboardManager().sidebar(viewer);

			if (arena.getMode() == ArenaMode.DUOS) {
				if (sidebar == null) {
					continue;
				}

				ArenaTeam team = arena.getPlayers().contains(subject) ? arena.duos().team(subject) : null;

				if (team == null) {
					sidebar.clearTag(subject);
					sidebar.hideNametag(subject, false);
				} else {
					sidebar.tag(subject, team.color().chat());
				}

				continue;
			}

			if (!nameTagsHidden) {
				continue;
			}

			boolean hideTag = arena.getArenaState() == ArenaState.IN_GAME;

			if (sidebar != null) {
				sidebar.hideNametag(subject, hideTag);
			} else {
				hideOnBoard(viewer, subject, hideTag);
			}
		}
	}

	/**
	 * Nametag hiding when this viewer has no OITC sidebar. The board is assigned once.
	 * Later updates only add or remove the entry, which is what was flickering the sidebar.
	 */
	private static void hideOnBoard(Player viewer, Player subject, boolean hideTag) {
		Scoreboard main = plugin.getServer().getScoreboardManager().getMainScoreboard();
		Scoreboard current = viewer.getScoreboard();
		Scoreboard board = current;

		if (board == null || board == main) {
			board = nametagBoards.get(viewer.getUniqueId());

			if (board == null) {
				board = plugin.getServer().getScoreboardManager().getNewScoreboard();
				nametagBoards.put(viewer.getUniqueId(), board);
			}
		}

		Team team = board.getTeam("OITCHide");

		if (team == null) {
			team = board.registerNewTeam("OITCHide");
			team.setCanSeeFriendlyInvisibles(false);
			team.setNameTagVisibility(NameTagVisibility.NEVER);
		}

		String name = subject.getName();

		if (hideTag) {
			if (!team.hasEntry(name)) {
				team.addEntry(name);
			}
		} else if (team.hasEntry(name)) {
			team.removeEntry(name);
		}

		if (viewer.getScoreboard() != board) {
			viewer.setScoreboard(board);
		}
	}
}