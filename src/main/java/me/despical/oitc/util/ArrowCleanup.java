package me.despical.oitc.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import org.bukkit.entity.Player;

public final class ArrowCleanup {
   private ArrowCleanup() {
   }

   public static void clear(Player var0) {
      try {
         Object var1 = var0.getClass().getMethod("getHandle").invoke(var0);
         Method var2 = var1.getClass().getMethod("getDataWatcher");
         Object var3 = var2.invoke(var1);
         Method var4 = var3.getClass().getMethod("watch", Integer.TYPE, Object.class);
         var4.invoke(var3, 9, 0);
         Class var5 = Class.forName(var1.getClass().getPackage().getName() + ".PacketPlayOutEntityMetadata");
         Constructor var6 = var5.getConstructor(Integer.TYPE, var3.getClass(), Boolean.TYPE);
         Object var7 = var6.newInstance(var0.getEntityId(), var3, true);
         Object var8 = var1.getClass().getField("playerConnection").get(var1);
         Method var9 = var8.getClass().getMethod("sendPacket", Class.forName(var1.getClass().getPackage().getName() + ".Packet"));

         for(Player var11 : var0.getServer().getOnlinePlayers()) {
            Object var12 = var11.getClass().getMethod("getHandle").invoke(var11);
            Object var13 = var12.getClass().getField("playerConnection").get(var12);
            var9.invoke(var13, var7);
         }
      } catch (ReflectiveOperationException var14) {
      }

   }
}
