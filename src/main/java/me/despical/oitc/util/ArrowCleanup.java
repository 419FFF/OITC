package me.despical.oitc.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import org.bukkit.entity.Player;

public final class ArrowCleanup {
   private ArrowCleanup() { }

   public static void clear(Player player) {
      try {
         Object handle = player.getClass().getMethod("getHandle").invoke(player);
         String nmsPackage = handle.getClass().getPackage().getName();
         Object watcher = handle.getClass().getMethod("getDataWatcher").invoke(handle);
         watcher.getClass().getMethod("watch", int.class, Object.class).invoke(watcher, 9, Byte.valueOf((byte)0));
         Class<?> packetType = Class.forName(nmsPackage + ".Packet");
         Class<?> packetClass = Class.forName(nmsPackage + ".PacketPlayOutEntityMetadata");
         Constructor<?> packetConstructor = packetClass.getConstructor(int.class, watcher.getClass(), boolean.class);
         Object packet = packetConstructor.newInstance(player.getEntityId(), watcher, true);
         for (Player viewer : player.getServer().getOnlinePlayers()) {
            Object viewerHandle = viewer.getClass().getMethod("getHandle").invoke(viewer);
            Object connection = viewerHandle.getClass().getField("playerConnection").get(viewerHandle);
            Method sendPacket = connection.getClass().getMethod("sendPacket", packetType);
            sendPacket.invoke(connection, packet);
         }
      } catch (ReflectiveOperationException ignored) {
         // Some server forks rename NMS internals; cleanup is best effort on those builds.
      }
   }
}