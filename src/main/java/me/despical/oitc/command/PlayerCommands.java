package me.despical.oitc.command;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.OitcParty;
import me.despical.oitc.command.annotations.Command;
import me.despical.oitc.command.annotations.Command.SenderType;
import me.despical.oitc.commons.string.StringUtils;
import me.despical.oitc.user.User;
import me.despical.oitc.user.data.MySQLStatistics;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PlayerCommands extends AbstractCommandHandler {
   @Command(
      name = "oitc.arenas",
      usage = "/oitc arenas [solos|1v1|duos]",
      desc = "Opens the arena selector for one mode.",
      senderType = SenderType.PLAYER
   )
   public void arenasCommand(CommandArguments arguments) {
      this.openSelector(arguments);
   }

   @Command(
      name = "oitc.gui",
      usage = "/oitc gui [solos|1v1|duos]",
      desc = "Opens the arena selector for one mode.",
      senderType = SenderType.PLAYER
   )
   public void guiCommand(CommandArguments arguments) {
      this.openSelector(arguments);
   }

   private void openSelector(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      String group = "solos";
      if (!arguments.isArgumentsEmpty()) {
         if (ArenaMode.fromString(arguments.getArgument(0)) == null) {
            player.sendMessage(chatManager.prefixedRawMessage("&cUnknown mode. Use &esolos&c, &e1v1 &cor &eduos&c."));
            return;
         }

         group = arguments.getArgument(0);
      }

      plugin.getArenaSelectorGUI().open(player, group);
   }

   @Command(
      name = "oitc.join",
      usage = "/oitc join <arena>",
      senderType = SenderType.PLAYER
   )
   public void joinCommand(Player player, CommandArguments arguments) {
      if (arguments.isArgumentsEmpty()) {
         player.sendMessage(chatManager.prefixedMessage("commands.type_arena_name"));
      } else {
         Arena arena = plugin.getArenaRegistry().getArena(arguments.getArgument(0));
         if (arena != null) {
            ArenaManager.joinAttempt(player, arena);
         } else {
            player.sendMessage(chatManager.prefixedMessage("commands.no_arena_like_that"));
         }
      }
   }

   @Command(
      name = "oitc.randomjoin",
      usage = "/oitc randomjoin",
      senderType = SenderType.PLAYER
   )
   public void randomJoinCommand(CommandArguments arguments) {
      if (!plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
         List<Arena> arenas = (List)((Stream<Arena>)OitcParty.filter(plugin.getArenaRegistry().getArenas().stream(), arguments)).filter((arenax) -> arenax.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING)).filter((arenax) -> arenax.getPlayers().size() < arenax.getMaximumPlayers()).sorted(Comparator.comparing((arenax) -> arenax.getPlayers().size())).collect(Collectors.toList());
         Player player = (Player)arguments.getSender();
         if (!arenas.isEmpty()) {
            int index = arenas.stream().allMatch((arenax) -> arenax.getPlayers().isEmpty()) ? ThreadLocalRandom.current().nextInt(arenas.size()) : arenas.size() - 1;
            Arena arena = (Arena)arenas.get(index);
            ArenaManager.joinAttempt(player, arena);
         } else {
            player.sendMessage(chatManager.prefixedMessage("commands.no_free_arenas"));
         }
      }
   }

   @Command(
      name = "oitc.spectate",
      permission = "oitc.admin.spectate",
      desc = "Spectate a player who is in a match",
      usage = "/oitc spectate <player>",
      senderType = SenderType.PLAYER
   )
   public void spectateCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      if (arguments.isArgumentsEmpty()) {
         player.sendMessage(chatManager.prefixedRawMessage("&cUsage: &e/oitc spectate <player>"));
      } else {
         Optional<Player> target = arguments.getPlayer(0);
         if (!target.isPresent()) {
            player.sendMessage(chatManager.prefixedRawMessage("&cCan't find that player."));
         } else {
            ArenaManager.spectate(player, (Player)target.get());
         }
      }
   }

   @Command(
      name = "oitc.howto",
      desc = "Explains how a match works",
      usage = "/oitc howto",
      senderType = SenderType.PLAYER
   )
   public void howToCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      String[] lines = new String[]{"&8&m------------------------------", "&6&lHow to Play", "&7You spawn with a &fbow &7and a &fsword&7.", "&7You have &eone arrow&7. A hit with it &cinstantly kills&7.", "&7Otherwise, use your &fsword &7to get the kill.", "&7A sword kill &agives you another arrow&7.", "&8&m------------------------------"};

      for(String line : lines) {
         player.sendMessage(chatManager.coloredRawMessage(line));
      }

   }

   @Command(
      name = "oitc.leave",
      usage = "/oitc leave",
      senderType = SenderType.PLAYER
   )
   public void leaveCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      boolean spectating = plugin.getUserManager().getUser(player).isSpectator();
      if (!plugin.getOption(ConfigPreferences.Option.DISABLE_LEAVE_COMMAND) || spectating) {
         Arena arena = plugin.getArenaRegistry().getArena(player);
         if (arena == null) {
            player.sendMessage(chatManager.prefixedMessage("commands.not_playing", player));
         } else if (plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
            plugin.getBungeeManager().connectToHub(player);
         } else {
            ArenaManager.leaveAttempt(player, arena);
         }
      }
   }

   @Command(
      name = "oitc.stats",
      usage = "/oitc stats <player>",
      senderType = SenderType.PLAYER
   )
   public void statsCommand(CommandArguments arguments) {
      Player sender = (Player)arguments.getSender();
      User user = plugin.getUserManager().getUser(sender);
      if (arguments.isArgumentsEmpty()) {
         Stream<String> var10000 = chatManager.getStringList("commands.stats_command.messages").stream().map((message) -> this.formatStats(message, true, user));
         Objects.requireNonNull(sender);
         var10000.forEach(sender::sendMessage);
      } else {
         Optional<Player> targetOptional = arguments.getPlayer(0);
         if (!targetOptional.isPresent()) {
            arguments.sendMessage(chatManager.prefixedMessage("commands.admin-commands.player-not-found"));
         } else {
            targetOptional.ifPresent((player) -> {
               User targetUser = plugin.getUserManager().getUser(player);
               boolean self = sender.equals(player);
               Stream<String> var10000 = chatManager.getStringList("commands.stats_command.messages").stream().map((message) -> this.formatStats(message, self, targetUser));
               Objects.requireNonNull(sender);
               var10000.forEach(sender::sendMessage);
            });
         }
      }
   }

   private String formatStats(String message, boolean self, User user) {
      message = message.replace("%header%", chatManager.message("commands.stats_command." + (self ? "header" : "header_other")));
      message = message.replace("%kills%", StatsStorage.StatisticType.KILLS.from(user));
      message = message.replace("%deaths%", StatsStorage.StatisticType.DEATHS.from(user));
      message = message.replace("%wins%", StatsStorage.StatisticType.WINS.from(user));
      message = message.replace("%loses%", StatsStorage.StatisticType.LOSES.from(user));
      message = message.replace("%games_played%", StatsStorage.StatisticType.GAMES_PLAYED.from(user));
      message = message.replace("%highest_score%", StatsStorage.StatisticType.HIGHEST_SCORE.from(user));
      return chatManager.coloredRawMessage(message);
   }

   @Command(
      name = "oitc.top",
      usage = "/oitc top <statistic type>",
      senderType = SenderType.PLAYER
   )
   public void leaderboardCommand(CommandArguments arguments) {
      String path = "commands.statistics.";
      if (arguments.isArgumentsEmpty()) {
         arguments.sendMessage(chatManager.prefixedMessage(path + "type_name"));
      } else {
         try {
            StatsStorage.StatisticType statisticType = StatsStorage.StatisticType.valueOf(arguments.getArgument(0).toUpperCase(Locale.ENGLISH));
            if (!statisticType.isPersistent()) {
               arguments.sendMessage(chatManager.prefixedMessage(path + "invalid_name"));
               return;
            }

            this.printLeaderboard(arguments.getSender(), statisticType);
         } catch (IllegalArgumentException var4) {
            arguments.sendMessage(chatManager.prefixedMessage(path + "invalid_name"));
         }

      }
   }

   private void printLeaderboard(CommandSender sender, StatsStorage.StatisticType statisticType) {
      Map<UUID, Integer> stats = StatsStorage.getStats(statisticType);
      sender.sendMessage(chatManager.message("commands.statistics.header"));
      String statistic = StringUtils.capitalize(statisticType.name().toLowerCase(Locale.ENGLISH).replace("_", " "));
      String emptyEntry = chatManager.message("commands.leaderboard_command.empty_entry");
      String unknownEntry = chatManager.message("commands.leaderboard_command.unknown_entry");

      for(int i = 0; i < 10; ++i) {
         try {
            UUID current = (UUID)stats.keySet().toArray()[stats.keySet().toArray().length - 1];
            sender.sendMessage(this.formatMessage(statistic, plugin.getServer().getOfflinePlayer(current).getName(), i + 1, (Integer)stats.get(current)));
            stats.remove(current);
         } catch (IndexOutOfBoundsException var17) {
            sender.sendMessage(this.formatMessage(statistic, emptyEntry, i + 1, 0));
         } catch (NullPointerException var18) {
            UUID current = (UUID)stats.keySet().toArray()[stats.keySet().toArray().length - 1];
            if (plugin.getUserManager().getDatabase() instanceof MySQLStatistics) {
               MySQLStatistics mySQLManager = (MySQLStatistics)plugin.getUserManager().getDatabase();

               try {
                  Connection connection = mySQLManager.getDatabase().getConnection();

                  label54: {
                     try {
                        Statement statement = connection.createStatement();
                        ResultSet set = statement.executeQuery("SELECT name FROM " + ((MySQLStatistics)plugin.getUserManager().getDatabase()).getTableName() + " WHERE UUID='" + current.toString() + "'");
                        if (!set.next()) {
                           break label54;
                        }

                        sender.sendMessage(this.formatMessage(statistic, set.getString(1), i + 1, (Integer)stats.get(current)));
                     } catch (Throwable var15) {
                        if (connection != null) {
                           try {
                              connection.close();
                           } catch (Throwable var14) {
                              var15.addSuppressed(var14);
                           }
                        }

                        throw var15;
                     }

                     if (connection != null) {
                        connection.close();
                     }
                     continue;
                  }

                  if (connection != null) {
                     connection.close();
                  }
               } catch (SQLException var16) {
               }
            }

            sender.sendMessage(this.formatMessage(statistic, unknownEntry, i + 1, (Integer)stats.get(current)));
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
