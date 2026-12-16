package me.despical.oitc.handlers.language;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import me.despical.oitc.Main;
import me.despical.oitc.commons.file.FileUtils;
import me.despical.oitc.commons.util.Collections;

public class LanguageManager {
   private final Main plugin;
   private Locale pluginLocale;

   public LanguageManager(Main plugin) {
      this.plugin = plugin;
      this.registerLocales();
      this.setupLocale();
      this.init();
   }

   private void init() {
      if (!Collections.contains(this.plugin.getChatManager().message("language"), this.pluginLocale.aliases)) {
         try {
            FileUtils.copyURLToFile(new URL("https://raw.githubusercontent.com/Despical/LocaleStorage/main/Minecraft/OITC/" + this.pluginLocale.prefix + ".yml"), new File(this.plugin.getDataFolder(), "messages.yml"));
         } catch (IOException var2) {
            this.plugin.getLogger().warning("Error while connecting to internet!");
         }

      }
   }

   private void registerLocales() {
      Collections.listOf(new Locale("English", "en_GB", "Despical", new String[]{"default", "english", "en"}), new Locale("Turkish", "tr_TR", "Despical", new String[]{"turkish", "türkçe", "turkce", "tr", "tr_TR"}), new Locale("German", "de_DE", "Dreandor", new String[]{"deutsch", "german", "de", "de_DE"}), new Locale("Russian", "ru_RU", "WowExotic", new String[]{"russian", "ru", "ru_RU"}), new Locale("Serbian", "sr_SR", "Mortssi", new String[]{"serbian", "sr", "sr_SR"}), new Locale("Chinese (Taiwan)", "zh_TW", "HappyAreaBean", new String[]{"zh_TW", "taiwan", "zh_TW"}), new Locale("Chinese (Hong Kong)", "zh_HK", "HappyAreaBean", new String[]{"zh_HK", "honk_kong", "zh_HK"}), new Locale("Chinese (China)", "zh_CN", "HappyAreaBean", new String[]{"zh_CN", "chinese", "zh_CN"})).forEach(LocaleRegistry::registerLocale);
   }

   private void setupLocale() {
      String localeName = this.plugin.getConfig().getString("locale", "default").toLowerCase();

      for(Locale locale : LocaleRegistry.getRegisteredLocales()) {
         if (locale.prefix.equalsIgnoreCase(localeName)) {
            this.pluginLocale = locale;
            break;
         }

         for(String alias : locale.aliases) {
            if (alias.equals(localeName)) {
               this.pluginLocale = locale;
               break;
            }
         }
      }

      if (this.pluginLocale == null) {
         this.pluginLocale = LocaleRegistry.getByName("English");
         this.plugin.getLogger().warning("Selected locale is invalid! Using default locale.");
      } else {
         this.plugin.getLogger().info("Loaded locale " + this.pluginLocale.name + " (ID: " + this.pluginLocale.prefix + " by " + this.pluginLocale.author + ")");
      }
   }

   public static class Locale {
      public final String name;
      public final String prefix;
      public final String author;
      public final String[] aliases;

      Locale(String name, String prefix, String author, String... aliases) {
         this.prefix = prefix;
         this.name = name;
         this.author = author;
         this.aliases = aliases;
      }
   }
}
