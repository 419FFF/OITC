package me.despical.oitc.arena;

import java.util.stream.Stream;
import me.despical.oitc.Main;
import me.despical.oitc.command.CommandArguments;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Entry points for slopCore parties, patched into OITC's join paths. */
public final class OitcParty {
    private OitcParty() {
    }

    /** Called first thing in ArenaManager.joinAttempt. True means the join has been dealt with. */
    public static boolean intercept(final Player player, final Arena arena) {
        if (player == null || arena == null || !arena.isReady()
                || !arena.isArenaState(ArenaState.WAITING_FOR_PLAYERS, ArenaState.STARTING)) {
            return false;
        }
        return SlopParties.handleJoin(player, arena, teamSize(arena), arena.getMaximumPlayers(),
                () -> arena.getPlayers().size(),
                member -> JavaPlugin.getPlugin(Main.class).getArenaRegistry().isInArena(member),
                member -> {
                    ArenaManager.joinAttempt(member, arena);
                    return arena.getPlayers().contains(member);
                });
    }

    /** A small private game can start with fewer players than the arena normally needs. */
    public static int minPlayers(Object arena, int configured) {
        return SlopParties.minPlayers(arena, configured);
    }

    /** Random join only considers arenas the player's party fits in. */
    public static Stream<?> filter(Stream<?> arenas, CommandArguments arguments) {
        final Player player = (Player) (Object) arguments.getSender();
        return arenas.filter(o -> {
            Arena arena = (Arena) o;
            return SlopParties.fits(player, arena, teamSize(arena), arena.getMaximumPlayers(), arena.getPlayers().size());
        });
    }

    static int teamSize(Arena arena) {
        return arena.getMode() == ArenaMode.DUOS ? 2 : 1;
    }
}
