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
	private static final Map<UUID, Sidebar> plainTabs = new HashMap<UUID, Sidebar>();

	public static boolean shouldHide() {
		return hide;
	}

	public static void refreshTab(Arena arena) {
		if (arena == null) {
			return;
		}

		for (Player player : arena.getPlayers()) {
			updateNameTagsVisibility(player);
		}
	}

	/**
	 * Drop this player's tab entry from every arena board and forget a plain board created for them.
	 */
	public static void releaseTab(Player subject) {
		if (subject == null) {
			return;
		}

		plainTabs.remove(subject.getUniqueId());

		for (Player viewer : plugin.getServer().getOnlinePlayers()) {
			if (viewer.equals(subject)) {
				continue;
			}

			Arena arena = plugin.getArenaRegistry().getArena(viewer);

			if (arena == null || !arena.getPlayers().contains(viewer)) {
				continue;
			}

			Sidebar sidebar = existingBoard(viewer, arena);

			if (sidebar != null) {
				sidebar.clearTag(subject);
			}
		}
	}

	public static void updateNameTagsVisibility(Player subject) {
		if (subject == null) {
			return;
		}

		Arena subjectArena = plugin.getArenaRegistry().getArena(subject);

		if (subjectArena != null && TabFormat.enabled(plugin)) {
			String list = subject.getPlayerListName();

			if (list != null && !list.equals(subject.getName())) {
				subject.setPlayerListName(null);
			}
		}

		for (Player viewer : plugin.getServer().getOnlinePlayers()) {
			Arena arena = plugin.getArenaRegistry().getArena(viewer);

			if (arena == null || !arena.getPlayers().contains(viewer)) {
				continue;
			}

			Sidebar sidebar = viewerBoard(viewer, arena);

			if (sidebar == null) {
				continue;
			}

			boolean playing = arena.getPlayers().contains(subject);

			if (!playing) {
				sidebar.clearTag(subject);
				continue;
			}

			boolean duos = arena.getMode() == ArenaMode.DUOS;
			ArenaTeam team = duos ? arena.duos().team(subject) : null;

			if (!TabFormat.enabled(plugin)) {
				if (duos) {
					if (team == null) {
						sidebar.clearTag(subject);
					} else {
						sidebar.tag(subject, team.color().chat());
					}
				} else if (nameTagsHidden) {
					sidebar.hideNametag(subject, arena.getArenaState() == ArenaState.IN_GAME);
				}

				continue;
			}

			boolean hideTag = !duos && nameTagsHidden && arena.getArenaState() == ArenaState.IN_GAME;
			String prefix = TabFormat.prefix(plugin, arena.getMode(), subject, team);
			String suffix = TabFormat.suffix(plugin, arena.getMode(), subject, team);

			if (duos && team == null && prefix.isEmpty() && suffix.isEmpty()) {
				sidebar.clearTag(subject);
				continue;
			}

			if (!duos && !hideTag && prefix.isEmpty() && suffix.isEmpty()) {
				sidebar.clearTag(subject);
				continue;
			}

			NameTagVisibility visibility = hideTag ? NameTagVisibility.NEVER : NameTagVisibility.ALWAYS;
			sidebar.formatEntry(subject, prefix, suffix, visibility);
		}
	}

	private static Sidebar existingBoard(Player viewer, Arena arena) {
		Sidebar sidebar = arena.getScoreboardManager().sidebar(viewer);
		return sidebar != null ? sidebar : plainTabs.get(viewer.getUniqueId());
	}

	private static Sidebar viewerBoard(Player viewer, Arena arena) {
		Sidebar sidebar = arena.getScoreboardManager().sidebar(viewer);

		if (sidebar != null) {
			return sidebar;
		}

		if (plugin.getOption(ConfigPreferences.Option.SCOREBOARD_ENABLED)) {
			return null;
		}

		Sidebar plain = plainTabs.get(viewer.getUniqueId());

		if (plain != null && viewer.getScoreboard() != plain.getBoard()) {
			plainTabs.remove(viewer.getUniqueId());
			plain = null;
		}

		if (plain != null) {
			return plain;
		}

		if (arena.getArenaState() == ArenaState.ENDING || arena.getArenaState() == ArenaState.RESTARTING) {
			return null;
		}

		plain = new Sidebar(viewer, false);
		plainTabs.put(viewer.getUniqueId(), plain);
		return plain;
	}
}