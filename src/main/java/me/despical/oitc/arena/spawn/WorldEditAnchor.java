package me.despical.oitc.arena.spawn;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class WorldEditAnchor {
   private static final String VECTOR = "com.sk89q.worldedit.Vector";
   private final double x;
   private final double y;
   private final double z;
   private final String worldName;
   private final Object region;
   private final Object transform;
   private final boolean clipboard;

   private WorldEditAnchor(double x, double y, double z, String worldName, Object region, Object transform, boolean clipboard) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.worldName = worldName;
      this.region = region;
      this.transform = transform;
      this.clipboard = clipboard;
   }

   public double getX() {
      return this.x;
   }

   public double getY() {
      return this.y;
   }

   public double getZ() {
      return this.z;
   }

   public boolean isClipboard() {
      return this.clipboard;
   }

   public String getWorldName() {
      return this.worldName;
   }

   public double[] worldOrigin() {
      double[] min = this.point("getMinimumPoint");
      double[] max = this.point("getMaximumPoint");
      if (min != null && max != null) {
         if (plausible(this.x, this.y, this.z, min, max)) {
            return new double[]{this.x, this.y, this.z};
         } else if (plausible(min[0] + this.x, min[1] + this.y, min[2] + this.z, min, max)) {
            return new double[]{min[0] + this.x, min[1] + this.y, min[2] + this.z};
         } else {
            return plausible(min[0] - this.x, min[1] - this.y, min[2] - this.z, min, max) ? new double[]{min[0] - this.x, min[1] - this.y, min[2] - this.z} : new double[]{this.x, this.y, this.z};
         }
      } else {
         return new double[]{this.x, this.y, this.z};
      }
   }

   public static Placement placement(Player player) {
      Plugin plugin = worldEdit();
      if (plugin != null && player != null) {
         try {
            Object session = plugin.getClass().getMethod("getSession", Player.class).invoke(plugin, player);
            if (session == null) {
               return null;
            } else {
               Method method = placementMethod(session.getClass());
               if (method == null) {
                  return null;
               } else {
                  Object actor = actor(plugin, player, method.getParameterTypes()[0]);
                  if (actor == null) {
                     return null;
                  } else {
                     Object vector = method.invoke(session, actor);
                     return vector == null ? null : new Placement(coord(vector, "X"), coord(vector, "Y"), coord(vector, "Z"), positionOne(session));
                  }
               }
            }
         } catch (ReflectiveOperationException var6) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static WorldEditAnchor capture(Player player) {
      Plugin plugin = worldEdit();
      if (plugin == null) {
         return null;
      } else {
         try {
            Object session = plugin.getClass().getMethod("getSession", Player.class).invoke(plugin, player);
            Object holder = invoke(session, "getClipboard");
            if (holder != null) {
               Object transform = invoke(holder, "getTransform");
               Object clipboard = holder;

               try {
                  Object inner = holder.getClass().getMethod("getClipboard").invoke(holder);
                  if (inner != null) {
                     clipboard = inner;
                  }
               } catch (NoSuchMethodException var10) {
               }

               Object origin = invoke(clipboard, "getOrigin");
               Object region = invoke(clipboard, "getRegion");
               String worldName = worldName(region);
               if (origin != null) {
                  return new WorldEditAnchor(coord(origin, "X"), coord(origin, "Y"), coord(origin, "Z"), worldName, region, transform, true);
               }
            }
         } catch (ReflectiveOperationException var11) {
         }

         try {
            Object selection = plugin.getClass().getMethod("getSelection", Player.class).invoke(plugin, player);
            if (selection == null) {
               return null;
            } else {
               Object world = selection.getClass().getMethod("getWorld").invoke(selection);
               String worldName = world instanceof World ? ((World)world).getName() : null;
               Location feet = player.getLocation();
               return new WorldEditAnchor((double)feet.getBlockX(), (double)feet.getBlockY(), (double)feet.getBlockZ(), worldName, selection, (Object)null, false);
            }
         } catch (ReflectiveOperationException var9) {
            return null;
         }
      }
   }

   public boolean contains(Location location) {
      if (location != null && location.getWorld() != null) {
         if (this.worldName != null && !this.worldName.equals(location.getWorld().getName())) {
            return false;
         } else if (this.region == null) {
            return true;
         } else {
            try {
               Method containsLocation = this.findContains(Location.class);
               if (containsLocation != null) {
                  return Boolean.TRUE.equals(containsLocation.invoke(this.region, location));
               } else {
                  Class<?> vectorClass = Class.forName("com.sk89q.worldedit.Vector");
                  Object vector = vectorClass.getConstructor(Double.TYPE, Double.TYPE, Double.TYPE).newInstance((double)location.getBlockX(), (double)location.getBlockY(), (double)location.getBlockZ());
                  Method containsVector = this.findContains(vectorClass);
                  return containsVector != null ? Boolean.TRUE.equals(containsVector.invoke(this.region, vector)) : this.insideBounds(location);
               }
            } catch (ReflectiveOperationException var6) {
               return this.insideBounds(location);
            }
         }
      } else {
         return false;
      }
   }

   public double[] transform(double dx, double dy, double dz) {
      if (this.transform == null) {
         return new double[]{dx, dy, dz};
      } else {
         try {
            if (Boolean.TRUE.equals(invoke(this.transform, "isIdentity"))) {
               return new double[]{dx, dy, dz};
            } else {
               Class<?> vectorClass = Class.forName("com.sk89q.worldedit.Vector");
               Object input = vectorClass.getConstructor(Double.TYPE, Double.TYPE, Double.TYPE).newInstance(dx, dy, dz);
               Object output = this.transform.getClass().getMethod("apply", vectorClass).invoke(this.transform, input);
               return output == null ? new double[]{dx, dy, dz} : new double[]{coord(output, "X"), coord(output, "Y"), coord(output, "Z")};
            }
         } catch (ReflectiveOperationException var10) {
            return new double[]{dx, dy, dz};
         }
      }
   }

   private boolean insideBounds(Location location) {
      try {
         Object min = invoke(this.region, "getMinimumPoint");
         Object max = invoke(this.region, "getMaximumPoint");
         if (min != null && max != null) {
            int x = location.getBlockX();
            int y = location.getBlockY();
            int z = location.getBlockZ();
            return x >= block(min, "X") && x <= block(max, "X") && y >= block(min, "Y") && y <= block(max, "Y") && z >= block(min, "Z") && z <= block(max, "Z");
         } else {
            return true;
         }
      } catch (ReflectiveOperationException var7) {
         return true;
      }
   }

   private Method findContains(Class<?> parameter) {
      for(Method method : this.region.getClass().getMethods()) {
         if (method.getName().equals("contains") && method.getParameterTypes().length == 1 && method.getParameterTypes()[0].isAssignableFrom(parameter)) {
            method.setAccessible(true);
            return method;
         }
      }

      return null;
   }

   private double[] point(String name) {
      try {
         Object vector = invoke(this.region, name);
         return vector == null ? null : new double[]{coord(vector, "X"), coord(vector, "Y"), coord(vector, "Z")};
      } catch (ReflectiveOperationException var3) {
         return null;
      }
   }

   private static boolean plausible(double px, double py, double pz, double[] min, double[] max) {
      double reach = (double)256.0F;
      reach = Math.max(reach, Math.abs(max[0] - min[0]) * (double)4.0F);
      reach = Math.max(reach, Math.abs(max[1] - min[1]) * (double)4.0F);
      reach = Math.max(reach, Math.abs(max[2] - min[2]) * (double)4.0F);
      return px >= min[0] - reach && px <= max[0] + reach && py >= min[1] - reach && py <= max[1] + reach && pz >= min[2] - reach && pz <= max[2] + reach;
   }

   private static Method placementMethod(Class<?> type) {
      for(Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
         for(Method method : current.getDeclaredMethods()) {
            if (method.getName().equals("getPlacementPosition") && method.getParameterTypes().length == 1) {
               method.setAccessible(true);
               return method;
            }
         }
      }

      return null;
   }

   private static Object actor(Plugin plugin, Player player, Class<?> type) throws ReflectiveOperationException {
      if (type.isInstance(player)) {
         return player;
      } else {
         for(Method method : plugin.getClass().getMethods()) {
            if (method.getParameterTypes().length == 1) {
               String name = method.getName();
               if (name.equals("wrapPlayer") || name.equals("wrapCommandSender")) {
                  Class<?> parameter = method.getParameterTypes()[0];
                  if (parameter.isAssignableFrom(Player.class) || parameter.isAssignableFrom(CommandSender.class)) {
                     Object wrapped = method.invoke(plugin, player);
                     if (type.isInstance(wrapped)) {
                        return wrapped;
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   private static boolean positionOne(Object session) throws ReflectiveOperationException {
      Object flag = invoke(session, "isPlaceAtPos1");
      if (flag instanceof Boolean) {
         return (Boolean)flag;
      } else {
         Object placement = invoke(session, "getPlacement");
         if (placement == null) {
            return false;
         } else {
            Object type = invoke(placement, "placementType");
            return type != null && type.toString().toUpperCase(Locale.ENGLISH).contains("POS1");
         }
      }
   }

   private static Plugin worldEdit() {
      Plugin plugin = Bukkit.getPluginManager().getPlugin("WorldEdit");
      if (plugin == null || !plugin.isEnabled()) {
         plugin = Bukkit.getPluginManager().getPlugin("FastAsyncWorldEdit");
      }

      return plugin != null && plugin.isEnabled() ? plugin : null;
   }

   private static Object invoke(Object target, String name) throws ReflectiveOperationException {
      if (target == null) {
         return null;
      } else {
         try {
            return target.getClass().getMethod(name).invoke(target);
         } catch (InvocationTargetException exception) {
            if (exception.getCause() instanceof RuntimeException) {
               throw exception;
            } else {
               return null;
            }
         } catch (NoSuchMethodException var4) {
            return null;
         }
      }
   }

   private static String worldName(Object region) throws ReflectiveOperationException {
      if (region == null) {
         return null;
      } else {
         Object world = invoke(region, "getWorld");
         if (world == null) {
            return null;
         } else {
            Object name = invoke(world, "getName");
            return name instanceof String ? (String)name : null;
         }
      }
   }

   private static double coord(Object vector, String axis) throws ReflectiveOperationException {
      return ((Number)vector.getClass().getMethod("get" + axis).invoke(vector)).doubleValue();
   }

   private static int block(Object vector, String axis) throws ReflectiveOperationException {
      try {
         return ((Number)vector.getClass().getMethod("getBlock" + axis).invoke(vector)).intValue();
      } catch (NoSuchMethodException var3) {
         return (int)Math.floor(coord(vector, axis));
      }
   }

   public static final class Placement {
      private final double x;
      private final double y;
      private final double z;
      private final boolean positionOne;

      private Placement(double x, double y, double z, boolean positionOne) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.positionOne = positionOne;
      }

      public double getX() {
         return this.x;
      }

      public double getY() {
         return this.y;
      }

      public double getZ() {
         return this.z;
      }

      public boolean isPositionOne() {
         return this.positionOne;
      }
   }
}
