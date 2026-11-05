package me.despical.oitc.command;

import me.despical.commandframework.CommandArguments;
import me.despical.commandframework.CommandFramework;
import me.despical.commandframework.annotations.Command;
import me.despical.commandframework.annotations.Completer;
import me.despical.commons.configuration.ConfigUtils;
import me.despical.commons.miscellaneous.MiscUtils;
import me.despical.commons.string.StringMatcher;
import me.despical.commons.util.Strings;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.menu.setup.ArenaEditorMenu;
import me.despical.oitc.user.User;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * @author Despical
 * <p>
 * Created at 3.07.2023
 */
public class AdminCommands extends AbstractCommandHandler {

	@Command(
		name = "oitc",
		usage = "/oitc",
		desc = "Main command of the plugin."
	)
	public void mainCommand(CommandArguments arguments) {
		if (arguments.isArgumentsEmpty()) {
			arguments.sendMessage("&3This server is running &bOne in the Chamber {0} &3by &bDespical&3.", plugin.getDescription().getVersion());

			if (arguments.hasPermission("oitc.admin")) {
				arguments.sendMessage("&3Commands: &b/{0} help", arguments.getLabel());
			}

			return;
		}

		CommandFramework commandFramework = plugin.getCommandFramework();
		String label = arguments.getLabel(), arg = arguments.getArgument(0);
		List<String> commands = commandFramework.getSubCommands().stream().map(cmd -> cmd.name().replace(label + ".", "")).collect(Collectors.toList());
		List<StringMatcher.Match> matches = StringMatcher.match(arg, commands);

		if (!matches.isEmpty()) {
			Optional<Command> optionalMatch = commandFramework.getSubCommands().stream().filter(cmd -> cmd.name().equals(label + "." + matches.get(0).getMatch())).findFirst();

			if (optionalMatch.isPresent()) {
				String matchedName = getMatchingParts(optionalMatch.get().name(), label + "." + String.join(".", arguments.getArguments()));
				Optional<Command> matchedCommand = commandFramework.getSubCommands().stream().filter(cmd -> cmd.name().equals(matchedName)).findFirst();

				if (matchedCommand.isPresent()) {
					arguments.sendMessage(chatManager.prefixedMessage("Commands.Correct-Usage").replace("%usage%", matchedCommand.get().usage()));
					return;
				}

				arguments.sendMessage(chatManager.prefixedMessage("Commands.Did-You-Mean").replace("%command%", optionalMatch.get().usage()));
				return;
			}

			arguments.sendMessage(chatManager.prefixedMessage("Commands.Did-You-Mean").replace("%command%", '/' + label));
		}
	}

	@Command(
		name = "oitc.create",
		permission = "oitc.admin.create",
		desc = "Create an arena with default configuration.",
		usage = "/oitc create <arena name> [solos|1v1|duos]",
		senderType = Command.SenderType.PLAYER
	)
	public void createCommand(CommandArguments arguments) {
		Player player = arguments.getSender();

		if (arguments.isArgumentsEmpty()) {
			player.sendMessage(chatManager.prefixedRawMessage("&cPlease enter an name to create an arena!"));
			return;
		}

		String id = arguments.getArgument(0);
		ArenaMode mode = ArenaMode.SOLOS;

		if (arguments.getArguments().length > 1) {
			mode = ArenaMode.fromString(arguments.getArgument(1));

			if (mode == null) {
				player.sendMessage(chatManager.prefixedRawMessage("&cUnknown mode. Use &esolos&c, &e1v1 &cor &eduos&c."));
				return;
			}
		}

		if (arenaRegistry.isArena(id)) {
			player.sendMessage(chatManager.prefixedRawMessage("&cArena with that ID already contains!"));
			player.sendMessage(chatManager.prefixedRawMessage("&cTo check existing arenas use: /oitc list"));
			return;
		}

		final String path = "instances." + id + ".";
		final FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");

		config.set(path + "ready", false);
		config.set(path + "mapName", id);
		config.set(path + "mode", mode.getId());
		config.set(path + "minimumPlayers", 2);
		config.set(path + "maximumPlayers", mode.getMaximumPlayers());
		config.set(path + "playersSpawnPoints", new ArrayList<>());
		config.set(path + "signs", new ArrayList<>());

		ConfigUtils.saveConfig(plugin, config, "arenas");

		Arena arena = new Arena(id);
		arena.setMapName(id);
		arena.applyMode(mode);
		arena.setMinimumPlayers(2);

		arenaRegistry.registerArena(arena);

		player.sendMessage(chatManager.coloredRawMessage("&l--------------------------------------------"));
		MiscUtils.sendCenteredMessage(player, "&eInstance &a&l" + id + " &ecreated! &7(" + mode.getDisplayName() + ", max " + mode.getMaximumPlayers() + ")");
		player.sendMessage("");
		MiscUtils.sendCenteredMessage(player, "&aEdit this arena via /oitc edit &6" + id + "&a!");
		player.sendMessage("");
		MiscUtils.sendCenteredMessage(player, "&6Don't know where to start? Check out our wiki:");
		MiscUtils.sendCenteredMessage(player, "&7https://www.github.com/Despical/OITC/wiki");
		player.sendMessage(chatManager.coloredRawMessage("&l--------------------------------------------"));
	}

	@Command(
		name = "oitc.setlobby",
		permission = "oitc.admin.setlobby",
		desc = "Sets the lobby every arena sends players to.",
		usage = "/oitc setlobby",
		senderType = Command.SenderType.PLAYER
	)
	public void setLobbyCommand(CommandArguments arguments) {
		Player player = arguments.getSender();

		if (arenaRegistry.isInArena(player)) {
			player.sendMessage(chatManager.prefixedRawMessage("&cLeave your game before setting the lobby."));
			return;
		}

		if (!plugin.getLobbyManager().setLobbyLocation(player.getLocation())) {
			player.sendMessage(chatManager.prefixedRawMessage("&cCould not save the lobby location."));
			return;
		}

		player.sendMessage(chatManager.prefixedRawMessage("&6Lobby location set! &7Every arena sends players here."));
		player.sendMessage(chatManager.prefixedRawMessage("&7Run &e/oitc setlobby &7again to replace it."));
	}

	@Command(
		name = "oitc.delete",
		permission = "oitc.admin.delete",
		desc = "Delete specified arena and its data",
		usage = "/oitc delete <arena name>",
		senderType = Command.SenderType.PLAYER
	)
	public void deleteCommand(CommandArguments arguments) {
		if (arguments.isArgumentsEmpty()) {
			arguments.sendMessage(chatManager.prefixedMessage("commands.type_arena_name"));
			return;
		}

		String arenaName = arguments.getArgument(0);
		Arena arena = arenaRegistry.getArena(arenaName);

		if (arena == null) {
			arguments.sendMessage(chatManager.prefixedMessage("commands.no_arena_like_that"));
			return;
		}

		arena.stop();

		ArenaManager.stopGame(true, arena);
		arenaRegistry.unregisterArena(arena);

		final FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
		config.set("instances." + arenaName, null);
		ConfigUtils.saveConfig(plugin, config, "arenas");

		plugin.getSignManager().loadSigns();

		arguments.sendMessage(chatManager.prefixedMessage("commands.removed_game_instance"));
	}

	@Command(
		name = "oitc.rename",
		permission = "oitc.admin.rename",
		desc = "Rename an arena. This changes the arena id, not the map name.",
		usage = "/oitc rename <arena> <new name>"
	)
	public void renameCommand(CommandArguments arguments) {
		if (arguments.getArguments().length != 2) {
			arguments.sendMessage(chatManager.prefixedRawMessage("&cUsage: &e/oitc rename <arena> <new name>"));
			return;
		}

		String oldId = arguments.getArgument(0);
		String newId = arguments.getArgument(1);
		Arena arena = arenaRegistry.getArena(oldId);

		if (arena == null) {
			arguments.sendMessage(chatManager.prefixedMessage("commands.no_arena_like_that"));
			return;
		}

		if (oldId.equals(newId)) {
			arguments.sendMessage(chatManager.prefixedRawMessage("&cThat arena is already named &e" + oldId + "&c."));
			return;
		}

		if (!validArenaId(newId)) {
			arguments.sendMessage(chatManager.prefixedRawMessage("&cThat name can't be used. Use letters, numbers, _ or -, and don't use &edefault&c."));
			return;
		}

		if (arenaRegistry.isArena(newId) || ConfigUtils.getConfig(plugin, "arenas").isConfigurationSection("instances." + newId)) {
			arguments.sendMessage(chatManager.prefixedRawMessage("&cAn arena named &e" + newId + " &calready exists."));
			return;
		}

		String mapName = arena.getMapName();

		if (!arenaRegistry.renameArena(arena, newId)) {
			arguments.sendMessage(chatManager.prefixedRawMessage("&cCouldn't rename &e" + oldId + "&c. Its saved data is missing."));
			return;
		}

		arguments.sendMessage(chatManager.prefixedRawMessage("&aRenamed &e" + oldId + " &ato &e" + newId + "&a."));
		arguments.sendMessage(chatManager.prefixedRawMessage("&7Join, edit, and signs use &e" + newId + "&7. The map name is still &e" + mapName + "&7."));
	}

	@Command(
		name = "oitc.list",
		permission = "oitc.admin.list",
		desc = "Get a list of registered arenas and their status",
		usage = "/oitc list",
		senderType = Command.SenderType.PLAYER
	)
	public void listCommand(CommandArguments arguments) {
		List<Arena> arenas = new ArrayList<>(arenaRegistry.getArenas());

		if (arenas.isEmpty()) {
			arguments.sendMessage(chatManager.prefixedMessage("commands.admin_commands.list_command.no_arenas_created"));
			return;
		}

		String arenaNames = arenas.stream().map(Arena::getId).collect(Collectors.joining(", "));
		arguments.sendMessage(chatManager.prefixedMessage("commands.admin_commands.list_command.format").replace("%list%", arenaNames));
	}

	@Command(
		name = "oitc.games",
		permission = "oitc.admin.games",
		desc = "List running games and the players in them",
		usage = "/oitc games"
	)
	public void gamesCommand(CommandArguments arguments) {
		List<Arena> arenas = new ArrayList<Arena>();

		for (Arena arena : arenaRegistry.getArenas()) {
			if (arena == null) {
				continue;
			}

			boolean live = arena.isArenaState(ArenaState.STARTING, ArenaState.IN_GAME, ArenaState.ENDING);
			boolean queued = arena.getArenaState() == ArenaState.WAITING_FOR_PLAYERS && !arena.getPlayers().isEmpty();

			if (live || queued) {
				arenas.add(arena);
			}
		}

		CommandSender sender = arguments.getSender();

		if (arenas.isEmpty()) {
			sender.sendMessage(chatManager.prefixedRawMessage("&cNo games are running."));
			return;
		}

		arenas.sort(Comparator.comparingInt(AdminCommands::gamesOrder).thenComparing(Arena::getId, String.CASE_INSENSITIVE_ORDER));
		sender.sendMessage(chatManager.prefixedRawMessage("&3Running games &b(" + arenas.size() + "&3):"));

		for (Arena arena : arenas) {
			List<Player> players = new ArrayList<Player>(arena.getPlayers());
			players.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));

			String map = arena.getMapName();
			String mapLabel = map != null && !map.isEmpty() && !map.equals(arena.getId()) ? " &8(&7" + map + "&8)" : "";
			String count = players.size() + (players.size() == 1 ? " player" : " players");

			sender.sendMessage(chatManager.coloredRawMessage("&b" + arena.getId() + mapLabel + " &8• &7" + arena.getMode().getDisplayName() + " &8• " + gamesState(arena.getArenaState()) + " &8• &7" + count));

			if (players.isEmpty()) {
				sender.sendMessage(chatManager.coloredRawMessage("&7  No players."));
				continue;
			}

			if (arena.getMode() == ArenaMode.DUOS) {
				Set<UUID> shown = new HashSet<UUID>();

				for (ArenaTeam team : arena.duos().teams()) {
					List<Player> members = new ArrayList<Player>();

					for (Player member : team.online()) {
						if (players.contains(member)) {
							members.add(member);
						}
					}

					if (members.isEmpty()) {
						continue;
					}

					members.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));

					for (Player member : members) {
						shown.add(member.getUniqueId());
					}

					sender.sendMessage(chatManager.coloredRawMessage("&7  " + team.color().code() + team.color().getName() + "&7: " + joinPlayers(members)));
				}

				List<Player> loose = new ArrayList<Player>();

				for (Player player : players) {
					if (!shown.contains(player.getUniqueId())) {
						loose.add(player);
					}
				}

				if (!loose.isEmpty()) {
					sender.sendMessage(chatManager.coloredRawMessage("&7  Unassigned: " + joinPlayers(loose)));
				}

				continue;
			}

			sender.sendMessage(chatManager.coloredRawMessage("&7  " + joinPlayers(players)));
		}
	}

	private static int gamesOrder(Arena arena) {
		switch (arena.getArenaState()) {
			case IN_GAME:
				return 0;
			case STARTING:
				return 1;
			case WAITING_FOR_PLAYERS:
				return 2;
			case ENDING:
				return 3;
			default:
				return 4;
		}
	}

	private static String gamesState(ArenaState state) {
		switch (state) {
			case IN_GAME:
				return "&aPlaying";
			case STARTING:
				return "&eStarting";
			case WAITING_FOR_PLAYERS:
				return "&7Waiting";
			case ENDING:
				return "&cEnding";
			default:
				return "&7" + state.getDefaultName();
		}
	}

	private static String joinPlayers(List<Player> players) {
		StringBuilder line = new StringBuilder();

		for (int i = 0; i < players.size(); i++) {
			if (i > 0) {
				line.append("&7, ");
			}

			Player player = players.get(i);
			User user = plugin.getUserManager().getUser(player);

			if (user.isSpectator()) {
				line.append("&7").append(player.getName()).append(" &8(spec)");
			} else {
				line.append("&f").append(player.getName());
			}
		}

		return line.toString();
	}

	@Command(
		name = "oitc.forcestart",
		permission = "oitc.admin.forcestart",
		desc = "Forces arena to start without waiting time",
		usage = "/oitc forcestart",
		senderType = Command.SenderType.PLAYER
	)
	public void forceStartCommand(CommandArguments arguments) {
		Player player = arguments.getSender();
		Arena arena = arenaRegistry.getArena(player);

		if (arena == null) {
			player.sendMessage(chatManager.prefixedMessage("commands.not_playing", player));
			return;
		}

		if (arena.getPlayers().size() < 2) {
			arena.broadcastMessage(chatManager.formatMessage(arena, "in_game.messages.lobby_messages.waiting_for_players"));
			return;
		}

		if (arena.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING)) {
			if (arena.isForceStart()) {
				player.sendMessage(chatManager.message("in_game.messages.already-force-start"));
				return;
			}

			arena.setTimer(0);
			arena.setForceStart(true);
			arena.setArenaState(ArenaState.STARTING);
			arena.broadcastMessage(chatManager.prefixedMessage("in_game.messages.admin_messages.set_starting_in_to_0"));
		}
	}

	@Command(
		name = "oitc.reload",
		permission = "oitc.admin.reload",
		desc = "Reloads the configuration files.",
		usage = "/oitc reload"
	)
	public void reloadCommand(CommandArguments arguments) {
		plugin.reload();

		arguments.sendMessage("&aSystem files reloaded successfully!");
	}

	@Command(
		name = "oitc.stop",
		permission = "oitc.admin.stop",
		desc = "Stop the arena that you're in",
		usage = "/oitc stop",
		senderType = Command.SenderType.PLAYER
	)
	public void stopCommand(CommandArguments arguments) {
		Player player = arguments.getSender();
		Arena arena = arenaRegistry.getArena(player);

		if (arena == null) {
			player.sendMessage(chatManager.prefixedMessage("commands.not_playing", player));
			return;
		}

		if (arena.getArenaState() != ArenaState.ENDING) {
			ArenaManager.stopGame(true, arena);
		}
	}

	@Command(
		name = "oitc.edit",
		permission = "oitc.admin.edit",
		desc = "Open arena editor for specified arena",
		usage = "/oitc edit <arena name>",
		senderType = Command.SenderType.PLAYER
	)
	public void editCommand(CommandArguments arguments) {
		if (arguments.isArgumentsEmpty()) {
			arguments.sendMessage(chatManager.prefixedMessage("commands.type_arena_name"));
			return;
		}

		Arena arena = arenaRegistry.getArena(arguments.getArgument(0));

		if (arena == null) {
			arguments.sendMessage(chatManager.prefixedMessage("Commands.no_arena_like_that"));
			return;
		}

		final User user = plugin.getUserManager().getUser(arguments.getSender());

		new ArenaEditorMenu(plugin, user, arena).showGui();
	}

	@SuppressWarnings("deprecation")
	@Command(
		name = "oitc.help",
		usage = "/oitc help",
		desc = "Displays a list of available commands along with their descriptions.",
		permission = "oitc.admin.help"
	)
	public void helpCommand(CommandArguments arguments) {
		final boolean isPlayer = arguments.isSenderPlayer();
		final CommandSender sender = arguments.getSender();

		MiscUtils.sendCenteredMessage(arguments.getSender(), "&3&lOne in the Chamber");
		MiscUtils.sendCenteredMessage(arguments.getSender(), "&3[&boptional argument&3] &b- &3<&brequired argument&3>");
		arguments.sendMessage("");

		for (final Command command : plugin.getCommandFramework().getSubCommands()) {
			String usage = formatCommandUsage(command.usage()), desc = command.desc();

			if (desc.isEmpty()) continue;

			if (isPlayer) {
				((Player) sender).spigot().sendMessage(
					new ComponentBuilder(ChatColor.DARK_GRAY + " • ")
						.append(usage)
						.color(ChatColor.AQUA)
						.event(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command.usage()))
						.event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText(desc)))
						.create());
			} else {
				arguments.sendMessage(" &8• &b" + usage + " &3- &b" + desc);
			}
		}

		if (isPlayer) {
			final Player player = arguments.getSender();
			player.sendMessage("");
			player.spigot().sendMessage(new ComponentBuilder("TIP:").color(ChatColor.YELLOW).bold(true)
				.append(" Try to ", ComponentBuilder.FormatRetention.NONE).color(ChatColor.GRAY)
				.append("hover").color(ChatColor.WHITE).underlined(true)
				.event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText(ChatColor.LIGHT_PURPLE + "Hover on the commands to get info about them.")))
				.append(" or ", ComponentBuilder.FormatRetention.NONE).color(ChatColor.GRAY)
				.append("click").color(ChatColor.WHITE).underlined(true)
				.event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText(ChatColor.LIGHT_PURPLE + "Click on the commands to insert them in the chat.")))
				.append(" on the commands!", ComponentBuilder.FormatRetention.NONE).color(ChatColor.GRAY)
				.create());
		}
	}

	@Completer(
		name = "oitc"
	)
	public List<String> onTabComplete(CommandArguments arguments) {
		final List<String> completions = new ArrayList<>(), commands = plugin.getCommandFramework().getSubCommands().stream().map(cmd -> cmd.name().replace(arguments.getLabel() + '.', "")).collect(Collectors.toList());
		final String args[] = arguments.getArguments(), arg = args[0];

		if (args.length == 1) {
			List<String> options = arguments.hasPermission("oitc.admin") ? commands : new ArrayList<String>(Arrays.asList("top", "stats", "join", "leave", "randomjoin", "arenas", "gui", "howto"));

			if (!arguments.hasPermission("oitc.admin") && arguments.hasPermission("oitc.admin.games")) {
				options.add("games");
			}

			if (!arguments.hasPermission("oitc.admin") && arguments.hasPermission("oitc.admin.spectate")) {
				options.add("spectate");
			}

			return StringUtil.copyPartialMatches(arg, options, completions);
		}

		if (args.length == 2) {
			if (arg.equalsIgnoreCase("top")) {
				return StringUtil.copyPartialMatches(args[1], Arrays.asList("kills", "deaths", "games_played", "highest_score", "loses", "wins"), completions);
			}

			if (arg.equalsIgnoreCase("stats") || arg.equalsIgnoreCase("spectate")) {
				return StringUtil.copyPartialMatches(args[1], plugin.getServer().getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), completions);
			}

			if (arg.equalsIgnoreCase("arenas") || arg.equalsIgnoreCase("gui")) {
				return StringUtil.copyPartialMatches(args[1], Arrays.asList("solos", "1v1", "duos"), completions);
			}

			if (arg.equalsIgnoreCase("spawns")) {
				return StringUtil.copyPartialMatches(args[1], Arrays.asList("copy", "paste"), completions);
			}

			if (Arrays.asList("delete", "edit", "join", "rename").contains(arg)) {
				final List<String> arenas = arenaRegistry.getArenas().stream().map(Arena::getId).sorted().collect(Collectors.toList());

				return StringUtil.copyPartialMatches(args[1], arenas, completions);
			}
		}

		if (args.length == 3 && arg.equalsIgnoreCase("create")) {
			return StringUtil.copyPartialMatches(args[2], Arrays.asList("solos", "1v1", "duos"), completions);
		}

		if (args.length == 3 && arg.equalsIgnoreCase("spawns") && (args[1].equalsIgnoreCase("copy") || args[1].equalsIgnoreCase("paste"))) {
			final List<String> arenas = arenaRegistry.getArenas().stream().map(Arena::getId).sorted().collect(Collectors.toList());

			return StringUtil.copyPartialMatches(args[2], arenas, completions);
		}

		if (args.length >= 4 && arg.equalsIgnoreCase("spawns") && args[1].equalsIgnoreCase("copy")) {
			return StringUtil.copyPartialMatches(args[args.length - 1], Arrays.asList("all"), completions);
		}

		if (args.length >= 4 && arg.equalsIgnoreCase("spawns") && args[1].equalsIgnoreCase("paste")) {
			return StringUtil.copyPartialMatches(args[args.length - 1], Arrays.asList("append", "-o"), completions);
		}

		return completions;
	}

	public String getMatchingParts(String matched, String current) {
		String[] matchedArray = matched.split("\\."), currentArray = current.split("\\.");
		int max = Math.min(matchedArray.length, currentArray.length);
		List<String> matchingParts = new ArrayList<>();

		for (int i = 0; i < max; i++) {
			if (matchedArray[i].equals(currentArray[i])) {
				matchingParts.add(matchedArray[i]);
			}
		}

		return String.join(".", matchingParts);
	}

	private boolean validArenaId(String id) {
		if (id == null || id.isEmpty() || id.length() > 32 || id.equalsIgnoreCase("default")) {
			return false;
		}

		for (int i = 0; i < id.length(); i++) {
			char c = id.charAt(i);

			if ((c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && (c < '0' || c > '9') && c != '_' && c != '-') {
				return false;
			}
		}

		return true;
	}

	private String formatCommandUsage(String usage) {
		usage = "&3" + usage;

		final char[] array = usage.toCharArray();
		final StringBuilder buffer = new StringBuilder(usage);

		for (int i = 0; i < array.length; i++) {
			if (array[i] == '[' || array[i] == '<') {
				buffer.insert(i, "&b");
				return Strings.format(buffer.toString());
			}
		}

		return Strings.format(usage);
	}
}