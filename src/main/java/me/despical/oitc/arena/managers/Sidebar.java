package me.despical.oitc.arena.managers;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.NameTagVisibility;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sidebar that keeps one entry per row. Lines change by updating the team text,
 * so the client does not remove and re-add the row.
 */
public final class Sidebar {

	private static final int ROWS = 15;

	private final Scoreboard board;
	private final Objective objective;
	private final Team[] rows = new Team[ROWS];
	private final String[] entries = new String[ROWS];
	private final String[] text = new String[ROWS];
	private final int[] scores = new int[ROWS];
	private String title = "";
	private int shown;
	private Team hidden;
	private final Map<String, String> tabIds = new HashMap<String, String>();
	private int tabSeq;

	public Sidebar(Player player) {
		this(player, true);
	}

	public Sidebar(Player player, boolean display) {
		this.board = Bukkit.getScoreboardManager().getNewScoreboard();
		this.objective = board.registerNewObjective("oitc", "dummy");

		if (display) {
			this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
		}

		this.objective.setDisplayName("OITC");

		for (int i = 0; i < ROWS; i++) {
			entries[i] = ChatColor.values()[i].toString() + ChatColor.RESET;
			rows[i] = board.registerNewTeam("l" + i);
			rows[i].addEntry(entries[i]);
			scores[i] = -1;
		}

		player.setScoreboard(board);
	}

	public Scoreboard getBoard() {
		return board;
	}

	/**
	 * One team per player, like BedWars tab entries. Prefix and suffix sit beside the name.
	 * An entry that is already on that team is left in place.
	 */
	public void formatEntry(Player subject, String prefix, String suffix, NameTagVisibility visibility) {
		if (subject == null) {
			return;
		}

		String name = subject.getName();
		String id = teamId(name);
		Team team = board.getTeam(id);

		if (team == null) {
			team = board.registerNewTeam(id);
			team.setCanSeeFriendlyInvisibles(false);
		}

		String safePrefix = prefix == null ? "" : prefix;
		String safeSuffix = suffix == null ? "" : suffix;

		if (!safePrefix.equals(team.getPrefix())) {
			team.setPrefix(safePrefix);
		}

		if (!safeSuffix.equals(team.getSuffix())) {
			team.setSuffix(safeSuffix);
		}

		if (team.getNameTagVisibility() != visibility) {
			team.setNameTagVisibility(visibility);
		}

		if (!team.hasEntry(name)) {
			strip(name);
			team.addEntry(name);
		}
	}

	public void update(String title, List<String> lines) {
		String nextTitle = title == null ? "" : title;

		if (nextTitle.length() > 32) {
			nextTitle = nextTitle.substring(0, 32);
		}

		if (!nextTitle.equals(this.title)) {
			objective.setDisplayName(nextTitle);
			this.title = nextTitle;
		}

		int count = Math.min(ROWS, lines == null ? 0 : lines.size());

		for (int i = 0; i < count; i++) {
			String line = lines.get(i) == null ? "" : lines.get(i);
			int score = count - i;

			if (!line.equals(text[i])) {
				apply(rows[i], i, line);
				text[i] = line;
			}

			if (scores[i] != score) {
				objective.getScore(entries[i]).setScore(score);
				scores[i] = score;
			}
		}

		for (int i = count; i < shown; i++) {
			board.resetScores(entries[i]);
			text[i] = null;
			scores[i] = -1;
		}

		shown = count;
	}

	public void tag(Player subject, ChatColor color) {
		if (subject == null || color == null) {
			return;
		}

		String name = subject.getName();
		String id = "n" + color.ordinal();
		Team team = board.getTeam(id);

		if (team == null) {
			team = board.registerNewTeam(id);
			team.setPrefix(color.toString());
			team.setNameTagVisibility(NameTagVisibility.ALWAYS);
		}

		if (team.hasEntry(name)) {
			return;
		}

		clearTag(name);
		team.addEntry(name);
	}

	public void clearTag(Player subject) {
		if (subject != null) {
			clearTag(subject.getName());
		}
	}

	public void hideNametag(Player subject, boolean hide) {
		if (subject == null) {
			return;
		}

		String name = subject.getName();

		if (hide) {
			clearTag(name);
			Team team = hideTeam();

			if (!team.hasEntry(name)) {
				team.addEntry(name);
			}

			return;
		}

		if (hidden != null && hidden.hasEntry(name)) {
			hidden.removeEntry(name);
		}
	}

	private String teamId(String name) {
		String id = tabIds.get(name);

		if (id != null) {
			return id;
		}

		id = "t" + tabSeq++;
		tabIds.put(name, id);
		return id;
	}

	private void clearTag(String name) {
		strip(name);
	}

	private void strip(String name) {
		for (Team team : board.getTeams()) {
			String id = team.getName();

			if (id.startsWith("l")) {
				continue;
			}

			if (team.hasEntry(name)) {
				team.removeEntry(name);
			}
		}
	}

	private Team hideTeam() {
		if (hidden == null) {
			hidden = board.getTeam("hide");

			if (hidden == null) {
				hidden = board.registerNewTeam("hide");
			}

			hidden.setNameTagVisibility(NameTagVisibility.NEVER);
			hidden.setCanSeeFriendlyInvisibles(false);
		}

		return hidden;
	}

	private static void apply(Team team, int slot, String line) {
		String value = line.isEmpty() ? ChatColor.values()[slot].toString() : line;

		if (value.length() > 32) {
			value = value.substring(0, 32);
		}

		String prefix;
		String suffix;

		if (value.length() <= 16) {
			prefix = value;
			suffix = "";
		} else {
			int split = value.charAt(15) == ChatColor.COLOR_CHAR ? 15 : 16;
			prefix = value.substring(0, split);
			suffix = ChatColor.getLastColors(prefix) + value.substring(split);

			if (suffix.length() > 16) {
				suffix = suffix.substring(0, 16);

				if (suffix.charAt(suffix.length() - 1) == ChatColor.COLOR_CHAR) {
					suffix = suffix.substring(0, suffix.length() - 1);
				}
			}
		}

		if (!prefix.equals(team.getPrefix())) {
			team.setPrefix(prefix);
		}

		if (!suffix.equals(team.getSuffix())) {
			team.setSuffix(suffix);
		}
	}
}
