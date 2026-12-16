/*
 * OITC - Kill your opponents and reach 25 points to win!
 * Copyright (C) 2024 Despical
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package me.despical.oitc.events;

import me.clip.placeholderapi.PlaceholderAPI;
import me.despical.commons.compat.Titles;
import me.despical.commons.compat.XMaterial;
import me.despical.commons.miscellaneous.AttributeUtils;
import me.despical.commons.miscellaneous.PlayerUtils;
import me.despical.commons.serializer.InventorySerializer;
import me.despical.commons.util.Collections;
import me.despical.oitc.ConfigPreferences;
import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaManager;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.duos.ArenaTeam;
import me.despical.oitc.handlers.lobby.LogoutLocation;
import me.despical.oitc.handlers.rewards.Reward;
import me.despical.oitc.user.User;
import me.despical.oitc.util.Utils;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.*;
import org.bukkit.entity.minecart.HopperMinecart;
import org.bukkit.entity.minecart.StorageMinecart;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;

import java.util.EnumSet;
import java.util.Set;

/**
 * @author Despical
 * <p>
 * Created at 02.07.2020
 */
public class Events extends EventListener {

	private static final Set<Material> CONTAINERS = EnumSet.of(
		Material.CHEST,
		Material.TRAPPED_CHEST,
		Material.ENDER_CHEST,
		Material.FURNACE,
		Material.BURNING_FURNACE,
		Material.DISPENSER,
		Material.DROPPER,
		Material.HOPPER,
		Material.BREWING_STAND
	);

	public Events(Main plugin) {
		super(plugin);
	}

	@EventHandler
	public void onLogin(PlayerLoginEvent e) {
		if (!plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED) || e.getResult() != PlayerLoginEvent.Result.KICK_WHITELIST) {
			return;
		}

		if (e.getPlayer().hasPermission(plugin.getPermissionsManager().getJoinPerm())) {
			e.setResult(PlayerLoginEvent.Result.ALLOWED);
		}
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		Player eventPlayer = event.getPlayer();
		userManager.addUser(eventPlayer);

		if (!plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
			sendToLobby(eventPlayer);
		}

		if (plugin.getOption(ConfigPreferences.Option.BUNGEE_ENABLED)) {
			arenaRegistry.getBungeeArena().teleportToLobby(eventPlayer);
			return;
		}

		for (Player player : plugin.getServer().getOnlinePlayers()) {
			if (!arenaRegistry.isInArena(player)) {
				continue;
			}

			PlayerUtils.hidePlayer(player, eventPlayer, plugin);
			PlayerUtils.hidePlayer(eventPlayer, player, plugin);
		}

		if (plugin.getOption(ConfigPreferences.Option.INVENTORY_MANAGER_ENABLED)) {
			InventorySerializer.loadInventory(plugin, eventPlayer);
		}

		giveHubItem(eventPlayer);
	}

	@EventHandler
	public void onLobbyDamage(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof Player)) {
			return;
		}

		Player player = (Player) event.getEntity();

		final Arena arena = arenaRegistry.getArena(player);

		if (arena == null || arena.getArenaState() == ArenaState.IN_GAME) {
			return;
		}

		event.setCancelled(true);
		player.setFireTicks(0);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		handleQuit(event.getPlayer());
	}

	@EventHandler
	public void onKick(PlayerKickEvent event) {
		handleQuit(event.getPlayer());
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onLoginSpawnLobby(PlayerLoginEvent event) {
		if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
			return;
		}

		Location lobby = lobby();

		if (lobby != null) {
			LogoutLocation.apply(event.getPlayer(), lobby);
		}
	}

	private void handleQuit(Player player) {
		final Arena arena = arenaRegistry.getArena(player);

		if (arena != null) {
			ArenaManager.leaveAttempt(player, arena, true);
		}

		userManager.removeUser(player);
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onQuitSaveLobby(PlayerQuitEvent event) {
		Location lobby = lobby();

		if (lobby != null) {
			LogoutLocation.apply(event.getPlayer(), lobby);
		}
	}

	private void giveHubItem(Player player) {
		if (player == null || !player.isOnline() || arenaRegistry.isInArena(player) || !plugin.getConfig().getBoolean("Hub-Item.Enabled", true)) {
			return;
		}

		User user = userManager.getUser(player);

		if (user != null) {
			user.addGameItem("hub-item");
		}
	}

	private void sendToLobby(Player player) {
		teleportLobby(player);

		long[] delays = {1L, 15L};

		for (long delay : delays) {
			plugin.getServer().getScheduler().runTaskLater(plugin, () -> teleportLobby(player), delay);
		}
	}

	private void teleportLobby(Player player) {
		if (!player.isOnline() || arenaRegistry.getArena(player) != null) {
			return;
		}

		Location lobby = lobby();

		if (lobby == null) {
			return;
		}

		player.teleport(lobby);
		player.setFallDistance(0F);
		giveHubItem(player);
	}

	private boolean creativeInLobby(Player player) {
		if (player.getGameMode() != GameMode.CREATIVE) {
			return false;
		}

		Arena arena = arenaRegistry.getArena(player);
		return arena == null || arena.getArenaState() != ArenaState.IN_GAME;
	}

	private Location lobby() {
		if (plugin.getLobbyManager() == null || !plugin.getLobbyManager().isSet()) {
			return null;
		}

		return plugin.getLobbyManager().getLobbyLocation();
	}

	@EventHandler
	public void onCommandExecute(PlayerCommandPreprocessEvent event) {
		if (!arenaRegistry.isInArena(event.getPlayer())) {
			return;
		}

		if (!plugin.getOption(ConfigPreferences.Option.BLOCK_COMMANDS)) {
			return;
		}

		for (String msg : plugin.getConfig().getStringList("Whitelisted-Commands")) {
			if (event.getMessage().contains(msg)) {
				return;
			}
		}

		if (event.getPlayer().hasPermission("oitc.admin")) {
			return;
		}

		if (Collections.contains(event.getMessage(), "/oneinthechamber", "/oitc", "/oitc leave", "/oitc stats")) {
			return;
		}

		event.setCancelled(true);
		event.getPlayer().sendMessage(chatManager.prefixedMessage("In-Game.Only-Command-Ingame-Is-Leave"));
	}

	@EventHandler
	public void onInGameInteract(PlayerInteractEvent event) {
		if (!arenaRegistry.isInArena(event.getPlayer()) || event.getClickedBlock() == null) {
			return;
		}

		if (CONTAINERS.contains(event.getClickedBlock().getType())) {
			event.setCancelled(true);
			event.setUseInteractedBlock(Event.Result.DENY);
			event.setUseItemInHand(Event.Result.DENY);
			return;
		}

		event.setCancelled(Collections.contains(event.getClickedBlock().getType(), XMaterial.PAINTING.parseMaterial(), XMaterial.FLOWER_POT.parseMaterial()));
	}

	@EventHandler
	public void onContainerOpen(InventoryOpenEvent event) {
		if (!(event.getPlayer() instanceof Player)) {
			return;
		}

		Player player = (Player) event.getPlayer();

		if (!arenaRegistry.isInArena(player) || !isContainerInventory(event.getInventory())) {
			return;
		}

		event.setCancelled(true);
	}

	private boolean isContainerInventory(Inventory inventory) {
		switch (inventory.getType()) {
			case FURNACE:
			case DISPENSER:
			case DROPPER:
			case HOPPER:
			case BREWING:
			case ENDER_CHEST:
				return true;
			case CHEST:
				// Only real chests, so the plugin's own menus still open.
				InventoryHolder holder = inventory.getHolder();
				return holder instanceof BlockState || holder instanceof DoubleChest || holder instanceof StorageMinecart || holder instanceof HopperMinecart;
			default:
				return false;
		}
	}

	@EventHandler
	public void onInGameBedEnter(PlayerBedEnterEvent event) {
		if (arenaRegistry.isInArena(event.getPlayer())) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onFoodLevelChange(FoodLevelChangeEvent event) {
		if (event.getEntity().getType() == EntityType.PLAYER && arenaRegistry.isInArena((Player) event.getEntity())) {
			event.setFoodLevel(20);
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onBlockBreak(BlockBreakEvent event) {
		if (arenaRegistry.isInArena(event.getPlayer()) && !creativeInLobby(event.getPlayer())) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onBuild(BlockPlaceEvent event) {
		if (arenaRegistry.isInArena(event.getPlayer()) && !creativeInLobby(event.getPlayer())) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onHangingBreak(HangingBreakByEntityEvent event) {
		if (event.getEntity() instanceof ItemFrame || event.getEntity() instanceof Painting) {
			if (event.getRemover() instanceof Player && arenaRegistry.isInArena((Player) event.getRemover())) {
				event.setCancelled(true);
				return;
			}

			if (!(event.getRemover() instanceof Arrow)) {
				return;
			}

			Arrow arrow = (Arrow) event.getRemover();

			if (arrow.getShooter() instanceof Player && arenaRegistry.isInArena((Player) arrow.getShooter())) {
				event.setCancelled(true);
			}
		}
	}

	/** Arrows knock the item out of a frame without breaking the frame, so HangingBreakByEntityEvent doesn't cover it. */
	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void onItemFrameShot(EntityDamageByEntityEvent event) {
		if (!(event.getEntity() instanceof ItemFrame) || !(event.getDamager() instanceof Projectile)) {
			return;
		}

		ProjectileSource source = ((Projectile) event.getDamager()).getShooter();

		if (source instanceof Player && arenaRegistry.isInArena((Player) source)) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onDamageEntity(EntityDamageByEntityEvent e) {
		if (!(e.getEntity() instanceof Player) || !(e.getDamager() instanceof Player)) return;

		Player player = (Player) e.getEntity();
		Player damager = (Player) e.getDamager();

		if (arenaRegistry.isInArena(player) && arenaRegistry.isInArena(damager)) {
			Arena arena = arenaRegistry.getArena(player);

			if (arena != null && arena.duos().together(player, damager)) {
				e.setCancelled(true);
				return;
			}

			User user = plugin.getUserManager().getUser(player);

			if (user.getCooldown("respawn_protection") > 0) {
				e.setDamage(0D);
				e.setCancelled(true);
			}
		}
	}

	@EventHandler
	public void onArrowDamage(EntityDamageByEntityEvent e) {
		if (!(e.getEntity() instanceof Player) || !(e.getDamager() instanceof Arrow)) return;

		Player player = (Player) e.getEntity();
		Arrow arrow = (Arrow) e.getDamager();

		if (!(arrow.getShooter() instanceof Player)) return;

		Player shooter = (Player) arrow.getShooter();

		if (arenaRegistry.isInArena(player) && arenaRegistry.isInArena(shooter)) {
			if (!player.getUniqueId().equals(shooter.getUniqueId())) {
				Arena arena = arenaRegistry.getArena(player);

				if (arena != null && arena.duos().together(player, shooter)) {
					e.setCancelled(true);
					plugin.getGameItemManager().giveArrow(shooter, arena);
					return;
				}

				User user = plugin.getUserManager().getUser(player);

				if (user.getCooldown("respawn_protection") > 0) {
					e.setCancelled(true);
					return;
				}

				e.setDamage(100.0);
			} else {
				e.setCancelled(true);
			}
		}
	}

	@EventHandler
	public void onDeath(PlayerDeathEvent e) {
		Player victim = e.getEntity();
		Arena arena = arenaRegistry.getArena(e.getEntity());

		if (arena == null) {
			return;
		}

		e.setDeathMessage("");
		e.getDrops().clear();
		e.setDroppedExp(0);
		e.getEntity().getLocation().getWorld().playEffect(e.getEntity().getLocation(), Effect.STEP_SOUND, Material.REDSTONE_BLOCK);
		e.getEntity().playEffect(org.bukkit.EntityEffect.HURT);

		User victimUser = userManager.getUser(victim);
		victimUser.setStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK, 0);
		victimUser.addStat(StatsStorage.StatisticType.LOCAL_DEATHS, 1);
		victimUser.addStat(StatsStorage.StatisticType.DEATHS, 1);
		victimUser.performReward(Reward.RewardType.DEATH);
		victimUser.setCooldown("respawn_protection", plugin.getConfig().getInt("Respawn-Protection.Invulnerable"));

		plugin.getServer().getScheduler().runTaskLater(plugin, () -> victim.spigot().respawn(), 5);

		Player killer = victim.getKiller();

		if (killer == null) {
			arena.broadcastMessage(chatManager.prefixedMessage("in_game.messages.unknown_death").replace("%player%", victim.getName()));
			arena.getScoreboardManager().refresh();
			return;
		}

		User killerUser = userManager.getUser(victim.getKiller());
		killerUser.sendTitle("", chatManager.message("in_game.messages.score_subtitle"));
		killerUser.addStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK, 1);
		killerUser.addStat(StatsStorage.StatisticType.LOCAL_KILLS, 1);
		killerUser.addStat(StatsStorage.StatisticType.KILLS, 1);
		killerUser.performReward(Reward.RewardType.KILL);

		if (plugin.getOption(ConfigPreferences.Option.HEAL_ON_KILL)) {
			AttributeUtils.healPlayer(killer);
		}

		int killStreak = killerUser.getStat(StatsStorage.StatisticType.LOCAL_KILL_STREAK);

		if (killStreak == 1) {
			arena.broadcastMessage(chatManager.prefixedFormattedMessage(arena, chatManager.message("in_game.messages.death").replace("%killer%", victim.getKiller().getName()), victim));
		} else {
			arena.broadcastMessage(chatManager.prefixedFormattedMessage(arena, chatManager.getStreakMessage(killStreak).replace("%killer%", victim.getKiller().getName()), victim));
		}

		plugin.getGameItemManager().giveArrow(killer, arena);
		arena.getScoreboardManager().refresh();

		int winningScore = plugin.getConfig().getInt("Winning-Score", 25);

		if (arena.getMode() == ArenaMode.DUOS) {
			ArenaTeam team = arena.duos().team(killer);

			if (team != null && team.score() >= winningScore) {
				ArenaManager.stopGame(false, arena);
			}
		} else if (StatsStorage.getUserStats(killer, StatsStorage.StatisticType.LOCAL_KILLS) == winningScore) {
			ArenaManager.stopGame(false, arena);
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onRespawn(PlayerRespawnEvent event) {
		Player player = event.getPlayer();
		Arena arena = arenaRegistry.getArena(player);

		if (arena == null || arena.getArenaState() != ArenaState.IN_GAME) {
			Location lobby = lobby();

			if (lobby != null) {
				event.setRespawnLocation(lobby);
			}

			plugin.getServer().getScheduler().runTask(plugin, () -> giveHubItem(player));
			return;
		}

		event.setRespawnLocation(arena.getRandomSpawnPoint());

		int invisibilityDuration = plugin.getConfig().getInt("Respawn-Protection.Invisibility");

		if (invisibilityDuration != 0) {
			plugin.getServer().getScheduler().runTaskLater(plugin, () -> Utils.addPotionEffect(player, PotionEffectType.INVISIBILITY, invisibilityDuration, 0), 1);
		}

		Titles.sendTitle(player, 10, 40, 10, "", chatManager.message("in_game.messages.death_subtitle"));

		plugin.getGameItemManager().giveKit(player, arena);
		arena.duos().dress(player);
	}

	@EventHandler
	public void onHealthRegen(EntityRegainHealthEvent event) {
		if (!(event.getEntity() instanceof Player)) return;

		if (!arenaRegistry.isInArena((Player) event.getEntity())) return;

		if (!plugin.getOption(ConfigPreferences.Option.REGEN_ENABLED)) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onInteractWithArmorStand(PlayerArmorStandManipulateEvent event) {
		if (arenaRegistry.isInArena(event.getPlayer())) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onItemMove(InventoryClickEvent e) {
		if (!(e.getWhoClicked() instanceof Player)) {
			return;
		}

		Player player = (Player) e.getWhoClicked();

		if (userManager.getUser(player).getArena() == null) return;

		if (e.getView().getType() == InventoryType.CRAFTING || e.getView().getType() == InventoryType.PLAYER) {
			e.setResult(Event.Result.DENY);
		}
	}

	@EventHandler
	public void playerCommandExecution(PlayerCommandPreprocessEvent e) {
		if (plugin.getOption(ConfigPreferences.Option.ENABLE_SHORT_COMMANDS)) {
			Player player = e.getPlayer();

			if (e.getMessage().equalsIgnoreCase("/start")) {
				player.performCommand("oitc forcestart");
				e.setCancelled(true);
				return;
			}

			if (e.getMessage().equalsIgnoreCase("/leave")) {
				player.performCommand("oitc leave");
				e.setCancelled(true);
			}
		}
	}

	@EventHandler
	public void onFallDamage(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof Player)) {
			return;
		}

		Player victim = (Player) event.getEntity();

		if (!arenaRegistry.isInArena(victim)) {
			return;
		}

		if (event.getCause().equals(EntityDamageEvent.DamageCause.FALL)) {
			if (plugin.getOption(ConfigPreferences.Option.DISABLE_FALL_DAMAGE)) {
				return;
			}

			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onPickupItem(PlayerPickupItemEvent event) {
		if (plugin.getOption(ConfigPreferences.Option.ENABLE_ARROW_PICKUPS)) return;

		if (!arenaRegistry.isInArena(event.getPlayer())) {
			return;
		}

		event.setCancelled(true);
		event.getItem().remove();
	}

	@EventHandler
	public void onDrop(PlayerDropItemEvent event) {
		if (arenaRegistry.isInArena(event.getPlayer())) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onChatInGame(AsyncPlayerChatEvent event) {
		Player player = event.getPlayer();
		Arena arena = arenaRegistry.getArena(player);

		if (arena == null) {
			if (!plugin.getOption(ConfigPreferences.Option.DISABLE_SEPARATE_CHAT)) {
				arenaRegistry.getArenas().forEach(loopArena -> loopArena.getPlayers().forEach(p -> event.getRecipients().remove(p)));
			}

			return;
		}

		if (plugin.getOption(ConfigPreferences.Option.CHAT_FORMAT_ENABLED)) {
			String message = formatChatPlaceholders(chatManager.message("In-Game.Game-Chat-Format"), player, event.getMessage());

			if (!plugin.getOption(ConfigPreferences.Option.DISABLE_SEPARATE_CHAT)) {
				event.setCancelled(true);

				boolean dead = userManager.getUser(player).isSpectator();

				for (Player p : arena.getPlayers()) {
					if (dead && arena.getPlayersLeft().contains(p)) {
						continue;
					}

					p.sendMessage(dead ? formatChatPlaceholders(chatManager.message("In-Game.Game-Death-Format"), player, message) : message);
				}

				plugin.getServer().getConsoleSender().sendMessage(message);
			} else {
				event.setMessage(message);
			}
		}
	}

	private String formatChatPlaceholders(String message, Player player, String saidMessage) {
		String formatted = message;
		String name = player.getName();
		Arena arena = arenaRegistry.getArena(player);

		if (arena != null) {
			ArenaTeam team = arena.duos().team(player);

			if (team != null) {
				name = team.color().code() + name + "&7";
			}
		}

		formatted = formatted.replace("%player%", name);
		formatted = formatted.replace("%message%", ChatColor.stripColor(saidMessage));

		if (chatManager.isPapiEnabled()) {
			formatted = PlaceholderAPI.setPlaceholders(player, formatted);
		}

		return chatManager.coloredRawMessage(formatted);
	}
}