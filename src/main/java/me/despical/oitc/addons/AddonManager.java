package me.despical.oitc.addons;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import me.despical.oitc.Main;
import me.despical.oitc.commons.configuration.ConfigUtils;
import org.bukkit.configuration.file.FileConfiguration;

public class AddonManager {
   private final Main plugin;
   private final Set<Addon<?>> addons;

   public AddonManager(Main plugin) {
      this.plugin = plugin;
      this.addons = new HashSet();
   }

   public <A extends Addon<?>> Optional<A> getAddon(String name) {
      return (Optional<A>)(Optional<?>)this.addons.stream().filter((addon) -> name.equals(addon.getName())).findFirst();
   }

   public boolean isEnabled(String name) {
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "addons");
      return this.plugin.getServer().getPluginManager().isPluginEnabled(name) && config.getBoolean(String.format("%s.Enabled", name));
   }

   public void register(Addon<?> addon) {
      this.addons.add(addon);
   }

   public void reload() {
      this.addons.forEach(Addon::reload);
   }
}
