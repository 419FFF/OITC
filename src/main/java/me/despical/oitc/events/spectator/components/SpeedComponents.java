package me.despical.oitc.events.spectator.components;

import me.despical.inventoryframework.GuiItem;
import me.despical.inventoryframework.pane.StaticPane;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.item.ItemBuilder;
import me.despical.oitc.events.spectator.SpectatorSettingsMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class SpeedComponents implements SpectatorSettingComponent {
   public void registerComponent(SpectatorSettingsMenu spectatorSettingsMenu, StaticPane pane) {
      Player player = spectatorSettingsMenu.getPlayer();
      String speedPrefix = plugin.getChatManager().message("In-Game.Spectator.Settings-Menu.Speed-Name");
      pane.addItem(new GuiItem((new ItemBuilder(XMaterial.LEATHER_BOOTS)).name(plugin.getChatManager().message("In-Game.Spectator.Settings-Menu.No-Speed")).build(), (e) -> {
         player.removePotionEffect(PotionEffectType.SPEED);
         player.setFlySpeed(0.1F);
      }), 2, 1);
      pane.addItem(new GuiItem((new ItemBuilder(XMaterial.CHAINMAIL_BOOTS)).name(speedPrefix + " I").build(), (e) -> {
         player.removePotionEffect(PotionEffectType.SPEED);
         player.setFlySpeed(0.2F);
         player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false));
      }), 3, 1);
      pane.addItem(new GuiItem((new ItemBuilder(XMaterial.IRON_BOOTS)).name(speedPrefix + " II").build(), (e) -> {
         player.removePotionEffect(PotionEffectType.SPEED);
         player.setFlySpeed(0.25F);
         player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 2, false));
      }), 4, 1);
      pane.addItem(new GuiItem((new ItemBuilder(XMaterial.GOLDEN_BOOTS)).name(speedPrefix + " III").build(), (e) -> {
         player.removePotionEffect(PotionEffectType.SPEED);
         player.setFlySpeed(0.3F);
         player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 3, false));
      }), 5, 1);
      pane.addItem(new GuiItem((new ItemBuilder(Material.DIAMOND_BOOTS)).name(speedPrefix + " IV").build(), (e) -> {
         player.removePotionEffect(PotionEffectType.SPEED);
         player.setFlySpeed(0.35F);
         player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 4, false));
      }), 6, 1);
   }
}
