package me.despical.oitc.menu.setup.components;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import me.despical.inventoryframework.GuiItem;
import me.despical.inventoryframework.pane.PaginatedPane;
import me.despical.inventoryframework.pane.StaticPane;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.commons.compat.XMaterial;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.item.ItemBuilder;
import me.despical.oitc.commons.serializer.LocationSerializer;
import me.despical.oitc.commons.util.Strings;
import me.despical.oitc.commons.util.conversation.ConversationBuilder;
import me.despical.oitc.handlers.sign.ArenaSign;
import me.despical.oitc.handlers.sign.SignManager;
import me.despical.oitc.menu.setup.AbstractComponent;
import me.despical.oitc.menu.setup.ArenaEditorMenu;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.conversations.ConversationContext;
import org.bukkit.conversations.Prompt;
import org.bukkit.conversations.StringPrompt;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class MainMenuComponents extends AbstractComponent {
   public MainMenuComponents(ArenaEditorMenu menu) {
      super(menu);
   }

   public void registerComponents(PaginatedPane paginatedPane) {
      StaticPane pane = new StaticPane(9, 5);
      FileConfiguration config = ConfigUtils.getConfig(this.plugin, "arenas");
      ItemBuilder readyItem = (new ItemBuilder(XMaterial.LIME_STAINED_GLASS_PANE)).name("&aArena is registered properly!");
      ItemBuilder notReadyItem = (new ItemBuilder(XMaterial.BLACK_STAINED_GLASS_PANE)).name("&cArena configuration is not validated yet!");
      ItemBuilder modeItem = (new ItemBuilder(XMaterial.WHITE_TERRACOTTA)).name("        &e&lSet Game Mode").lore("&7Click to pick Solos, 1v1 or Duos.").lore("", "&7Mode: &f" + this.arena.getMode().getDisplayName(), "&7Player cap: &f" + this.arena.getMode().getMaximumPlayers()).enchantment(Enchantment.ARROW_INFINITE).flag(ItemFlag.HIDE_ENCHANTS);
      ItemBuilder spawnPointsItem = (new ItemBuilder(XMaterial.BLACK_TERRACOTTA)).name("&e&l       Add Player Spawn Point").lore("&7      Click to add player spawn point.").lore("", this.isOptionDoneList("playersSpawnPoints", this.arena.getMaximumPlayers(), config));
      ItemBuilder playerAmountsItem = (new ItemBuilder(XMaterial.GLOWSTONE_DUST)).name("   &e&lSet Min/Max Players").lore(" &7Click to set player amounts.").lore("", "&a✔ &7Minimum  Players Amount: &8" + this.arena.getMinimumPlayers()).lore("&a✔ &7Maximum Players Amount: &8" + this.arena.getMaximumPlayers()).enchantment(Enchantment.ARROW_INFINITE).flag(ItemFlag.HIDE_ENCHANTS);
      ItemBuilder mapNameItem = (new ItemBuilder(XMaterial.NAME_TAG)).name("    &e&lSet Map Name").lore("&7Click to set map name.").lore("", "&7Currently: " + this.arena.getMapName()).enchantment(Enchantment.ARROW_INFINITE).flag(ItemFlag.HIDE_ENCHANTS);
      if (this.isOptionDoneListBoolean("playerSpawnPoints", this.arena.getMaximumPlayers(), config)) {
         spawnPointsItem.enchantment(Enchantment.ARROW_INFINITE).flag(ItemFlag.HIDE_ENCHANTS);
      }

      pane.fillWith(this.arena.isReady() ? readyItem.build() : notReadyItem.build());
      pane.fillProgressBorder(GuiItem.of(readyItem.build()), GuiItem.of(notReadyItem.build()), this.arena.isReady() ? 100 : 0);
      pane.addItem(GuiItem.of(modeItem.build(), (event) -> this.gui.setPage("        Set the game mode", 3, 1)), 1, 1);
      pane.addItem(GuiItem.of(playerAmountsItem.build(), (event) -> this.gui.setPage(" Set MIN and MAX player amount", 3, 2)), 5, 1);
      pane.addItem(GuiItem.of(mapNameItem.build(), (event) -> {
         this.user.closeOpenedInventory();
         (new ConversationBuilder(this.plugin)).withPrompt(new StringPrompt() {
            public @NotNull String getPromptText(@NotNull ConversationContext context) {
               return Strings.format("&ePlease type the map name of arena in the chat. You can use color codes.");
            }

            public Prompt acceptInput(@NotNull ConversationContext context, String input) {
               String name = Strings.format(input);
               MainMenuComponents.this.arena.setMapName(name);
               config.set(MainMenuComponents.this.path() + "mapName", name);
               ConfigUtils.saveConfig(MainMenuComponents.this.plugin, config, "arenas");
               MainMenuComponents.this.plugin.getServer().getScheduler().runTask(MainMenuComponents.this.plugin, () -> MainMenuComponents.this.user.sendRawMessage("&e✔ Completed | &aMap name of arena &e{0} &aset to &e{1}&a.", MainMenuComponents.this.arena.getId(), name));
               return Prompt.END_OF_CONVERSATION;
            }
         }).buildFor(this.user.getPlayer());
      }), 3, 1);
      ItemBuilder gameSignItem = (new ItemBuilder(XMaterial.OAK_SIGN)).name("&e&l      Add Game Sign");
      if (!this.plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
         gameSignItem.lore("&7Target a sign and click this.");
      } else {
         gameSignItem.lore("&cThis option disabled in Bungee-cord mode.", "").lore("&8Bungee mode is meant to be one arena per server.").lore("&8If you wish to have multi arena, disable bungee in config!");
      }

      pane.addItem(GuiItem.of(gameSignItem.build(), (e) -> {
         if (!this.plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
            this.user.closeOpenedInventory();
            Block block = this.user.getPlayer().getTargetBlock((HashSet<Byte>)null, 10);
            if (!(block.getState() instanceof Sign)) {
               this.user.sendMessage("Signs.Look-Sign");
            } else {
               SignManager signManager = this.plugin.getSignManager();
               if (signManager.isGameSign(block)) {
                  this.user.sendMessage("Signs.Already-A-Sign");
               } else {
                  String path = String.format("instances.%s.signs", this.arena.getId());
                  List<String> locations = config.getStringList(path);
                  locations.add(LocationSerializer.toString(block.getLocation()));
                  config.set(path, locations);
                  ConfigUtils.saveConfig(this.plugin, config, "arenas");
                  signManager.addArenaSign(block, this.arena);
                  signManager.updateSign(this.arena);
                  this.user.sendMessage("Signs.Sign-Created");
               }
            }
         }
      }), 4, 2);
      ItemBuilder playerSpawnPointItem = (new ItemBuilder(XMaterial.ARMOR_STAND)).name("&e&l       Add Player Spawn Point").lore("&7      Click to add player spawn point.");
      if (this.duosArena(config)) {
         int spawns = config.getStringList("instances." + this.arena.getId() + ".playersSpawnPoints").size();
         playerSpawnPointItem.lore("", "&a✔ &7Spawns: &8" + spawns).enchantment(Enchantment.ARROW_INFINITE).flag(ItemFlag.HIDE_ENCHANTS);
      } else {
         playerSpawnPointItem.lore("", this.isOptionDoneList("playersSpawnPoints", this.arena.getMaximumPlayers(), config));
      }

      if (this.arena.getPlayerSpawnPoints() != null && !this.arena.getPlayerSpawnPoints().isEmpty()) {
         playerSpawnPointItem.lore("", "&8• &7Shift + Right Click to remove all spawns.");
      }

      pane.addItem(GuiItem.of(playerSpawnPointItem.build(), (event) -> {
         this.user.closeOpenedInventory();
         List<Location> emptyList = new ArrayList();
         if (event.getClick() == ClickType.SHIFT_RIGHT) {
            this.user.sendRawMessage("&e✔ Completed | &aAll the player spawn points removed, you can add them again now!");
            this.arena.setPlayerSpawnPoints(emptyList);
            this.arena.setReady(false);
            config.set(this.path() + "playersSpawnPoints", emptyList);
            ConfigUtils.saveConfig(this.plugin, config, "arenas");
         } else {
            List<String> startingSpawns = config.getStringList(this.path() + "playersSpawnPoints");
            startingSpawns.add(LocationSerializer.toString(this.user.getLocation()));
            config.set(this.path() + "playersSpawnPoints", startingSpawns);
            int startingSpawnsSize = startingSpawns.size();
            int maxPlayers = this.arena.getMaximumPlayers();
            if (this.duosArena(config)) {
               this.user.sendRawMessage("&e✔ &aPlayer spawn added! &8(&7{0}&8)", startingSpawnsSize);
            } else {
               String progress = startingSpawnsSize >= maxPlayers ? "&e✔ Completed" : "&c✘ Not completed";
               this.user.sendRawMessage("{0} | &aPlayer spawn added! &8(&7{1}/{2}&8)", progress, startingSpawnsSize, maxPlayers);
               if (startingSpawnsSize == maxPlayers) {
                  this.user.sendRawMessage("&eInfo | &aYou can add more than &e{0} &aplayer spawns! &e{0} &ais just a minimum value!", maxPlayers);
               }
            }

            List<Location> spawns = new ArrayList(this.arena.getPlayerSpawnPoints());
            spawns.add(this.user.getLocation());
            this.arena.setPlayerSpawnPoints(spawns);
            ConfigUtils.saveConfig(this.plugin, config, "arenas");
         }
      }), 7, 1);
      ItemStack registerItem;
      if (this.arena.isReady()) {
         registerItem = (new ItemBuilder(XMaterial.BARRIER)).name("&a&l           Arena Registered").lore("&7Good job, you went through whole setup!").lore("&7      You can play on this arena now!").enchantment(Enchantment.DURABILITY).flag(ItemFlag.HIDE_ENCHANTS).build();
      } else {
         registerItem = (new ItemBuilder(XMaterial.FIREWORK_ROCKET)).name("       &e&lFinish Arena Setup").lore("&7  Click this when you are done.").lore("&7You'll still be able to edit arena.").build();
      }

      pane.addItem(GuiItem.of(registerItem, (e) -> {
         this.user.closeOpenedInventory();
         if (this.arena.isReady()) {
            this.user.sendRawMessage("&a&l✔ &aThis arena was already validated and is ready to use!");
         } else if (this.plugin.getLobbyManager() != null && this.plugin.getLobbyManager().isSet()) {
            FileConfiguration arenas = ConfigUtils.getConfig(this.plugin, "arenas");
            if (!this.duosArena(arenas)) {
               int spawns = arenas.getStringList(this.path() + "playersSpawnPoints").size();
               if (spawns < this.arena.getMaximumPlayers()) {
                  this.user.sendRawMessage("&c&l✘ &cArena validation failed! Please configure following spawns properly: playersSpawnPoints (must be minimum {0} spawns)", this.arena.getMaximumPlayers());
                  return;
               }
            }

            this.user.sendRawMessage("&a&l✔ &aValidation succeeded! new arena instance: &e{0}", this.arena.getId());
            arenas.set(this.path() + "ready", true);
            ConfigUtils.saveConfig(this.plugin, arenas, "arenas");
            this.arena.setArenaState(ArenaState.WAITING_FOR_PLAYERS);
            this.arena.setReady(true);
            this.arena.setPlayerSpawnPoints((List)arenas.getStringList(this.path() + "playersSpawnPoints").stream().map(LocationSerializer::fromString).collect(Collectors.toList()));
            this.arena.setMode(ArenaMode.fromString(arenas.getString(this.path() + "mode", this.arena.getMode().getId())));
            this.arena.setMinimumPlayers(arenas.getInt(this.path() + "minimumPlayers"));
            this.arena.setMaximumPlayers(arenas.getInt(this.path() + "maximumPlayers"));
            this.arena.setMapName(arenas.getString(this.path() + "mapName"));
            this.arena.start();
            this.plugin.getSignManager().getArenaSigns().stream().filter((arenaSign) -> arenaSign.getArena().equals(this.arena)).map(ArenaSign::getSign).forEach((sign) -> this.plugin.getSignManager().addArenaSign(sign.getBlock(), this.arena));
         } else {
            this.user.sendRawMessage("&c&l✘ &cArena validation failed! Set the shared lobby first with &e/oitc setlobby&c.");
         }
      }), 8, 4);
      paginatedPane.addPane(0, pane);
   }

   private boolean duosArena(FileConfiguration config) {
      if (this.arena.getMode() != ArenaMode.DUOS && this.arena.getMaximumPlayers() <= ArenaMode.SOLOS.getMaximumPlayers()) {
         return ArenaMode.fromString(config.getString(this.path() + "mode", "")) == ArenaMode.DUOS;
      } else {
         return true;
      }
   }
}
