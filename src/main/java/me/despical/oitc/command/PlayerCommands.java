package me.despical.oitc.command;

import me.despical.commandframework.CommandArguments;
import me.despical.commandframework.annotations.Command;
import me.despical.commons.string.StringUtils;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.SpectateManager;
import me.despical.oitc.user.User;
import me.despical.oitc.user.data.MySQLStatistics;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static me.despical.oitc.api.StatsStorage.StatisticType.*;

/**
 * @author Despical
 * <p>
 * Created at 3.07.2023
 */
public class PlayerCommands extends AbstractCommandHandler {

	@Command(
		name = "oitc.join",
		usage = "/oitc join <arena>",
		senderType = Command.SenderType.PLAYER
	)
	public void joinCommand(Player player, CommandArguments arguments) {
		if (arguments.isArgumentsEmpty()) {
			player.sendMessage(chatManager.prefixedMessage("commands.type_arena_name"));
			return;
		}

		Arena arena = plugin.getArenaRegistry().getArena(arguments.getArgument(0));

		if (arena != null) {
			ArenaManager.joinAttempt(player, arena);
			return;
		}

		player.sendMessage(chatManager.prefixedMessage("commands.no_arena_like_that"));
	}

	@Command(
		name = "oitc.randomjoin",
		usage = "/oitc randomjoin",
		senderType = Command.SenderType.PLAYER
	)
	public void randomJoinCommand(CommandArguments arguments) {
		if (plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
			return;
		}

		List<Arena> arenas = plugin.getArenaRegistry().getArenas()
			.stream()
			.filter(arena -> arena.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING))
			.filter(arena -> arena.getPlayers().size() < arena.getMaximumPlayers())
			.sorted(Comparator.comparing(arena -> arena.getPlayers().size()))
			.collect(Collectors.toList());
		Player player = arguments.getSender();

		if (!arenas.isEmpty()) {
			int index = arenas.stream().allMatch(arena -> arena.getPlayers().isEmpty()) ? ThreadLocalRandom.current().nextInt(arenas.size()) : arenas.size() - 1;
			Arena arena = arenas.get(index);

			ArenaManager.joinAttempt(player, arena);
			return;
		}

		player.sendMessage(chatManager.prefixedMessage("commands.no_free_arenas"));
	}

	@Command(
		name = "oitc.leave",
		usage = "/oitc leave",
		senderType = Command.SenderType.PLAYER
	)
	public void leaveCommand(CommandArguments arguments) {
		Player player = arguments.getSender();

		if (SpectateManager.isSpectating(player)) {
			SpectateManager.leave(player);
			return;
		}

		if (plugin.getOption(ConfigPreferences.Option.DISABLE_LEAVE_COMMAND)) {
			return;
		}

		Arena arena = plugin.getArenaRegistry().getArena(player);

		if (arena == null) {
			player.sendMessage(chatManager.prefixedMessage("commands.not_playing", player));
			return;
		}

		if (plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
			plugin.getBungeeManager().connectToHub(player);
			return;
		}

		ArenaManager.leaveAttempt(player, arena);
	}

	@Command(
		name = "oitc.spectate",
		usage = "/oitc spectate <player>",
		desc = "Spectate a player who is in a match.",
		permission = "oitc.spectate",
		senderType = Command.SenderType.PLAYER
	)
	public void spectateCommand(CommandArguments arguments) {
		Player player = arguments.getSender();

		if (arguments.isArgumentsEmpty()) {
			player.sendMessage(chatManager.prefixedMessage("commands.correct_usage").replace("%usage%", "/oitc spectate <player>"));
			return;
		}

		if (plugin.getArenaRegistry().isInArena(player)) {
			player.sendMessage(SpectateManager.text("commands.spectate.in_match", "&cYou can't spectate while you are in a match. Leave with /oitc leave first."));
			return;
		}

		Optional<Player> targetOptional = arguments.getPlayer(0);

		if (!targetOptional.isPresent()) {
			player.sendMessage(chatManager.prefixedMessage("commands.admin-commands.player-not-found"));
			return;
		}

		Player target = targetOptional.get();

		if (player.equals(target)) {
			player.sendMessage(SpectateManager.text("commands.spectate.self", "&cYou can't spectate yourself."));
			return;
		}

		Arena arena = plugin.getArenaRegistry().getArena(target);

		if (arena == null || arena.isArenaState(ArenaState.RESTARTING, ArenaState.INACTIVE)) {
			player.sendMessage(SpectateManager.text("commands.spectate.not_in_match", "&c%player% is not in a match.").replace("%player%", target.getName()));
			return;
		}

		SpectateManager.spectate(player, target, arena);
	}

	@Command(
		name = "oitc.stats",
		usage = "/oitc stats <player>",
		senderType = Command.SenderType.PLAYER
	)
	public void statsCommand(CommandArguments arguments) {
		Player sender = arguments.getSender();
		User user = plugin.getUserManager().getUser(sender);

		if (arguments.isArgumentsEmpty()) {
			chatManager.getStringList("commands.stats_command.messages").stream().map(message -> formatStats(message, true, user)).forEach(sender::sendMessage);
			return;
		}

		Optional<Player> targetOptional = arguments.getPlayer(0);

		if (!targetOptional.isPresent()) {
			arguments.sendMessage(chatManager.prefixedMessage("commands.admin-commands.player-not-found"));
			return;
		}

		targetOptional.ifPresent(player -> {
			User targetUser = plugin.getUserManager().getUser(player);
			boolean self = sender.equals(player);

			chatManager.getStringList("commands.stats_command.messages").stream().map(message -> formatStats(message, self, targetUser)).forEach(sender::sendMessage);
		});
	}

	private String formatStats(String message, boolean self, User user) {
		message = message.replace("%header%", chatManager.message("commands.stats_command." + (self ? "header" : "header_other")));
		message = message.replace("%kills%", KILLS.from(user));
		message = message.replace("%deaths%", DEATHS.from(user));
		message = message.replace("%wins%", WINS.from(user));
		message = message.replace("%loses%", LOSES.from(user));
		message = message.replace("%games_played%", GAMES_PLAYED.from(user));
		message = message.replace("%highest_score%", HIGHEST_SCORE.from(user));
		return chatManager.coloredRawMessage(message);
	}

	@Command(
		name = "oitc.top",
		usage = "/oitc top <statistic type>",
		senderType = Command.SenderType.PLAYER
	)
	public void leaderboardCommand(CommandArguments arguments) {
		String path = "commands.statistics.";

		if (arguments.isArgumentsEmpty()) {
			arguments.sendMessage(chatManager.prefixedMessage(path + "type_name"));
			return;
		}

		try {
			StatsStorage.StatisticType statisticType = StatsStorage.StatisticType.valueOf(arguments.getArgument(0).toUpperCase(java.util.Locale.ENGLISH));

			if (!statisticType.isPersistent()) {
				arguments.sendMessage(chatManager.prefixedMessage(path + "invalid_name"));
				return;
			}

			printLeaderboard(arguments.getSender(), statisticType);
		} catch (IllegalArgumentException e) {
			arguments.sendMessage(chatManager.prefixedMessage(path + "invalid_name"));
		}
	}

	private void printLeaderboard(CommandSender sender, StatsStorage.StatisticType statisticType) {
		Map<UUID, Integer> stats = StatsStorage.getStats(statisticType);
		sender.sendMessage(chatManager.message("commands.statistics.header"));

		String statistic = StringUtils.capitalize(statisticType.name().toLowerCase(java.util.Locale.ENGLISH).replace("_", " "));
		String emptyEntry = chatManager.message("commands.leaderboard_command.empty_entry");
		String unknownEntry = chatManager.message("commands.leaderboard_command.unknown_entry");

		for (int i = 0; i < 10; i++) {
			try {
				UUID current = (UUID) stats.keySet().toArray()[stats.keySet().toArray().length - 1];
				sender.sendMessage(formatMessage(statistic, plugin.getServer().getOfflinePlayer(current).getName(), i + 1, stats.get(current)));
				stats.remove(current);
			} catch (IndexOutOfBoundsException ex) {
				sender.sendMessage(formatMessage(statistic, emptyEntry, i + 1, 0));
			} catch (NullPointerException ex) {
				UUID current = (UUID) stats.keySet().toArray()[stats.keySet().toArray().length - 1];

				if (plugin.getUserManager().getDatabase() instanceof MySQLStatistics) {
					MySQLStatistics mySQLManager = (MySQLStatistics) plugin.getUserManager().getDatabase();
					try (Connection connection = mySQLManager.getDatabase().getConnection()) {
						Statement statement = connection.createStatement();
						ResultSet set = statement.executeQuery("SELECT name FROM " + ((MySQLStatistics) plugin.getUserManager().getDatabase()).getTableName() + " WHERE UUID='" + current.toString() + "'");

						if (set.next()) {
							sender.sendMessage(formatMessage(statistic, set.getString(1), i + 1, stats.get(current)));
							continue;
						}
					} catch (SQLException ignored) {}
				}

				sender.sendMessage(formatMessage(statistic, unknownEntry, i + 1, stats.get(current)));
			}
		}
	}

	private String formatMessage(String statisticName, String playerName, int position, int value) {
		String message = chatManager.message("commands.statistics.format");

		message = message.replace("%position%", Integer.toString(position));
		message = message.replace("%name%", playerName);
		message = message.replace("%value%", Integer.toString(value));
		message = message.replace("%statistic%", statisticName);
		return message;
	}
}