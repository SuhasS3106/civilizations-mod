package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.SiteClaims;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;

public final class TrapGuard {
	public enum Outcome { CLEAR, DEFERRED, HOLD }

	private static final int MAX_CELLS = 4096;
	private static final int MARGIN = 2;
	private static final int OUTSIDE_STEP = 3;
	private static final int MAX_RISE = 48;
	private static final long WALK_OUT_TICKS = 200;
	private static final long NOT_STARTED = Long.MIN_VALUE;
	private static final double SPEED = 0.6;
	private static final Map<Village, Map<Pos, Long>> DEFERRED = new WeakHashMap<>();

	private record Box(int minX, int maxX, int minZ, int maxZ) {
		boolean contains(int x, int z) {
			return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
		}
	}

	private TrapGuard() {
	}

	public static Outcome checkHead(ServerLevel level, CivServer civ, Village village) {
		WorkItem head = village.backlog.get(0);
		Map<Pos, Long> deferred = DEFERRED.computeIfAbsent(village, v -> new HashMap<>());
		Optional<Box> box = boxFor(village, head.pos());
		List<CitizenEntity> trapped = box.map(b -> trapped(level, civ, village, head, b)).orElse(List.of());
		if (trapped.isEmpty()) {
			deferred.remove(head.pos());
			return Outcome.CLEAR;
		}
		if (!deferred.containsKey(head.pos()) && village.backlog.size() > 1) {
			village.backlog.add(village.backlog.remove(0));
			deferred.put(head.pos(), NOT_STARTED);
			return Outcome.DEFERRED;
		}
		long now = level.getGameTime();
		long since = deferred.getOrDefault(head.pos(), NOT_STARTED);
		if (since == NOT_STARTED) {
			since = now;
			deferred.put(head.pos(), now);
		}
		boolean teleport = now - since >= WALK_OUT_TICKS;
		trapped.forEach(body -> leave(level, body, box.get(), teleport));
		return Outcome.HOLD;
	}

	public static boolean traps(ServerLevel level, CivServer civ, Village village, WorkItem item) {
		return boxFor(village, item.pos()).map(b -> !trapped(level, civ, village, item, b).isEmpty()).orElse(false);
	}

	public static boolean askToLeave(ServerLevel level, CivServer civ, Village village, WorkItem item) {
		Optional<Box> box = boxFor(village, item.pos());
		List<CitizenEntity> trapped = box.map(b -> trapped(level, civ, village, item, b)).orElse(List.of());
		trapped.forEach(body -> sendOut(level, civ, village, body, box.get()));
		return !trapped.isEmpty();
	}

	public static void freeIfEnclosed(ServerLevel level, CivServer civ, Village village, CitizenEntity body) {
		boxFor(village, Positions.toPos(body.blockPosition()))
			.filter(box -> StandFinder.pathTo(body, exit(level, body, box)).isEmpty())
			.ifPresent(box -> sendOut(level, civ, village, body, box));
	}

	public static Optional<BlockPos> outsideSpot(ServerLevel level, Village village, CitizenEntity body) {
		return boxFor(village, Positions.toPos(body.blockPosition())).map(box -> exit(level, body, box));
	}

	private static void sendOut(ServerLevel level, CivServer civ, Village village, CitizenEntity body, Box box) {
		SiteClaims claims = civ.siteClaims().get(village.id);
		if (claims != null) {
			claims.release(body.citizenId());
		}
		body.clearTask();
		body.sendTo(exit(level, body, box));
	}

	private static BlockPos exit(ServerLevel level, CitizenEntity body, Box box) {
		return SpawnSpots.near(level, outside(body, box), body.getType());
	}

	private static List<CitizenEntity> trapped(ServerLevel level, CivServer civ, Village village, WorkItem item,
			Box box) {
		if (!blocks(level, item)) {
			return List.of();
		}
		BlockPos placed = Positions.toBlockPos(item.pos());
		return village.citizens.stream()
			.map(c -> civ.bodies().body(village.id, c.id))
			.flatMap(Optional::stream)
			.filter(b -> b.isAlive() && !b.isRemoved())
			.filter(b -> box.contains(b.getBlockX(), b.getBlockZ()))
			.filter(b -> sealedIn(level, feet(level, b), placed, box) && !sealedIn(level, feet(level, b), null, box))
			.toList();
	}

	private static boolean blocks(ServerLevel level, WorkItem item) {
		BlockPos pos = Positions.toBlockPos(item.pos());
		return BlockStrings.parse(item.targetBlock())
			.filter(state -> !passable(level, pos, state))
			.isPresent();
	}

	private static BlockPos feet(ServerLevel level, CitizenEntity body) {
		BlockPos feet = body.blockPosition();
		return passable(level, feet, level.getBlockState(feet)) ? feet : feet.above();
	}

	private static boolean sealedIn(ServerLevel level, BlockPos start, BlockPos solid, Box box) {
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		seen.add(start);
		open.add(start);
		while (!open.isEmpty()) {
			BlockPos cell = open.poll();
			if (!box.contains(cell.getX(), cell.getZ()) || cell.getY() - start.getY() > MAX_RISE
				|| seen.size() > MAX_CELLS) {
				return false;
			}
			for (Direction direction : Direction.values()) {
				BlockPos next = cell.relative(direction);
				if (!next.equals(solid) && level.isInsideBuildHeight(next) && !seen.contains(next)
					&& passable(level, next, level.getBlockState(next))) {
					seen.add(next);
					open.add(next);
				}
			}
		}
		return true;
	}

	public static boolean passable(ServerLevel level, BlockPos pos, BlockState state) {
		return state.getCollisionShape(level, pos).isEmpty()
			|| state.getBlock() instanceof DoorBlock
			|| state.getBlock() instanceof FenceGateBlock
			|| state.getBlock() instanceof TrapDoorBlock
			|| state.is(Blocks.SCAFFOLDING)
			|| state.is(BlockTags.CLIMBABLE);
	}

	private static Optional<Box> boxFor(Village village, Pos pos) {
		return Stream.concat(village.buildings.stream(), village.constructionQueue.stream().map(job -> job.target))
			.filter(building -> !building.footprint().isEmpty())
			.map(building -> bounds(building.footprint()))
			.filter(box -> box.contains(pos.x(), pos.z()))
			.findFirst();
	}

	private static Box bounds(Set<Pos> footprint) {
		int minX = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (Pos p : footprint) {
			minX = Math.min(minX, p.x());
			maxX = Math.max(maxX, p.x());
			minZ = Math.min(minZ, p.z());
			maxZ = Math.max(maxZ, p.z());
		}
		return new Box(minX - MARGIN, maxX + MARGIN, minZ - MARGIN, maxZ + MARGIN);
	}

	private static void leave(ServerLevel level, CitizenEntity body, Box box, boolean teleport) {
		BlockPos exit = SpawnSpots.near(level, outside(body, box), body.getType());
		if (!teleport && body.getNavigation().isInProgress()) {
			return;
		}
		Path path = teleport ? null : body.getNavigation().createPath(exit, 1);
		if (path != null && path.canReach()) {
			body.getNavigation().moveTo(path, SPEED);
			return;
		}
		level.sendParticles(ParticleTypes.POOF, body.getX(), body.getY() + 1, body.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
		body.getNavigation().stop();
		body.teleportTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
	}

	private static BlockPos outside(CitizenEntity body, Box box) {
		int x = body.getBlockX();
		int z = body.getBlockZ();
		int toWest = x - box.minX();
		int toEast = box.maxX() - x;
		int toNorth = z - box.minZ();
		int toSouth = box.maxZ() - z;
		int nearest = Math.min(Math.min(toWest, toEast), Math.min(toNorth, toSouth));
		if (nearest == toWest) {
			return new BlockPos(box.minX() - OUTSIDE_STEP, body.getBlockY(), z);
		}
		if (nearest == toEast) {
			return new BlockPos(box.maxX() + OUTSIDE_STEP, body.getBlockY(), z);
		}
		if (nearest == toNorth) {
			return new BlockPos(x, body.getBlockY(), box.minZ() - OUTSIDE_STEP);
		}
		return new BlockPos(x, body.getBlockY(), box.maxZ() + OUTSIDE_STEP);
	}
}
