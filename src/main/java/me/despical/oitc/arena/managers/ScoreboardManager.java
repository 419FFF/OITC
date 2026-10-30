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

package me.despical.oitc.arena.managers;

import me.clip.placeholderapi.PlaceholderAPI;
import me.despical.commons.string.StringFormatUtils;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.handlers.ChatManager;
import me.despical.oitc.user.User;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * @author Despical
 * <p>
 * Created at 03.07.2029
 */
public class ScoreboardManager {

	private final Main plugin;
	private final Arena arena;
	private final ChatManager chatManager;
	private final Map<UUID, Sidebar> scoreboards = new ConcurrentHashMap<UUID, Sidebar>();

	public ScoreboardManager(Main plugin, Arena arena) {
		this.plugin = plugin;
		this.arena = arena;
		this.chatManager = plugin.getChatManager();
	}

	public void createScoreboard(Player player) {
		if (!plugin.getOption(ConfigPreferences.Option.SCOREBOARD_ENABLED) || player == null) {
			return;
		}

		Sidebar sidebar = new Sidebar(player);
		scoreboards.put(player.getUniqueId(), sidebar);
		sidebar.update(title(), lines(player));
	}

	public void removeScoreboard(Player player) {
		if (player != null) {
			scoreboards.remove(player.getUniqueId());
		}
	}

	public void stopAllScoreboards() {
		scoreboards.clear();
	}

	public Sidebar sidebar(Player player) {
		return player == null ? null : scoreboards.get(player.getUniqueId());
	}

	/**
	 * Paints each duos color onto every viewer sidebar. Safe to call again: an entry that is
	 * already on that color team is left alone, so the client does not redraw the nametag.
	 */
	public void applyTeams() {
		if (arena.getMode() != ArenaMode.DUOS) {
			return;
		}

		List<Player> viewers = arena.getPlayers();

		for (Player viewer : viewers) {
			Sidebar sidebar = scoreboards.get(viewer.getUniqueId());

			if (sidebar == null) {
				continue;
			}

			for (Player subject : viewers) {
				ArenaTeam team = arena.duos().team(subject);

				if (team == null) {
					sidebar.clearTag(subject);
					sidebar.hideNametag(subject, false);
				} else {
					sidebar.tag(subject, team.color().chat());
				}
			}
		}
	}

	public void refresh() {
		if (scoreboards.isEmpty()) {
			return;
		}

		String title = title();

		for (Map.Entry<UUID, Sidebar> entry : new ArrayList<Map.Entry<UUID, Sidebar>>(scoreboards.entrySet())) {
			Player player = plugin.getServer().getPlayer(entry.getKey());

			if (player == null || !player.isOnline()) {
				scoreboards.remove(entry.getKey());
				continue;
			}

			entry.getValue().update(title, lines(player));
		}

		applyTeams();
	}

	private String title() {
		String title = chatManager.message("Scoreboard.Title");
		return title == null ? "" : title;
	}

	private List<String> lines(Player player) {
		List<String> source;

		if (arena.isArenaState(ArenaState.IN_GAME, ArenaState.ENDING)) {
			source = chatManager.getStringList("Scoreboard.Content.Playing");
		} else {
			source = chatManager.getStringList("Scoreboard.Content." + arena.getArenaState().getDefaultName());
		}

		User user = plugin.getUserManager().getUser(player);
		boolean teams = arena.getMode() == ArenaMode.DUOS && arena.isArenaState(ArenaState.IN_GAME, ArenaState.ENDING);
		List<String> formatted = new ArrayList<String>();
		boolean placed = false;

		for (String line : source) {
			if (teams && line != null && line.contains("%top_player_")) {
				if (!placed) {
					addTeamLines(formatted);
					placed = true;
				}

				continue;
			}

			String text = formatScoreboardLine(line == null ? "" : line, user);

			if ("%empty%".equals(text)) {
				continue;
			}

			formatted.add(text);
		}

		if (teams && !placed) {
			List<String> withTeams = new ArrayList<String>();
			addTeamLines(withTeams);
			withTeams.addAll(formatted);
			return withTeams;
		}

		return formatted;
	}

	private void addTeamLines(List<String> formatted) {
		for (ArenaTeam team : arena.duos().ranked()) {
			String line = chatManager.message("Scoreboard.Top-Player-Format");
			line = line.replace("%player%", team.color().code() + team.color().getName());
			line = line.replace("%score%", Integer.toString(team.score()));
			formatted.add(chatManager.coloredRawMessage(line));
		}
	}

	private String formatScoreboardLine(String line, User user) {
		String map = arena.getMapName() == null ? "" : arena.getMapName();

		if (map.length() > 16) {
			map = map.substring(0, 16);
		}

		int kills = user.getStat(StatsStorage.StatisticType.LOCAL_KILLS);

		if (arena.getMode() == ArenaMode.DUOS) {
			ArenaTeam team = arena.duos().team(user.getPlayer());

			if (team != null) {
				kills = team.score();
			}
		}

		line = line.replace("%time%", Integer.toString(arena.getTimer()));
		line = line.replace("%formatted_time%", StringFormatUtils.formatIntoMMSS(arena.getTimer()));
		line = line.replace("%map_name%", map);
		line = line.replace("%players%", Integer.toString(arena.getPlayers().size()));
		line = line.replace("%max_players%", Integer.toString(arena.getMaximumPlayers()));
		line = line.replace("%min_players%", Integer.toString(arena.getMinimumPlayers()));
		line = line.replace("%kills%", Integer.toString(kills));
		line = line.replace("%deaths%", Integer.toString(user.getStat(StatsStorage.StatisticType.LOCAL_DEATHS)));
		line = line.replace("%kill_streak%", Integer.toString(user.getStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK)));

		Map<Player, Integer> leaderboard = getSortedLeaderboard();

		for (int i = 0, size = arena.getPlayersLeft().size(); i <= arena.getMaximumPlayers(); i++) {
			line = line.replace("%top_player_" + (i + 1) + "%", size > i ? formatTopPlayer(leaderboard, getTopPlayerName(leaderboard, i), i) : "%empty%");
		}

		if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
			line = PlaceholderAPI.setPlaceholders(user.getPlayer(), line);
		}

		return chatManager.coloredRawMessage(line);
	}

	public Map<Player, Integer> getSortedLeaderboard() {
		Map<Player, Integer> statistics = arena.getPlayersLeft()
			.stream()
			.collect(Collectors.toMap(player -> player, player -> StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_KILLS), (a, b) -> b));

		return statistics.entrySet().stream().sorted(Map.Entry.<Player, Integer>comparingByValue().reversed()).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
	}

	@NotNull
	public String getTopPlayerName(Map<Player, Integer> leaderboard, int rank) {
		List<String> names = leaderboard.keySet()
			.stream()
			.map(Player::getName)
			.collect(Collectors.toList());

		return rank < leaderboard.size() ? names.get(rank) : "";
	}

	@NotNull
	public String getTopPlayerName(int rank) {
		return this.getTopPlayerName(getSortedLeaderboard(), rank);
	}

	public int getTopPlayerScore(Map<Player, Integer> leaderboard, int rank) {
		List<Integer> scores = new ArrayList<>(leaderboard.values());

		return rank < leaderboard.size() ? scores.get(rank) : 0;
	}

	public int getRank(Map<Player, Integer> leaderboard, Player player) {
		List<Player> ranks = new ArrayList<>(leaderboard.keySet());

		for (int i = 0; i < ranks.size(); i++) {
			if (ranks.get(i).equals(player)) {
				return i + 1;
			}
		}

		return 0;
	}

	public int getRank(Player player) {
		if (arena.getMode() == ArenaMode.DUOS) {
			return arena.duos().rank(player);
		}

		return this.getRank(getSortedLeaderboard(), player);
	}

	private String formatTopPlayer(Map<Player, Integer> leaderboard, String player, int rank) {
		String formatted = chatManager.message("Scoreboard.Top-Player-Format");

		formatted = formatted.replace("%player%", player);
		formatted = formatted.replace("%score%", Integer.toString(getTopPlayerScore(leaderboard, rank)));
		return formatted;
	}
}
