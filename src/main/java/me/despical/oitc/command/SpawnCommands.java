package me.despical.oitc.command;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import me.despical.oitc.arena.Arena;
import me.despical.oitc.arena.ArenaMode;
import me.despical.oitc.arena.ArenaState;
import me.despical.oitc.arena.spawn.WorldEditAnchor;
import me.despical.oitc.command.annotations.Command;
import me.despical.oitc.command.annotations.Command.SenderType;
import me.despical.oitc.commons.configuration.ConfigUtils;
import me.despical.oitc.commons.serializer.LocationSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class SpawnCommands extends AbstractCommandHandler implements Listener {
   private final Map<UUID, CopiedSpawns> clipboards = new HashMap();

   public SpawnCommands() {
      plugin.getServer().getPluginManager().registerEvents(this, plugin);
   }

   @Command(
      name = "oitc.spawns",
      permission = "oitc.admin.spawns",
      desc = "Copy spawn points with relative coordinates, lined up with WorldEdit //copy and //paste.",
      usage = "/oitc spawns <copy|paste> <arena> [all|append|-o]",
      senderType = SenderType.PLAYER
   )
   public void spawnsCommand(CommandArguments arguments) {
      Player player = (Player)arguments.getSender();
      if (arguments.getArguments().length < 2) {
         player.sendMessage(chatManager.prefixedRawMessage("&cUsage: &e/oitc spawns <copy|paste> <arena> [all|append|-o]"));
      } else {
         String action = arguments.getArgument(0);
         if (action.equalsIgnoreCase("copy")) {
            this.copy(player, arguments.getArgument(1), arguments.getArguments());
         } else if (action.equalsIgnoreCase("paste")) {
            this.paste(player, arguments.getArgument(1), arguments.getArguments());
         } else {
            player.sendMessage(chatManager.prefixedRawMessage("&cUsage: &e/oitc spawns <copy|paste> <arena> [all|append|-o]"));
         }
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      this.clipboards.remove(event.getPlayer().getUniqueId());
   }

   private void copy(Player player, String arenaId, String[] args) {
      boolean all = false;

      for(int i = 2; i < args.length; ++i) {
         if (!args[i].equalsIgnoreCase("all")) {
            player.sendMessage(chatManager.prefixedRawMessage("&cUnknown option &e" + args[i] + "&c. Use &eall &cto ignore the WorldEdit area."));
            return;
         }

         all = true;
      }

      Arena arena = arenaRegistry.getArena(arenaId);
      if (arena == null) {
         player.sendMessage(chatManager.prefixedMessage("Commands.no_arena_like_that"));
      } else {
         List<Location> spawns = arena.getPlayerSpawnPoints();
         if (spawns != null && !spawns.isEmpty()) {
            WorldEditAnchor anchor = WorldEditAnchor.capture(player);
            WorldEditAnchor.Placement placement = WorldEditAnchor.placement(player);
            boolean fromClipboard = anchor != null && anchor.isClipboard();
            double originX;
            double originY;
            double originZ;
            String originWorld;
            if (fromClipboard) {
               double[] origin = anchor.worldOrigin();
               originX = origin[0];
               originY = origin[1];
               originZ = origin[2];
               originWorld = anchor.getWorldName() != null ? anchor.getWorldName() : player.getWorld().getName();
            } else if (placement != null) {
               originX = placement.getX();
               originY = placement.getY();
               originZ = placement.getZ();
               originWorld = player.getWorld().getName();
            } else {
               Location feet = player.getLocation();
               originX = (double)feet.getBlockX();
               originY = (double)feet.getBlockY();
               originZ = (double)feet.getBlockZ();
               originWorld = feet.getWorld().getName();
            }

            List<Offset> offsets = new ArrayList();
            String copiedWorld = null;
            int outside = 0;
            int wrongWorld = 0;

            for(Location spawn : spawns) {
               if (spawn != null && spawn.getWorld() != null) {
                  if (anchor != null && !all) {
                     if (!anchor.contains(spawn)) {
                        if (anchor.getWorldName() != null && !anchor.getWorldName().equals(spawn.getWorld().getName())) {
                           ++wrongWorld;
                        } else {
                           ++outside;
                        }
                        continue;
                     }
                  } else if (!spawn.getWorld().getName().equals(originWorld)) {
                     ++wrongWorld;
                     continue;
                  }

                  if (copiedWorld == null) {
                     copiedWorld = spawn.getWorld().getName();
                  }

                  offsets.add(new Offset(spawn.getX() - originX, spawn.getY() - originY, spawn.getZ() - originZ, spawn.getYaw(), spawn.getPitch()));
               }
            }

            if (offsets.isEmpty()) {
               if (outside > 0) {
                  player.sendMessage(chatManager.prefixedRawMessage("&cNone of &e" + arena.getId() + "&c's spawns are inside your WorldEdit copy."));
               } else if (wrongWorld > 0) {
                  player.sendMessage(chatManager.prefixedRawMessage("&cStand in the same world as those spawns, or &e//copy &cthe area first."));
               } else {
                  player.sendMessage(chatManager.prefixedRawMessage("&cNo spawn points could be copied from &e" + arena.getId() + "&c."));
               }

            } else {
               this.clipboards.put(player.getUniqueId(), new CopiedSpawns(arena.getId(), copiedWorld, originX, originY, originZ, fromClipboard, offsets));
               String label = arena.getId() + " &7(" + arena.getMode().getDisplayName() + ")";
               player.sendMessage(chatManager.prefixedRawMessage("&aCopied &e" + offsets.size() + " &aspawns from &e" + label + "&a."));
               String anchorPoint = formatPoint(originX, originY, originZ);
               if (fromClipboard && placement != null && placement.isPositionOne()) {
                  player.sendMessage(chatManager.prefixedRawMessage("&7Relative to your &e//copy &7position &e" + anchorPoint + "&7. WorldEdit pastes at pos1, so set pos1 on the destination, then &e/oitc spawns paste <arena>&7."));
               } else if (fromClipboard) {
                  player.sendMessage(chatManager.prefixedRawMessage("&7Relative to your &e//copy &7position &e" + anchorPoint + "&7. Stand where you would &e//paste&7, then &e/oitc spawns paste <arena>&7."));
               } else if (placement != null && placement.isPositionOne()) {
                  player.sendMessage(chatManager.prefixedRawMessage("&7Relative to WorldEdit pos1 &e" + anchorPoint + "&7. Set pos1 on the destination, then &e/oitc spawns paste <arena>&7."));
               } else {
                  player.sendMessage(chatManager.prefixedRawMessage("&7Relative to &e" + anchorPoint + "&7. Stand on the matching block, then &e/oitc spawns paste <arena>&7."));
               }

               if (outside > 0) {
                  player.sendMessage(chatManager.prefixedRawMessage("&7Skipped &e" + outside + " &7spawns outside the copied area."));
               }

               if (wrongWorld > 0) {
                  player.sendMessage(chatManager.prefixedRawMessage("&7Skipped &e" + wrongWorld + " &7spawns in another world."));
               }

            }
         } else {
            player.sendMessage(chatManager.prefixedRawMessage("&e" + arena.getId() + " &chas no spawn points."));
         }
      }
   }

   private void paste(Player player, String arenaId, String[] args) {
      boolean append = false;
      boolean original = false;

      for(int i = 2; i < args.length; ++i) {
         if (args[i].equalsIgnoreCase("append")) {
            append = true;
         } else {
            if (!args[i].equalsIgnoreCase("-o") && !args[i].equalsIgnoreCase("original")) {
               player.sendMessage(chatManager.prefixedRawMessage("&cUnknown option &e" + args[i] + "&c. Use &eappend &cor &e-o&c."));
               return;
            }

            original = true;
         }
      }

      CopiedSpawns copied = (CopiedSpawns)this.clipboards.get(player.getUniqueId());
      if (copied != null && !copied.offsets.isEmpty()) {
         Arena arena = arenaRegistry.getArena(arenaId);
         if (arena == null) {
            player.sendMessage(chatManager.prefixedMessage("Commands.no_arena_like_that"));
         } else if (arena.getPlayers().isEmpty() && !arena.isArenaState(ArenaState.STARTING, ArenaState.IN_GAME, ArenaState.ENDING, ArenaState.RESTARTING)) {
            boolean positionOne = false;
            World world;
            double originX;
            double originY;
            double originZ;
            if (original) {
               world = Bukkit.getWorld(copied.sourceWorld);
               originX = copied.originX;
               originY = copied.originY;
               originZ = copied.originZ;
               if (world == null) {
                  player.sendMessage(chatManager.prefixedRawMessage("&cWorld &e" + copied.sourceWorld + " &cis not loaded, so the original coordinates cannot be used."));
                  return;
               }
            } else {
               Location feet = player.getLocation();
               WorldEditAnchor.Placement placement = WorldEditAnchor.placement(player);
               world = feet.getWorld();
               if (placement != null) {
                  originX = placement.getX();
                  originY = placement.getY();
                  originZ = placement.getZ();
                  positionOne = placement.isPositionOne();
               } else {
                  originX = (double)feet.getBlockX();
                  originY = (double)feet.getBlockY();
                  originZ = (double)feet.getBlockZ();
               }
            }

            WorldEditAnchor anchor = copied.fromClipboard ? WorldEditAnchor.capture(player) : null;
            boolean rotate = false;
            if (anchor != null && anchor.isClipboard()) {
               double[] live = anchor.worldOrigin();
               rotate = Math.abs(live[0] - copied.originX) < 0.001 && Math.abs(live[1] - copied.originY) < 0.001 && Math.abs(live[2] - copied.originZ) < 0.001;
            }

            List<Location> locations = new ArrayList();
            if (append && arena.getPlayerSpawnPoints() != null) {
               for(Location existing : arena.getPlayerSpawnPoints()) {
                  if (existing != null) {
                     locations.add(existing.clone());
                  }
               }
            }

            int added = 0;

            for(Offset offset : copied.offsets) {
               double dx = offset.dx;
               double dy = offset.dy;
               double dz = offset.dz;
               float yaw = offset.yaw;
               float pitch = offset.pitch;
               if (rotate) {
                  double[] moved = anchor.transform(dx, dy, dz);
                  double[] facing = look(yaw, pitch);
                  double[] turned = anchor.transform(dx + facing[0], dy + facing[1], dz + facing[2]);
                  dx = moved[0];
                  dy = moved[1];
                  dz = moved[2];
                  float[] angles = angles(turned[0] - moved[0], turned[1] - moved[1], turned[2] - moved[2]);
                  yaw = angles[0];
                  pitch = angles[1];
               }

               Location location = new Location(world, originX + dx, originY + dy, originZ + dz, yaw, pitch);
               if (!append || !near(locations, location)) {
                  locations.add(location);
                  ++added;
               }
            }

            if (added == 0) {
               player.sendMessage(chatManager.prefixedRawMessage("&e" + arena.getId() + " &ealready has those spawn points."));
            } else {
               List<String> serialized = new ArrayList();

               for(Location location : locations) {
                  serialized.add(LocationSerializer.toString(location));
               }

               FileConfiguration config = ConfigUtils.getConfig(plugin, "arenas");
               String path = "instances." + arena.getId() + ".";
               config.set(path + "playersSpawnPoints", serialized);
               boolean wasReady = arena.isReady();
               int needed = arena.getMaximumPlayers();
               String savedMode = config.getString(path + "mode", "");
               boolean duos = arena.getMode() == ArenaMode.DUOS || ArenaMode.fromString(savedMode) == ArenaMode.DUOS || needed > ArenaMode.SOLOS.getMaximumPlayers();
               boolean enough = duos || locations.size() >= needed;
               if (wasReady && !enough) {
                  config.set(path + "ready", false);
                  arena.setReady(false);
                  arena.setArenaState(ArenaState.INACTIVE);
               }

               ConfigUtils.saveConfig(plugin, config, "arenas");
               arena.setPlayerSpawnPoints(locations);
               String label = arena.getId() + " &7(" + arena.getMode().getDisplayName() + ")";
               player.sendMessage(chatManager.prefixedRawMessage("&aPasted &e" + added + " &aspawns from &e" + copied.sourceId + " &ainto &e" + label + "&a. It now has &e" + locations.size() + "&a."));
               double shiftX = originX - copied.originX;
               double shiftY = originY - copied.originY;
               double shiftZ = originZ - copied.originZ;
               if (original) {
                  player.sendMessage(chatManager.prefixedRawMessage("&7Placed at the original coordinates, like &e//paste -o&7."));
               } else if (Math.abs(shiftX) < 0.001 && Math.abs(shiftY) < 0.001 && Math.abs(shiftZ) < 0.001) {
                  player.sendMessage(chatManager.prefixedRawMessage("&eThe paste position &6" + formatPoint(originX, originY, originZ) + " &eis the same as the copy, so the coordinates did not change."));
                  if (positionOne) {
                     player.sendMessage(chatManager.prefixedRawMessage("&7WorldEdit pastes at pos1. Set pos1 on the destination, then run paste again."));
                  } else {
                     player.sendMessage(chatManager.prefixedRawMessage("&7Stand where you would &e//paste&7, or set pos1 there and turn on &e//toggleplace&7, then run paste again."));
                  }
               } else {
                  String where = positionOne ? "WorldEdit pos1" : "the //paste position";
                  player.sendMessage(chatManager.prefixedRawMessage("&7Placed at " + where + " &e" + formatPoint(originX, originY, originZ) + "&7, shifted by &e" + formatPoint(shiftX, shiftY, shiftZ) + "&7."));
               }

               if (wasReady && !enough) {
                  player.sendMessage(chatManager.prefixedRawMessage("&e" + arena.getId() + " &eneeds &e" + needed + " &espawns, so it is no longer ready."));
               }

            }
         } else {
            player.sendMessage(chatManager.prefixedRawMessage("&cStop &e" + arena.getId() + " &cbefore changing its spawns."));
         }
      } else {
         player.sendMessage(chatManager.prefixedRawMessage("&cCopy spawns first with &e/oitc spawns copy <arena>&c."));
      }
   }

   private static String formatPoint(double x, double y, double z) {
      return formatCoord(x) + ", " + formatCoord(y) + ", " + formatCoord(z);
   }

   private static String formatCoord(double value) {
      return Math.abs(value - Math.rint(value)) < 0.001 ? Long.toString(Math.round(value)) : String.format(Locale.US, "%.3f", value);
   }

   private static boolean near(List<Location> locations, Location location) {
      for(Location existing : locations) {
         if (existing.getWorld() != null && location.getWorld() != null && existing.getWorld().equals(location.getWorld()) && existing.distanceSquared(location) < 0.05) {
            return true;
         }
      }

      return false;
   }

   private static double[] look(float yaw, float pitch) {
      double yawRad = Math.toRadians((double)yaw);
      double pitchRad = Math.toRadians((double)pitch);
      double horizontal = Math.cos(pitchRad);
      return new double[]{-Math.sin(yawRad) * horizontal, -Math.sin(pitchRad), Math.cos(yawRad) * horizontal};
   }

   private static float[] angles(double dx, double dy, double dz) {
      double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (length < 1.0E-6) {
         return new float[]{0.0F, 0.0F};
      } else {
         dx /= length;
         dy /= length;
         dz /= length;
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max((double)-1.0F, Math.min((double)1.0F, dy))));
         return new float[]{yaw, pitch};
      }
   }

   private static final class CopiedSpawns {
      private final String sourceId;
      private final String sourceWorld;
      private final double originX;
      private final double originY;
      private final double originZ;
      private final boolean fromClipboard;
      private final List<Offset> offsets;

      private CopiedSpawns(String sourceId, String sourceWorld, double originX, double originY, double originZ, boolean fromClipboard, List<Offset> offsets) {
         this.sourceId = sourceId;
         this.sourceWorld = sourceWorld;
         this.originX = originX;
         this.originY = originY;
         this.originZ = originZ;
         this.fromClipboard = fromClipboard;
         this.offsets = offsets;
      }
   }

   private static final class Offset {
      private final double dx;
      private final double dy;
      private final double dz;
      private final float yaw;
      private final float pitch;

      private Offset(double dx, double dy, double dz, float yaw, float pitch) {
         this.dx = dx;
         this.dy = dy;
         this.dz = dz;
         this.yaw = yaw;
         this.pitch = pitch;
      }
   }
}
