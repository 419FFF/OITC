package me.despical.oitc.util;

import me.despical.oitc.commons.compat.XMaterial;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Utils {
   private Utils() {
   }

   public static void addPotionEffect(Player player, PotionEffectType type, int duration, int amplifier) {
      player.addPotionEffect(new PotionEffect(type, duration, amplifier, false));
   }

   public static void addItem(Player player, ItemStack itemStack, int slot) {
      if (player != null) {
         Inventory inv = player.getInventory();
         ItemStack item = inv.getItem(slot);
         if (item != null) {
            item.setAmount(item.getAmount() + itemStack.getAmount());
         } else {
            inv.setItem(slot, itemStack);
         }

      }
   }

   public static ItemStack getItem(String material) {
      return ((XMaterial)XMaterial.matchXMaterial(material).orElseThrow(IllegalArgumentException::new)).parseItem();
   }
}
