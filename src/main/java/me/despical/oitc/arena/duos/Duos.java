package me.despical.oitc.arena.duos;

import me.despical.oitc.Main;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Teams of two for a duos arena. Solos and 1v1 leave this unused.
 */
public final class Duos {

	private static final Main plugin = JavaPlugin.getPlugin(Main.class);

	private final Arena arena;
	private final List<ArenaTeam> teams = new ArrayList<ArenaTeam>();
	private final Map<UUID, ArenaTeam> byPlayer = new ConcurrentHashMap<UUID, ArenaTeam>();
	private boolean contested;

	public Duos(Arena arena) {
		this.arena = arena;
	}

	public boolean active() {
		return arena.getMode() == ArenaMode.DUOS;
	}

	public ArenaTeam team(Player player) {
		return player == null ? null : byPlayer.get(player.getUniqueId());
	}

	public boolean together(Player first, Player second) {
		ArenaTeam team = team(first);
		return team != null && team == team(second);
	}

	public boolean locked(Player player) {
		Player partner = partnerInArena(player);
		ArenaTeam team = team(player);
		return partner != null && team != null && team == team(partner);
	}

	public List<ArenaTeam> teams() {
		return new ArrayList<ArenaTeam>(teams);
	}

	public void join(Player player) {
		if (!active() || player == null) {
			return;
		}

		ensureTeams();
		Player partner = partnerInArena(player);

		if (partner != null && pair(player, partner, true)) {
			String message = plugin.getChatManager().prefixedRawMessage("&aYou and &e" + partner.getName() + " &aare on the " + label(team(player)) + " &ateam.");
			player.sendMessage(message);
			partner.sendMessage(message);
			arena.getScoreboardManager().applyTeams();
			TeamSelector.refresh(arena);
		}
	}

	public void leave(Player player) {
		if (player == null) {
			return;
		}

		ArenaTeam team = byPlayer.remove(player.getUniqueId());

		if (team != null) {
			team.remove(player);
		}

		player.setPlayerListName(null);

		if (active()) {
			arena.getScoreboardManager().applyTeams();
			TeamSelector.refresh(arena);
		}
	}

	public void clear() {
		for (ArenaTeam team : teams) {
			team.clear();
		}

		teams.clear();
		byPlayer.clear();
		contested = false;
	}

	public boolean select(Player player, ArenaTeam team) {
		if (!active() || player == null || team == null || !teams.contains(team)) {
			return false;
		}

		if (locked(player)) {
			Player partner = partnerInArena(player);
			player.sendMessage(plugin.getChatManager().prefixedRawMessage("&cYou share a team with your party" + (partner == null ? "." : " &e" + partner.getName() + "&c.")));
			return false;
		}

		if (team(player) == team) {
			player.sendMessage(plugin.getChatManager().prefixedRawMessage("&cYou are already on the " + label(team) + " &cteam."));
			return false;
		}

		if (team.full()) {
			player.sendMessage(plugin.getChatManager().prefixedRawMessage("&cThe " + label(team) + " &cteam is full."));
			return false;
		}

		ArenaTeam current = byPlayer.remove(player.getUniqueId());

		if (current != null) {
			current.remove(player, false);
		}

		team.add(player.getUniqueId());
		byPlayer.put(player.getUniqueId(), team);
		show(player, team);
		player.sendMessage(plugin.getChatManager().prefixedRawMessage("&aYou joined the " + label(team) + " &ateam."));
		arena.getScoreboardManager().applyTeams();
		TeamSelector.refresh(arena);
		return true;
	}

	public void assignForStart() {
		if (!active()) {
			return;
		}

		ensureTeams();
		List<Player> queued = new ArrayList<Player>();

		for (Player player : arena.getPlayers()) {
			if (!plugin.getUserManager().getUser(player).isSpectator()) {
				queued.add(player);
			}
		}

		for (Player player : queued) {
			if (byPlayer.containsKey(player.getUniqueId())) {
				continue;
			}

			Player partner = partnerInArena(player);

			if (partner != null && queued.contains(partner)) {
				pair(player, partner, false);
			}
		}

		for (Player player : queued) {
			if (byPlayer.containsKey(player.getUniqueId())) {
				continue;
			}

			Player partner = partnerInArena(player);

			if (partner != null && queued.contains(partner) && !byPlayer.containsKey(partner.getUniqueId())) {
				continue;
			}

			ArenaTeam open = smallestOpen();

			if (open == null) {
				break;
			}

			open.add(player.getUniqueId());
			byPlayer.put(player.getUniqueId(), open);
		}

		for (Player player : queued) {
			show(player, team(player));
		}

		contested = teamsLeft() >= 2;
		arena.getScoreboardManager().applyTeams();
	}

	/**
	 * True once two teams actually started and only one of them still has someone in the round.
	 * A lone pair is not ended the moment the game starts.
	 */
	public boolean elimination() {
		return contested && teamsLeft() <= 1;
	}

	public void dress(Player player) {
		if (!active() || arena.getArenaState() != ArenaState.IN_GAME) {
			return;
		}

		ArenaTeam team = team(player);

		if (team == null) {
			return;
		}

		ItemStack helmet = new ItemStack(Material.LEATHER_HELMET);
		LeatherArmorMeta meta = (LeatherArmorMeta) helmet.getItemMeta();
		meta.setColor(team.color().dye());
		helmet.setItemMeta(meta);
		player.getInventory().setHelmet(helmet);
		show(player, team);
	}

	public int teamsLeft() {
		int count = 0;

		for (ArenaTeam team : teams) {
			if (team.present(arena)) {
				count++;
			}
		}

		return count;
	}

	public List<ArenaTeam> leaders() {
		List<ArenaTeam> present = presentTeams();

		if (present.isEmpty()) {
			return present;
		}

		present.sort(Comparator.comparingInt(ArenaTeam::score).reversed().thenComparingInt(team -> team.color().ordinal()));
		int best = present.get(0).score();
		List<ArenaTeam> leaders = new ArrayList<ArenaTeam>();

		for (ArenaTeam team : present) {
			if (team.score() == best) {
				leaders.add(team);
			}
		}

		return leaders;
	}

	public List<ArenaTeam> ranked() {
		List<ArenaTeam> present = presentTeams();
		present.sort(Comparator.comparingInt(ArenaTeam::score).reversed().thenComparingInt(team -> team.color().ordinal()));
		return present;
	}

	public int rank(Player player) {
		ArenaTeam team = team(player);

		if (team == null) {
			return 0;
		}

		List<ArenaTeam> ranked = ranked();

		for (int i = 0; i < ranked.size(); i++) {
			if (ranked.get(i) == team) {
				return i + 1;
			}
		}

		return 0;
	}

	public String label(ArenaTeam team) {
		return team == null ? ChatColor.GRAY + "none" : team.color().chat() + team.color().getName();
	}

	private List<ArenaTeam> presentTeams() {
		List<ArenaTeam> present = new ArrayList<ArenaTeam>();

		for (ArenaTeam team : teams) {
			if (team.present(arena)) {
				present.add(team);
			}
		}

		return present;
	}

	private void ensureTeams() {
		int needed = Math.max(1, (arena.getMaximumPlayers() + 1) / 2);
		needed = Math.min(needed, TeamColor.values().length);

		while (teams.size() < needed) {
			teams.add(new ArenaTeam(TeamColor.values()[teams.size()]));
		}
	}

	private boolean pair(Player first, Player second, boolean announce) {
		ArenaTeam firstTeam = team(first);
		ArenaTeam secondTeam = team(second);

		if (firstTeam != null && firstTeam == secondTeam) {
			return false;
		}

		ArenaTeam destination = null;

		if (firstTeam != null && !firstTeam.full() && secondTeam == null) {
			destination = firstTeam;
		} else if (secondTeam != null && !secondTeam.full() && firstTeam == null) {
			destination = secondTeam;
		} else {
			destination = emptyTeam();
		}

		if (destination == null) {
			if (announce) {
				first.sendMessage(plugin.getChatManager().prefixedRawMessage("&cCouldn't put your party on the same team."));
			}

			return false;
		}

		if (firstTeam != null && firstTeam != destination) {
			firstTeam.remove(first, false);
			byPlayer.remove(first.getUniqueId());
		}

		if (secondTeam != null && secondTeam != destination) {
			secondTeam.remove(second, false);
			byPlayer.remove(second.getUniqueId());
		}

		place(first, destination);
		place(second, destination);
		return true;
	}

	private void place(Player player, ArenaTeam team) {
		if (team(player) == team) {
			show(player, team);
			return;
		}

		team.add(player.getUniqueId());
		byPlayer.put(player.getUniqueId(), team);
		show(player, team);
	}

	private ArenaTeam emptyTeam() {
		for (ArenaTeam team : teams) {
			if (team.size() == 0) {
				return team;
			}
		}

		return null;
	}

	private ArenaTeam smallestOpen() {
		ArenaTeam open = null;

		for (ArenaTeam team : teams) {
			if (team.full()) {
				continue;
			}

			if (open == null || team.size() < open.size()) {
				open = team;
			}
		}

		return open;
	}

	private Player partnerInArena(Player player) {
		Player partner = PartyHook.partner(player);
		return partner != null && arena.getPlayers().contains(partner) ? partner : null;
	}

	private void show(Player player, ArenaTeam team) {
		if (me.despical.oitc.arena.TabFormat.enabled(plugin)) {
			String list = player.getPlayerListName();

			if (list != null && !list.equals(player.getName())) {
				player.setPlayerListName(null);
			}

			me.despical.oitc.arena.ArenaUtils.updateNameTagsVisibility(player);
			return;
		}

		if (team == null) {
			player.setPlayerListName(null);
			return;
		}

		String colored = team.color().chat() + player.getName();

		if (colored.length() > 16) {
			colored = colored.substring(0, 16);
		}

		player.setPlayerListName(colored);
	}
}
