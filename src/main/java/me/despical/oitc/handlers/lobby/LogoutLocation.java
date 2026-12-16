package me.despical.oitc.handlers.lobby;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class LogoutLocation {
   private LogoutLocation() {
   }

   public static void apply(Player player, Location location) {
      if (player != null && location != null && location.getWorld() != null) {
         try {
            Object handle = player.getClass().getMethod("getHandle").invoke(player);
            Object world = location.getWorld().getClass().getMethod("getHandle").invoke(location.getWorld());
            Object provider = field(world.getClass(), "worldProvider").get(world);
            int dimension = ((Number)provider.getClass().getMethod("getDimension").invoke(provider)).intValue();
            field(handle.getClass(), "world").set(handle, world);
            field(handle.getClass(), "dimension").setInt(handle, dimension);
            field(handle.getClass(), "fallDistance").setFloat(handle, 0.0F);
            Method setLocation = handle.getClass().getMethod("setLocation", Double.TYPE, Double.TYPE, Double.TYPE, Float.TYPE, Float.TYPE);
            setLocation.invoke(handle, location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
         } catch (ReflectiveOperationException exception) {
            Bukkit.getLogger().warning("Could not save " + player.getName() + "'s logout location: " + exception.getMessage());
         }

      }
   }

   private static Field field(Class<?> type, String name) throws NoSuchFieldException {
      for(Class<?> current = type; current != null; current = current.getSuperclass()) {
         try {
            Field found = current.getDeclaredField(name);
            found.setAccessible(true);
            return found;
         } catch (NoSuchFieldException notOnThisClass) {
            // Keep looking in the superclass.
         }
      }

      throw new NoSuchFieldException(name);
   }
}
