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

package me.despical.oitc.addons;

import me.despical.oitc.Main;
import me.despical.oitc.api.StatsStorage;
import me.despical.oitc.api.events.game.OITCGameStartEvent;
import me.despical.oitc.api.events.game.OITCGameStopEvent;
import me.despical.oitc.api.events.player.OITCPlayerStatisticChangeEvent;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.duos.ArenaTeam;
import org.bukkit.Location;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * slopCore achievements for One in the Chamber. Calls NetworkAPI by reflection so this jar stays Java 8.
 */
public class OitcAchievements extends Addon<Main> {

	private final Map<Arena, Integer> startSize = new HashMap<Arena, Integer>();
	private final Set<Arena> firstDeath = new HashSet<Arena>();
	private final Set<Arena> firstBlood = new HashSet<Arena>();
	private final Set<UUID> usedSword = new HashSet<UUID>();
	private final Set<UUID> usedBow = new HashSet<UUID>();
	private final Map<UUID, Long> lastGround = new HashMap<UUID, Long>();
	private final Map<UUID, List<Long>> killTimes = new HashMap<UUID, List<Long>>();
	private final Map<UUID, Location> shots = new HashMap<UUID, Location>();

	public OitcAchievements(Main plugin) {
		super(plugin, "Achievements", Main.class);
	}

	@EventHandler
	public void onStart(OITCGameStartEvent event) {
		Arena arena = event.getArena();
		startSize.put(arena, Integer.valueOf(arena.getPlayers().size()));
		firstDeath.remove(arena);
		firstBlood.remove(arena);
		for (Player player : arena.getPlayers()) {
			play(player);
		}
	}

	@EventHandler
	public void onStop(OITCGameStopEvent event) {
		final Arena arena = event.getArena();
		final List<UUID> playing = new ArrayList<UUID>();

		for (Player player : arena.getPlayers()) {
			playing.add(player.getUniqueId());
		}

		// The winning kill records its stat on the next tick. Clearing the weapon
		// flags in this event made "win without a sword" and "win without a bow"
		// unlock after the player had already used them.
		plugin.getServer().getScheduler().runTaskLater(plugin, new Runnable() {
			@Override
			public void run() {
				startSize.remove(arena);
				firstDeath.remove(arena);
				firstBlood.remove(arena);

				for (UUID uuid : playing) {
					clear(uuid);
				}
			}
		}, 2L);
	}

	@EventHandler
	public void onDeath(PlayerDeathEvent event) {
		Player killer = event.getEntity().getKiller();

		if (killer == null) {
			return;
		}

		EntityDamageEvent last = event.getEntity().getLastDamageCause();

		if (last == null) {
			return;
		}

		if (last.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK && sword(killer.getItemInHand())) {
			usedSword.add(killer.getUniqueId());
		}

		if (last.getCause() == EntityDamageEvent.DamageCause.PROJECTILE) {
			usedBow.add(killer.getUniqueId());
		}
	}

	@EventHandler
	public void onStat(OITCPlayerStatisticChangeEvent event) {
		Player player = event.getPlayer();
		if (player == null) {
			return;
		}
		StatsStorage.StatisticType type = event.getStatisticType();
		int number = event.getNumber();
		if (type == StatsStorage.StatisticType.LOCAL_DEATHS && number == 1 && firstDeath.add(event.getArena())) {
			unlock(player, "oitc.first-death");
		}
		if (type == StatsStorage.StatisticType.LOCAL_KILLS && number == 1 && firstBlood.add(event.getArena())) {
			unlock(player, "oitc.first-blood");
		}
		if (type == StatsStorage.StatisticType.LOCAL_KILLS && number > 0) {
			noteKill(player);
			if (!player.isOnGround()) {
				Long ground = lastGround.get(player.getUniqueId());
				if (ground != null && System.currentTimeMillis() - ground.longValue() >= 1000L) {
					unlock(player, "oitc.trickshot");
				}
			}
		}
		if (type == StatsStorage.StatisticType.LOCAL_KILL_STREAK) {
			if (number >= 3) unlock(player, "oitc.bloodthirsty");
			if (number >= 5) unlock(player, "oitc.ruthless");
			if (number >= 10) unlock(player, "oitc.brutal");
			Integer size = startSize.get(event.getArena());
			if (number >= 25 && size != null && size.intValue() == 12) {
				unlock(player, "oitc.serial-killer");
			}
		}
		if (type == StatsStorage.StatisticType.KILLS) {
			if (number >= 25) unlock(player, "oitc.kills.25");
			if (number >= 100) unlock(player, "oitc.kills.100");
			if (number >= 250) unlock(player, "oitc.kills.250");
			if (number >= 500) unlock(player, "oitc.kills.500");
			if (number >= 1000) unlock(player, "oitc.kills.1000");
		}
		int score = plugin.getConfig().getInt("Winning-Score", 25);
		Arena arena = event.getArena();
		boolean duos = arena != null && arena.getMode() == ArenaMode.DUOS;

		if (type == StatsStorage.StatisticType.LOCAL_KILLS && number >= score && !duos) {
			win(player, arena, score);
		}

		if (type == StatsStorage.StatisticType.WINS && duos) {
			win(player, arena, score);
		}
	}

	@EventHandler
	public void onMove(PlayerMoveEvent event) {
		if (event.getPlayer().isOnGround()) {
			lastGround.put(event.getPlayer().getUniqueId(), Long.valueOf(System.currentTimeMillis()));
		}
	}

	@EventHandler
	public void onLaunch(ProjectileLaunchEvent event) {
		if (!(event.getEntity() instanceof Arrow)) {
			return;
		}
		if (!(event.getEntity().getShooter() instanceof Player)) {
			return;
		}
		Player player = (Player) event.getEntity().getShooter();
		usedBow.add(player.getUniqueId());
		shots.put(event.getEntity().getUniqueId(), player.getLocation().clone());
	}

	@EventHandler
	public void onDamage(EntityDamageByEntityEvent event) {
		if (!(event.getEntity() instanceof Player)) {
			return;
		}
		Player victim = (Player) event.getEntity();
		if (event.getDamager() instanceof Player) {
			Player attacker = (Player) event.getDamager();
			if (sword(attacker.getItemInHand())) {
				usedSword.add(attacker.getUniqueId());
			}
			return;
		}
		if (!(event.getDamager() instanceof Projectile)) {
			return;
		}
		Projectile projectile = (Projectile) event.getDamager();
		Location from = shots.remove(projectile.getUniqueId());
		if (from != null && from.getWorld() != null && from.getWorld().equals(victim.getWorld())
				&& from.distance(victim.getLocation()) > 40.0D) {
			unlock(shooter(projectile), "oitc.sniper");
		}
	}

	private void win(Player player, Arena arena, int score) {
		unlock(player, "oitc.first");
		winGame(player);
		int wins = add(player, "oitc.wins", 1);
		if (wins >= 10) unlock(player, "oitc.wins.10");
		if (wins >= 50) unlock(player, "oitc.wins.50");
		if (wins >= 100) unlock(player, "oitc.wins.100");
		if (wins >= 250) unlock(player, "oitc.wins.250");
		if (wins >= 500) unlock(player, "oitc.wins.500");
		if (!usedSword.contains(player.getUniqueId())) {
			unlock(player, "oitc.gunslinger");
		}
		if (!usedBow.contains(player.getUniqueId())) {
			unlock(player, "oitc.no-bow");
		}
		if (StatsStorage.getUserStats(player, StatsStorage.StatisticType.LOCAL_DEATHS) == 0) {
			unlock(player, "oitc.the-one");
		}
		Integer size = startSize.get(arena);
		int players = size == null ? arena.getPlayers().size() : size.intValue();
		int bit = 0;
		if (players == 2) {
			bit |= 1;
			int duels = add(player, "oitc.duels", 1);
			if (duels >= 5) unlock(player, "oitc.duel.5");
			if (duels >= 10) unlock(player, "oitc.duel.10");
			if (duels >= 25) unlock(player, "oitc.duel.25");
			if (duels >= 50) unlock(player, "oitc.duel.50");
			if (duels >= 100) unlock(player, "oitc.duel.100");
		}
		if (players >= 2 && players <= 6) {
			bit |= 2;
		}
		if (players >= 3 && players <= 12) {
			bit |= 4;
		}
		grantBit(player, bit);
		if (arena != null && arena.getMode() == ArenaMode.DUOS) {
			List<ArenaTeam> leaders = arena.duos().leaders();

			for (ArenaTeam team : arena.duos().ranked()) {
				if (leaders.contains(team) || team.score() != score - 1) {
					continue;
				}

				for (Player other : team.online()) {
					unlock(other, "oitc.so-close");
				}
			}

			return;
		}

		for (Player other : arena.getPlayers()) {
			if (other.equals(player)) {
				continue;
			}
			if (StatsStorage.getUserStats(other, StatsStorage.StatisticType.LOCAL_KILLS) == score - 1) {
				unlock(other, "oitc.so-close");
			}
		}
	}

	private void noteKill(Player player) {
		List<Long> times = killTimes.get(player.getUniqueId());
		if (times == null) {
			times = new ArrayList<Long>();
			killTimes.put(player.getUniqueId(), times);
		}
		long now = System.currentTimeMillis();
		times.add(Long.valueOf(now));
		int recent = 0;
		for (Long time : times) {
			if (now - time.longValue() <= 5000L) {
				recent++;
			}
		}
		if (recent >= 5) {
			unlock(player, "oitc.killimanjaro");
		}
	}

	private void grantBit(Player player, int bit) {
		if (bit == 0) {
			return;
		}
		int mask = get(player, "oitc.modes");
		if ((mask & bit) != bit) {
			add(player, "oitc.modes", bit & ~mask);
			mask |= bit;
		}
		if ((mask & 7) == 7) {
			unlock(player, "oitc.serial-winner");
		}
	}

	private void clear(UUID uuid) {
		usedSword.remove(uuid);
		usedBow.remove(uuid);
		killTimes.remove(uuid);
		lastGround.remove(uuid);
	}

	private static Player shooter(Projectile projectile) {
		Object source = projectile.getShooter();
		return source instanceof Player ? (Player) source : null;
	}

	private static boolean sword(org.bukkit.inventory.ItemStack stack) {
		if (stack == null || stack.getType() == null) {
			return false;
		}
		String name = stack.getType().name();
		return name.endsWith("SWORD");
	}

	private static void unlock(Player player, String id) {
		if (player == null) {
			return;
		}
		invoke("unlockAchievement", new Class[]{Player.class, String.class}, new Object[]{player, id});
	}

	private static int add(Player player, String id, int amount) {
		Object value = invoke("addProgress", new Class[]{Player.class, String.class, int.class},
				new Object[]{player, id, Integer.valueOf(amount)});
		return value instanceof Integer ? ((Integer) value).intValue() : 0;
	}

	private static int get(Player player, String id) {
		Object value = invoke("getProgress", new Class[]{Player.class, String.class}, new Object[]{player, id});
		return value instanceof Integer ? ((Integer) value).intValue() : 0;
	}

	private static void play(Player player) {
		invoke("noteMinigameStart", new Class[]{Player.class}, new Object[]{player});
	}

	private static void winGame(Player player) {
		invoke("noteMinigameWin", new Class[]{Player.class}, new Object[]{player});
	}

	private static Object invoke(String name, Class[] types, Object[] args) {
		try {
			Class apiClass = Class.forName("com.slop.core.api.NetworkAPI");
			Object api = apiClass.getMethod("get").invoke(null);
			return apiClass.getMethod(name, types).invoke(api, args);
		} catch (Throwable ignored) {
			return null;
		}
	}
}
