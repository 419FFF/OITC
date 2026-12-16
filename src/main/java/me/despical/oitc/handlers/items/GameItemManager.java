package me.despical.oitc.handlers.items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.number.NumberUtils;
import me.despical.oitc.util.Utils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;

public class GameItemManager {
   private final Main plugin;
   private final GameItem arrowItem;
   private final Map<String, List<GameItem>> kits;
   private final Map<String, GameItem> gameItems;

   public GameItemManager(Main plugin) {
      this.plugin = plugin;
      this.arrowItem = new GameItem("&7Arrow", "ARROW", 7, new ArrayList(), new ArrayList());
      this.kits = new HashMap();
      this.gameItems = new HashMap();
      this.registerItems();
   }

   public GameItem getGameItem(String id) {
      return (GameItem)this.gameItems.get(id);
   }

   public void giveKit(Player player, Arena arena) {
      if (player != null) {
         player.getInventory().clear();
         String kitId = this.kits.containsKey(arena.getId()) ? arena.getId() : "default";
         ((List<GameItem>)this.kits.get(kitId)).forEach((item) -> Utils.addItem(player, item.getItemStack(), item.getSlot()));
         player.updateInventory();
      }
   }

   public void giveArrow(Player player, Arena arena) {
      String kitId = this.kits.containsKey(arena.getId()) ? arena.getId() : "default";
      Material arrowMaterial = XMaterial.ARROW.parseMaterial();
      GameItem arrow = (GameItem)((List<GameItem>)this.kits.get(kitId)).stream().filter((item) -> item.getItemStack().getType() == arrowMaterial).findFirst().orElse(this.arrowItem);
      Utils.addItem(player, arrow.getItemStack(), arrow.getSlot());
   }

   public void reloadItems() {
      this.gameItems.clear();
      this.registerItems();
   }

   public void renameKit(String from, String to) {
      if (from != null && to != null && !from.equals(to)) {
         List<GameItem> moved = (List)this.kits.remove(from);
         if (moved != null) {
            this.kits.put(to, moved);
         }

         FileConfiguration config = ConfigUtils.getConfig(this.plugin, "items");
         ConfigurationSection kitsSection = config.getConfigurationSection("kits");
         if (kitsSection != null && kitsSection.isConfigurationSection(from)) {
            if (kitsSection.isConfigurationSection(to)) {
               kitsSection.set(to, (Object)null);
            }

            copySection(kitsSection.getConfigurationSection(from), kitsSection.createSection(to));
            kitsSection.set(from, (Object)null);
            ConfigUtils.saveConfig(this.plugin, config, "items");
         }
      }
   }

   private static void copySection(ConfigurationSection from, ConfigurationSection to) {
      for(String key : from.getKeys(false)) {
         if (from.isConfigurationSection(key)) {
            copySection(from.getConfigurationSection(key), to.createSection(key));
         } else {
            to.set(key, from.get(key));
         }
      }

   }

   private void registerItems() {
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "items");
      ConfigurationSection section = config.getConfigurationSection("items");
      if (section == null) {
         this.plugin.getLogger().warning("Couldn't find 'items' section in items.yml, delete file to regenerate it!");
      } else {
         for(String id : section.getKeys(false)) {
            String path = String.format("items.%s.", id);
            GameItem gameItem = new GameItem(config.getString(path + "name"), config.getString(path + "material"), config.getInt(path + "slot"), config.getStringList(path + "lore"), config.getStringList(path + "actions"));
            this.gameItems.put(id, gameItem);
         }
      }

      section = config.getConfigurationSection("kits");
      if (section == null) {
         this.plugin.getLogger().warning("Couldn't find 'kits' section in items.yml, delete file to regenerate it!");
      } else {
         for(String arenaId : section.getKeys(false)) {
            ConfigurationSection itemSection = config.getConfigurationSection(String.format("kits.%s.", arenaId));
            if (itemSection != null) {
               List<GameItem> kitItems = new ArrayList();

               for(String slotPath : itemSection.getKeys(false)) {
                  String path = String.format("kits.%s.%s.", arenaId, slotPath);
                  int slot = NumberUtils.getInt(slotPath, -1);
                  if (slot == -1) {
                     this.plugin.getLogger().warning("Keys under 'arena id' must be an integer that represents slots!");
                     return;
                  }

                  Map<Enchantment, Integer> enchants = (Map)config.getStringList(path + "enchantments").stream().collect(Collectors.toMap((value) -> Enchantment.getByName(value.split(":")[0]), (value) -> NumberUtils.getInt(value.split(":")[1], 1)));
                  GameItem gameItem = new GameItem(config.getString(path + "name"), config.getString(path + "material"), slot, config.getStringList(path + "lore"), enchants);
                  kitItems.add(gameItem);
               }

               this.kits.put(arenaId, kitItems);
            }
         }

      }
   }
}
