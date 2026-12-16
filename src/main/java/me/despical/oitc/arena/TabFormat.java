package me.despical.oitc.arena;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.StandardOpenOption;
import me.despical.oitc.Main;
import me.despical.oitc.arena.duos.ArenaTeam;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public final class TabFormat {
   private static final String BLOCK = "\n# Tab list, same idea as BedWars format-tab.\n# The player name is always in the middle. Prefix and suffix are each at most 16 characters.\n# Placeholders: {teamColor} {teamName} {player}\n# Solos and 1v1 default to the name only. Duos defaults to the team color plus the name.\nTab-List:\n  Enabled: true\n  solos:\n    Prefix: \"\"\n    Suffix: \"\"\n  \"1v1\":\n    Prefix: \"\"\n    Suffix: \"\"\n  duos:\n    Prefix: \"{teamColor}\"\n    Suffix: \"\"\n";

   private TabFormat() {
   }

   public static void install(Main plugin) {
      File file = new File(plugin.getDataFolder(), "config.yml");
      if (file.isFile()) {
         try {
            String yaml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            if (yaml.contains("Tab-List:")) {
               return;
            }

            Files.write(file.toPath(), "\n# Tab list, same idea as BedWars format-tab.\n# The player name is always in the middle. Prefix and suffix are each at most 16 characters.\n# Placeholders: {teamColor} {teamName} {player}\n# Solos and 1v1 default to the name only. Duos defaults to the team color plus the name.\nTab-List:\n  Enabled: true\n  solos:\n    Prefix: \"\"\n    Suffix: \"\"\n  \"1v1\":\n    Prefix: \"\"\n    Suffix: \"\"\n  duos:\n    Prefix: \"{teamColor}\"\n    Suffix: \"\"\n".getBytes(StandardCharsets.UTF_8), new OpenOption[]{StandardOpenOption.APPEND});
            plugin.reloadConfig();
         } catch (Exception exception) {
            plugin.getLogger().warning("Could not add Tab-List to config.yml: " + exception.getMessage());
         }

      }
   }

   public static boolean enabled(Main plugin) {
      return plugin.getConfig().getBoolean("Tab-List.Enabled", true);
   }

   public static String prefix(Main plugin, ArenaMode mode, Player player, ArenaTeam team) {
      String fallback = mode == ArenaMode.DUOS ? "{teamColor}" : "";
      return piece(plugin, mode, player, team, "Prefix", fallback);
   }

   public static String suffix(Main plugin, ArenaMode mode, Player player, ArenaTeam team) {
      return piece(plugin, mode, player, team, "Suffix", "");
   }

   private static String piece(Main plugin, ArenaMode mode, Player player, ArenaTeam team, String part, String fallback) {
      String path = "Tab-List." + mode.getId() + "." + part;
      String raw = plugin.getConfig().getString(path, fallback);
      return limit(color(fill(raw == null ? fallback : raw, player, team)));
   }

   private static String fill(String raw, Player player, ArenaTeam team) {
      String color = team == null ? "" : team.color().chat().toString();
      String teamName = team == null ? "" : team.color().getName();
      String name = player.getName();
      return raw.replace("{teamColor}", color).replace("{teamName}", teamName).replace("{player}", name).replace("%team_color%", color).replace("%team_name%", teamName).replace("%player%", name);
   }

   private static String color(String text) {
      return ChatColor.translateAlternateColorCodes('&', text);
   }

   static String limit(String text) {
      if (text != null && text.length() > 16) {
         String cut = text.substring(0, 16);
         if (cut.charAt(15) == 167) {
            cut = cut.substring(0, 15);
         }

         return cut;
      } else {
         return text == null ? "" : text;
      }
   }
}
