package me.despical.oitc.handlers.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import me.despical.oitc.commons.item.ItemBuilder;
import me.despical.oitc.util.Utils;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class GameItem {
   private final ItemStack itemStack;
   private final int slot;
   private final List<Action> actions;

   public GameItem(String displayName, String material, int slot, List<String> lore, List<String> actions) {
      this.itemStack = (new ItemBuilder(Utils.getItem(material))).name(displayName).lore(lore).unbreakable(true).flag(ItemFlag.values()).build();
      this.slot = slot;
      this.actions = (List)actions.stream().map(Action::valueOf).collect(Collectors.toList());
   }

   public GameItem(String displayName, String material, int slot, List<String> lore, Map<Enchantment, Integer> enchants) {
      ItemBuilder builder = (new ItemBuilder(Utils.getItem(material))).name(displayName).lore(lore).unbreakable(true).flag(ItemFlag.values());
      Objects.requireNonNull(builder);
      enchants.forEach(builder::enchantment);
      this.itemStack = builder.build();
      this.slot = slot;
      this.actions = new ArrayList();
   }

   public ItemStack getItemStack() {
      return this.itemStack;
   }

   public int getSlot() {
      return this.slot;
   }

   public boolean checkAction(Action action) {
      return !this.actions.isEmpty() && !this.actions.contains(action);
   }

   public boolean equals(ItemStack item) {
      ItemMeta meta = item.getItemMeta();
      ItemMeta itemStackMeta = this.itemStack.getItemMeta();
      return item.getType() == this.itemStack.getType() && Objects.equals(meta.getDisplayName(), itemStackMeta.getDisplayName()) && Objects.equals(meta.getLore(), itemStackMeta.getLore());
   }
}
