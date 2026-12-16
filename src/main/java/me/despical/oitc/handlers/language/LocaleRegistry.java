package me.despical.oitc.handlers.language;

import java.util.HashSet;
import java.util.Set;

public class LocaleRegistry {
   private static final Set<LanguageManager.Locale> registeredLocales = new HashSet();

   public static void registerLocale(LanguageManager.Locale locale) {
      registeredLocales.removeIf((l) -> l.prefix.equals(locale.prefix));
      registeredLocales.add(locale);
   }

   public static Set<LanguageManager.Locale> getRegisteredLocales() {
      return registeredLocales;
   }

   public static LanguageManager.Locale getByName(String name) {
      for(LanguageManager.Locale locale : registeredLocales) {
         if (locale.name.equals(name)) {
            return locale;
         }
      }

      return null;
   }
}
