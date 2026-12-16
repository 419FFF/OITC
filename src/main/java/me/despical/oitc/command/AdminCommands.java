package me.despical.oitc.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.command.annotations.Command;
import me.despical.oitc.command.annotations.Completer;
import me.despical.oitc.command.annotations.Command.SenderType;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.miscellaneous.MiscUtils;
import me.despical.oitc.commons.string.StringMatcher;
import me.despical.oitc.commons.util.Strings;
import me.despical.oitc.menu.setup.ArenaEditorMenu;
import me.despical.oitc.user.User;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.ClickEvent.Action;
import net.md_5.bungee.api.chat.ComponentBuilder.FormatRetention;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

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

      } else {
         CommandFramework commandFramework = plugin.getCommandFramework();
         String label = arguments.getLabel();
         String arg = arguments.getArgument(0);
         List<String> commands = (List)commandFramework.getSubCommands().stream().map((cmd) -> cmd.name().replace(label + ".", "")).collect(Collectors.toList());
         List<StringMatcher.Match> matches = StringMatcher.match(arg, commands);
         if (!matches.isEmpty()) {
            Optional<Command> optionalMatch = commandFramework.getSubCommands().stream().filter((cmd) -> cmd.name().equals(label + "." + ((StringMatcher.Match)matches.get(0)).getMatch())).findFirst();
            if (optionalMatch.isPresent()) {
               String matchedName = this.getMatchingParts(((Command)optionalMatch.get()).name(), label + "." + String.join(".", arguments.getArguments()));
               Optional<Command> matchedCommand = commandFramework.getSubCommands().stream().filter((cmd) -> cmd.name().equals(matchedName)).findFirst();
               if (matchedCommand.isPresent()) {
                  arguments.sendMessage(chatManager.prefixedMessage("Commands.Correct-Usage").replace("%usage%", ((Command)matchedCommand.get()).usage()));
                  return;
               }

               arguments.sendMessage(chatManager.prefixedMessage("Commands.Did-You-Mean").replace("%command%", ((Command)optionalMatch.get()).usage()));
               return;
            }

            arguments.sendMessage(chatManager.prefixedMessage("Commands.Did-You-Mean").replace("%command%", '/' + label));
         }

      }
   }

   @Command(
      name = "oitc.create",
      permission = "oitc.admin.create",
      desc = "Create an arena with default configuration.",
      usage = "/oitc create <arena name> [solos|1v1|duos]",
      senderType = SenderType.PLAYER
   )
   public void createCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      if (arguments.isArgumentsEmpty()) {
         player.sendMessage(chatManager.prefixedRawMessage("&cPlease enter an name to create an arena!"));
      } else {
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
         } else {
            String path = "instances." + id + ".";
            FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
            config.set(path + "ready", false);
            config.set(path + "mapName", id);
            config.set(path + "mode", mode.getId());
            config.set(path + "minimumPlayers", 2);
            config.set(path + "maximumPlayers", mode.getMaximumPlayers());
            config.set(path + "playersSpawnPoints", new ArrayList());
            config.set(path + "signs", new ArrayList());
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
      }
   }

   @Command(
      name = "oitc.setlobby",
      permission = "oitc.admin.setlobby",
      desc = "Sets the lobby every arena sends players to.",
      usage = "/oitc setlobby",
      senderType = SenderType.PLAYER
   )
   public void setLobbyCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      if (arenaRegistry.isInArena(player)) {
         player.sendMessage(chatManager.prefixedRawMessage("&cLeave your game before setting the lobby."));
      } else if (!plugin.getLobbyManager().setLobbyLocation(player.getLocation())) {
         player.sendMessage(chatManager.prefixedRawMessage("&cCould not save the lobby location."));
      } else {
         player.sendMessage(chatManager.prefixedRawMessage("&6Lobby location set! &7Every arena sends players here."));
         player.sendMessage(chatManager.prefixedRawMessage("&7Run &e/oitc setlobby &7again to replace it."));
      }
   }

   @Command(
      name = "oitc.delete",
      permission = "oitc.admin.delete",
      desc = "Delete specified arena and its data",
      usage = "/oitc delete <arena name>",
      senderType = SenderType.PLAYER
   )
   public void deleteCommand(CommandArguments arguments) {
      if (arguments.isArgumentsEmpty()) {
         arguments.sendMessage(chatManager.prefixedMessage("commands.type_arena_name"));
      } else {
         String arenaName = arguments.getArgument(0);
         Arena arena = arenaRegistry.getArena(arenaName);
         if (arena == null) {
            arguments.sendMessage(chatManager.prefixedMessage("commands.no_arena_like_that"));
         } else {
            arena.stop();
            ArenaManager.stopGame(true, arena);
            arenaRegistry.unregisterArena(arena);
            FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
            config.set("instances." + arenaName, (Object)null);
            ConfigUtils.saveConfig(plugin, config, "arenas");
            plugin.getSignManager().loadSigns();
            arguments.sendMessage(chatManager.prefixedMessage("commands.removed_game_instance"));
         }
      }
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
      } else {
         String oldId = arguments.getArgument(0);
         String newId = arguments.getArgument(1);
         Arena arena = arenaRegistry.getArena(oldId);
         if (arena == null) {
            arguments.sendMessage(chatManager.prefixedMessage("commands.no_arena_like_that"));
         } else if (oldId.equals(newId)) {
            arguments.sendMessage(chatManager.prefixedRawMessage("&cThat arena is already named &e" + oldId + "&c."));
         } else if (!this.validArenaId(newId)) {
            arguments.sendMessage(chatManager.prefixedRawMessage("&cThat name can't be used. Use letters, numbers, _ or -, and don't use &edefault&c."));
         } else if (!arenaRegistry.isArena(newId) && !ConfigUtils.getConfig(plugin, "arenas").isConfigurationSection("instances." + newId)) {
            String mapName = arena.getMapName();
            if (!arenaRegistry.renameArena(arena, newId)) {
               arguments.sendMessage(chatManager.prefixedRawMessage("&cCouldn't rename &e" + oldId + "&c. Its saved data is missing."));
            } else {
               arguments.sendMessage(chatManager.prefixedRawMessage("&aRenamed &e" + oldId + " &ato &e" + newId + "&a."));
               arguments.sendMessage(chatManager.prefixedRawMessage("&7Join, edit, and signs use &e" + newId + "&7. The map name is still &e" + mapName + "&7."));
            }
         } else {
            arguments.sendMessage(chatManager.prefixedRawMessage("&cAn arena named &e" + newId + " &calready exists."));
         }
      }
   }

   @Command(
      name = "oitc.list",
      permission = "oitc.admin.list",
      desc = "Get a list of registered arenas and their status",
      usage = "/oitc list",
      senderType = SenderType.PLAYER
   )
   public void listCommand(CommandArguments arguments) {
      List<Arena> arenas = new ArrayList(arenaRegistry.getArenas());
      if (arenas.isEmpty()) {
         arguments.sendMessage(chatManager.prefixedMessage("commands.admin_commands.list_command.no_arenas_created"));
      } else {
         String arenaNames = (String)arenas.stream().map(Arena::getId).collect(Collectors.joining(", "));
         arguments.sendMessage(chatManager.prefixedMessage("commands.admin_commands.list_command.format").replace("%list%", arenaNames));
      }
   }

   @Command(
      name = "oitc.games",
      permission = "oitc.admin.games",
      desc = "List running games and the players in them",
      usage = "/oitc games"
   )
   public void gamesCommand(CommandArguments arguments) {
      List<Arena> arenas = new ArrayList();

      for(Arena arena : arenaRegistry.getArenas()) {
         if (arena != null) {
            boolean live = arena.isArenaState(ArenaState.STARTING, ArenaState.IN_GAME, ArenaState.ENDING);
            boolean queued = arena.getArenaState() == ArenaState.WAITING_FOR_PLAYERS && !arena.getPlayers().isEmpty();
            if (live || queued) {
               arenas.add(arena);
            }
         }
      }

      CommandSender sender = arguments.getSender();
      if (arenas.isEmpty()) {
         sender.sendMessage(chatManager.prefixedRawMessage("&cNo games are running."));
      } else {
         arenas.sort(Comparator.comparingInt(AdminCommands::gamesOrder).thenComparing(Arena::getId, String.CASE_INSENSITIVE_ORDER));
         sender.sendMessage(chatManager.prefixedRawMessage("&3Running games &b(" + arenas.size() + "&3):"));

         for(Arena arena : arenas) {
            List<Player> players = new ArrayList(arena.getPlayers());
            players.sort(Comparator.comparing(OfflinePlayer::getName, String.CASE_INSENSITIVE_ORDER));
            String map = arena.getMapName();
            String mapLabel = map != null && !map.isEmpty() && !map.equals(arena.getId()) ? " &8(&7" + map + "&8)" : "";
            String count = players.size() + (players.size() == 1 ? " player" : " players");
            sender.sendMessage(chatManager.coloredRawMessage("&b" + arena.getId() + mapLabel + " &8• &7" + arena.getMode().getDisplayName() + " &8• " + gamesState(arena.getArenaState()) + " &8• &7" + count));
            if (players.isEmpty()) {
               sender.sendMessage(chatManager.coloredRawMessage("&7  No players."));
            } else if (arena.getMode() != ArenaMode.DUOS) {
               sender.sendMessage(chatManager.coloredRawMessage("&7  " + joinPlayers(players)));
            } else {
               Set<UUID> shown = new HashSet();

               for(ArenaTeam team : arena.duos().teams()) {
                  List<Player> members = new ArrayList();

                  for(Player member : team.online()) {
                     if (players.contains(member)) {
                        members.add(member);
                     }
                  }

                  if (!members.isEmpty()) {
                     members.sort(Comparator.comparing(OfflinePlayer::getName, String.CASE_INSENSITIVE_ORDER));

                     for(Player member : members) {
                        shown.add(member.getUniqueId());
                     }

                     sender.sendMessage(chatManager.coloredRawMessage("&7  " + team.color().code() + team.color().getName() + "&7: " + joinPlayers(members)));
                  }
               }

               List<Player> loose = new ArrayList();

               for(Player player : players) {
                  if (!shown.contains(player.getUniqueId())) {
                     loose.add(player);
                  }
               }

               if (!loose.isEmpty()) {
                  sender.sendMessage(chatManager.coloredRawMessage("&7  Unassigned: " + joinPlayers(loose)));
               }
            }
         }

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

      for(int i = 0; i < players.size(); ++i) {
         if (i > 0) {
            line.append("&7, ");
         }

         Player player = (Player)players.get(i);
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
      senderType = SenderType.PLAYER
   )
   public void forceStartCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      Arena arena = arenaRegistry.getArena(player);
      if (arena == null) {
         player.sendMessage(chatManager.prefixedMessage("commands.not_playing", player));
      } else if (arena.getPlayers().size() < 2) {
         arena.broadcastMessage(chatManager.formatMessage(arena, "in_game.messages.lobby_messages.waiting_for_players"));
      } else {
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
      senderType = SenderType.PLAYER
   )
   public void stopCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      Arena arena = arenaRegistry.getArena(player);
      if (arena == null) {
         player.sendMessage(chatManager.prefixedMessage("commands.not_playing", player));
      } else {
         if (arena.getArenaState() != ArenaState.ENDING) {
            ArenaManager.stopGame(true, arena);
         }

      }
   }

   @Command(
      name = "oitc.edit",
      permission = "oitc.admin.edit",
      desc = "Open arena editor for specified arena",
      usage = "/oitc edit <arena name>",
      senderType = SenderType.PLAYER
   )
   public void editCommand(CommandArguments arguments) {
      if (arguments.isArgumentsEmpty()) {
         arguments.sendMessage(chatManager.prefixedMessage("commands.type_arena_name"));
      } else {
         Arena arena = arenaRegistry.getArena(arguments.getArgument(0));
         if (arena == null) {
            arguments.sendMessage(chatManager.prefixedMessage("Commands.no_arena_like_that"));
         } else {
            User user = plugin.getUserManager().getUser((Player)arguments.getSender());
            (new ArenaEditorMenu(plugin, user, arena)).showGui();
         }
      }
   }

   @Command(
      name = "oitc.help",
      usage = "/oitc help",
      desc = "Displays a list of available commands along with their descriptions.",
      permission = "oitc.admin.help"
   )
   public void helpCommand(CommandArguments arguments) {
      boolean isPlayer = arguments.isSenderPlayer();
      CommandSender sender = arguments.getSender();
      MiscUtils.sendCenteredMessage(arguments.getSender(), "&3&lOne in the Chamber");
      MiscUtils.sendCenteredMessage(arguments.getSender(), "&3[&boptional argument&3] &b- &3<&brequired argument&3>");
      arguments.sendMessage("");

      for(Command command : plugin.getCommandFramework().getSubCommands()) {
         String usage = this.formatCommandUsage(command.usage());
         String desc = command.desc();
         if (!desc.isEmpty()) {
            if (isPlayer) {
               ((Player)sender).spigot().sendMessage((new ComponentBuilder(ChatColor.DARK_GRAY + " • ")).append(usage).color(ChatColor.AQUA).event(new ClickEvent(Action.SUGGEST_COMMAND, command.usage())).event(new HoverEvent(net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText(desc))).create());
            } else {
               arguments.sendMessage(" &8• &b" + usage + " &3- &b" + desc);
            }
         }
      }

      if (isPlayer) {
         Player player = (Player)arguments.getSender();
         player.sendMessage("");
         player.spigot().sendMessage((new ComponentBuilder("TIP:")).color(ChatColor.YELLOW).bold(true).append(" Try to ", FormatRetention.NONE).color(ChatColor.GRAY).append("hover").color(ChatColor.WHITE).underlined(true).event(new HoverEvent(net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText(ChatColor.LIGHT_PURPLE + "Hover on the commands to get info about them."))).append(" or ", FormatRetention.NONE).color(ChatColor.GRAY).append("click").color(ChatColor.WHITE).underlined(true).event(new HoverEvent(net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT, TextComponent.fromLegacyText(ChatColor.LIGHT_PURPLE + "Click on the commands to insert them in the chat."))).append(" on the commands!", FormatRetention.NONE).color(ChatColor.GRAY).create());
      }

   }

   @Completer(
      name = "oitc"
   )
   public List<String> onTabComplete(CommandArguments arguments) {
      List<String> completions = new ArrayList();
      List<String> commands = (List)plugin.getCommandFramework().getSubCommands().stream().map((cmd) -> cmd.name().replace(arguments.getLabel() + '.', "")).collect(Collectors.toList());
      String[] args = arguments.getArguments();
      String arg = args[0];
      if (args.length == 1) {
         List<String> options = (List<String>)(arguments.hasPermission("oitc.admin") ? commands : new ArrayList(Arrays.asList("top", "stats", "join", "leave", "randomjoin", "arenas", "gui", "howto")));
         if (!arguments.hasPermission("oitc.admin") && arguments.hasPermission("oitc.admin.games")) {
            options.add("games");
         }

         if (!arguments.hasPermission("oitc.admin") && arguments.hasPermission("oitc.admin.spectate")) {
            options.add("spectate");
         }

         return (List)StringUtil.copyPartialMatches(arg, options, completions);
      } else {
         if (args.length == 2) {
            if (arg.equalsIgnoreCase("top")) {
               return (List)StringUtil.copyPartialMatches(args[1], Arrays.asList("kills", "deaths", "games_played", "highest_score", "loses", "wins"), completions);
            }

            if (arg.equalsIgnoreCase("stats") || arg.equalsIgnoreCase("spectate")) {
               return (List)StringUtil.copyPartialMatches(args[1], (Iterable)plugin.getServer().getOnlinePlayers().stream().map(OfflinePlayer::getName).collect(Collectors.toList()), completions);
            }

            if (arg.equalsIgnoreCase("arenas") || arg.equalsIgnoreCase("gui")) {
               return (List)StringUtil.copyPartialMatches(args[1], Arrays.asList("solos", "1v1", "duos"), completions);
            }

            if (arg.equalsIgnoreCase("spawns")) {
               return (List)StringUtil.copyPartialMatches(args[1], Arrays.asList("copy", "paste"), completions);
            }

            if (Arrays.asList("delete", "edit", "join", "rename").contains(arg)) {
               List<String> arenas = (List)arenaRegistry.getArenas().stream().map(Arena::getId).sorted().collect(Collectors.toList());
               return (List)StringUtil.copyPartialMatches(args[1], arenas, completions);
            }
         }

         if (args.length == 3 && arg.equalsIgnoreCase("create")) {
            return (List)StringUtil.copyPartialMatches(args[2], Arrays.asList("solos", "1v1", "duos"), completions);
         } else if (args.length != 3 || !arg.equalsIgnoreCase("spawns") || !args[1].equalsIgnoreCase("copy") && !args[1].equalsIgnoreCase("paste")) {
            if (args.length >= 4 && arg.equalsIgnoreCase("spawns") && args[1].equalsIgnoreCase("copy")) {
               return (List)StringUtil.copyPartialMatches(args[args.length - 1], Arrays.asList("all"), completions);
            } else if (args.length >= 4 && arg.equalsIgnoreCase("spawns") && args[1].equalsIgnoreCase("paste")) {
               return (List)StringUtil.copyPartialMatches(args[args.length - 1], Arrays.asList("append", "-o"), completions);
            } else {
               return completions;
            }
         } else {
            List<String> arenas = (List)arenaRegistry.getArenas().stream().map(Arena::getId).sorted().collect(Collectors.toList());
            return (List)StringUtil.copyPartialMatches(args[2], arenas, completions);
         }
      }
   }

   public String getMatchingParts(String matched, String current) {
      String[] matchedArray = matched.split("\\.");
      String[] currentArray = current.split("\\.");
      int max = Math.min(matchedArray.length, currentArray.length);
      List<String> matchingParts = new ArrayList();

      for(int i = 0; i < max; ++i) {
         if (matchedArray[i].equals(currentArray[i])) {
            matchingParts.add(matchedArray[i]);
         }
      }

      return String.join(".", matchingParts);
   }

   private boolean validArenaId(String id) {
      if (id != null && !id.isEmpty() && id.length() <= 32 && !id.equalsIgnoreCase("default")) {
         for(int i = 0; i < id.length(); ++i) {
            char c = id.charAt(i);
            if ((c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && (c < '0' || c > '9') && c != '_' && c != '-') {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private String formatCommandUsage(String usage) {
      usage = "&3" + usage;
      char[] array = usage.toCharArray();
      StringBuilder buffer = new StringBuilder(usage);

      for(int i = 0; i < array.length; ++i) {
         if (array[i] == '[' || array[i] == '<') {
            buffer.insert(i, "&b");
            return Strings.format(buffer.toString());
         }
      }

      return Strings.format(usage);
   }
}
