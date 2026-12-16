package me.despical.oitc.handlers;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import me.clip.placeholderapi.PlaceholderAPI;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.string.StringFormatUtils;
import me.despical.oitc.commons.string.StringUtils;
import me.despical.oitc.commons.util.Strings;
import me.despical.oitc.user.User;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class ChatManager {
   private FileConfiguration config;
   private final Main plugin;
   private final String prefix;
   private final boolean papiEnabled;

   public ChatManager(Main plugin) {
      this.plugin = plugin;
      this.config = ConfigUtils.getConfig(plugin, "messages");
      this.prefix = this.message("in_game.plugin_prefix");
      this.papiEnabled = plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI");
   }

   public boolean isPapiEnabled() {
      return this.papiEnabled;
   }

   public String coloredRawMessage(String message) {
      return Strings.format(message);
   }

   public String prefixedRawMessage(String message) {
      return this.prefix + this.coloredRawMessage(message);
   }

   public String message(String path) {
      path = StringUtils.capitalize(path.replace('_', '-'), '-', '.');
      return this.coloredRawMessage(this.config.getString(path));
   }

   public String prefixedMessage(String path) {
      return this.prefix + this.message(path);
   }

   public String message(String message, Player player) {
      String returnString = this.message(message);
      if (this.papiEnabled) {
         returnString = PlaceholderAPI.setPlaceholders(player, returnString);
      }

      return this.coloredRawMessage(returnString);
   }

   public String prefixedMessage(String message, Player player) {
      return this.prefix + this.message(message, player);
   }

   public String prefixedMessage(String message, int value) {
      return this.prefix + this.message(message, value);
   }

   public String message(String path, int integer) {
      return this.formatMessage((Arena)null, this.message(path), integer);
   }

   public String formatMessage(Arena arena, String message, Player player) {
      String returnString = message.replace("%player%", player.getName());
      returnString = this.formatPlaceholders(returnString, arena);
      if (this.plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
         returnString = PlaceholderAPI.setPlaceholders(player, returnString);
      }

      return this.coloredRawMessage(returnString);
   }

   public String formatMessage(Arena arena, String path) {
      String returnString = this.message(path);
      returnString = this.formatPlaceholders(returnString, arena);
      return this.coloredRawMessage(returnString);
   }

   public String prefixedFormattedMessage(Arena arena, String message, Player player) {
      return this.prefix + this.formatMessage(arena, message, player);
   }

   public String prefixedFormattedMessage(Arena arena, String path, int value) {
      return this.prefix + this.formatMessage(arena, this.message(path), value);
   }

   public String formatPlaceholders(String message, Arena arena) {
      String returnString = message.replace("%arena%", arena.getMapName());
      returnString = returnString.replace("%time%", Integer.toString(arena.getTimer()));
      returnString = returnString.replace("%formatted_time%", StringFormatUtils.formatIntoMMSS(arena.getTimer()));
      returnString = returnString.replace("%players%", Integer.toString(arena.getPlayers().size()));
      returnString = returnString.replace("%maxplayers%", Integer.toString(arena.getMaximumPlayers()));
      returnString = returnString.replace("%minplayers%", Integer.toString(arena.getMinimumPlayers()));
      return returnString;
   }

   public String formatMessage(Arena arena, String message, int integer) {
      String returnString = message.replace("%number%", Integer.toString(integer));
      return arena != null ? this.formatPlaceholders(returnString, arena) : returnString;
   }

   public String getStreakMessage(int score) {
      List<String> quotes = this.getStringList("In-Game.Messages.Kill-Streak");
      Pattern pattern = Pattern.compile("^\\d+");
      List<String> pointQuote = (List)quotes.stream().filter((str) -> {
         Matcher matcher = pattern.matcher(str);
         if (matcher.find()) {
            String numberStr = matcher.group();
            int number = Integer.parseInt(numberStr);
            return number == score;
         } else {
            return false;
         }
      }).map((str) -> str.substring(str.indexOf(58) + 1)).collect(Collectors.toList());
      if (!pointQuote.isEmpty()) {
         return ((String)pointQuote.get(ThreadLocalRandom.current().nextInt(pointQuote.size()))).replace("%kill_streak%", Integer.toString(score));
      } else {
         List<String> filtered = (List)quotes.stream().filter((str) -> !Character.isDigit(str.charAt(0))).collect(Collectors.toList());
         return ((String)filtered.get(ThreadLocalRandom.current().nextInt(filtered.size()))).replace("%kill_streak%", Integer.toString(score));
      }
   }

   public List<String> getStringList(String path) {
      path = StringUtils.capitalize(path.replace('_', '-'), '-', '.');
      return this.config.getStringList(path);
   }

   public void broadcastAction(Arena arena, User user, ActionType action) {
      if (!user.isSpectator()) {
         arena.broadcastMessage(this.formatMessage(arena, this.message("in_game.messages." + StringUtils.capitalize(action.name().toLowerCase(Locale.ENGLISH))), user.getPlayer()));
      }

   }

   public void reload() {
      this.config = ConfigUtils.getConfig(this.plugin, "messages");
   }

   public static enum ActionType {
      JOIN,
      LEAVE;
   }
}
