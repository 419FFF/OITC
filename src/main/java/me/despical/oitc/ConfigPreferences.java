package me.despical.oitc;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import me.despical.oitc.commons.serializer.InventorySerializer;
import me.despical.oitc.commons.string.StringUtils;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class ConfigPreferences {
   private final Main plugin;
   private final Map<Option, Boolean> options;

   public ConfigPreferences(Main plugin) {
      this.plugin = plugin;
      this.options = new HashMap();
      this.loadOptions();
   }

   private void loadOptions() {
      for(Option option : ConfigPreferences.Option.values()) {
         this.options.put(option, this.plugin.getConfig().getBoolean(option.path, option.def));
      }

   }

   public void reload() {
      this.options.clear();
      this.loadOptions();
   }

   public boolean getOption(Option option) {
      return (Boolean)this.options.get(option);
   }

   public static enum Option {
      BLOCK_COMMANDS,
      BUNGEE_ENABLED(false),
      CHAT_FORMAT_ENABLED,
      DATABASE_ENABLED(false),
      DISABLE_FALL_DAMAGE(false),
      DISABLE_LEAVE_COMMAND(false),
      DISABLE_SEPARATE_CHAT(false),
      DISABLE_SPECTATING_ON_BUNGEE(false),
      ENABLE_ARROW_PICKUPS(false),
      ENABLE_SHORT_COMMANDS,
      GAME_BAR_ENABLED,
      HEAL_ON_KILL(false),
      HEAL_PLAYER((config) -> {
         List<String> list = config.getStringList("Inventory-Manager.Do-Not-Restore");
         list.forEach((xva$0) -> InventorySerializer.addNonSerializableElements(xva$0));
         return !list.contains("health");
      }),
      HIDE_PLAYERS,
      INSTANT_LEAVE(false),
      INVENTORY_MANAGER_ENABLED("Inventory-Manager.Enabled"),
      LEVEL_COUNTDOWN_ENABLED(false),
      NAME_TAGS_HIDDEN,
      REGEN_ENABLED(false),
      SCOREBOARD_ENABLED,
      UPDATE_NOTIFIER_ENABLED;

      final String path;
      final boolean def;

      private Option() {
         this(true);
      }

      private Option(boolean def) {
         this.def = def;
         this.path = StringUtils.capitalize(this.name().replace('_', '-').toLowerCase(Locale.ENGLISH), '-', '.');
      }

      private Option(String path) {
         this.def = true;
         this.path = path;
      }

      private Option(Function<FileConfiguration, Boolean> supplier) {
         this.path = "";
         this.def = (Boolean)supplier.apply(((Main)JavaPlugin.getPlugin(Main.class)).getConfig());
      }
   }
}
