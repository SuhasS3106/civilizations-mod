package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.military.BodySides;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;

public final class DoorwayTraffic {
	private static final int LOOKAHEAD_NODES = 4;
	private static final int MAX_RUN = 8;
	private static final int HOLD_TICKS = 40;
	private static final double MAX_FLOOR_COVER = 0.125;
	private static final double CLEAR_DISTANCE_SQR = 1.5 * 1.5;
	private static final Map<Level, Map<BlockPos, Hold>> HOLDS = new WeakHashMap<>();
	private static final Map<CitizenEntity, BlockPos> YIELDS = new WeakHashMap<>();

	public record Chokepoint(BlockPos key, Set<BlockPos> run, Direction travel) {
	}

	public record Yield(BlockPos key, Set<BlockPos> run, CitizenEntity holder) {
	}

	private record Hold(CitizenEntity owner, Direction travel, Set<BlockPos> run, long lastSeen) {
	}

	private DoorwayTraffic() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
	}

	public static void clear() {
		HOLDS.clear();
		YIELDS.clear();
	}

	public static void update(CitizenEntity body) {
		Level level = body.level();
		long now = level.getGameTime();
		Map<BlockPos, Hold> holds = HOLDS.computeIfAbsent(level, l -> new HashMap<>());
		holds.values().removeIf(h -> now - h.lastSeen() > HOLD_TICKS || !h.owner().isAlive());
		Optional<Chokepoint> ahead = upcoming(body);
		holds.entrySet().removeIf(e -> e.getValue().owner() == body
			&& ahead.map(c -> !c.key().equals(e.getKey())).orElse(true)
			&& clearOf(body, e.getValue().run()));
		holds.replaceAll((key, h) -> h.owner() == body ? new Hold(body, h.travel(), h.run(), now) : h);
		ahead.ifPresent(c -> claim(holds, body, c, now));
	}

	public static Optional<Yield> mustYield(CitizenEntity body) {
		BlockPos key = YIELDS.get(body);
		if (key == null) {
			return Optional.empty();
		}
		Hold hold = HOLDS.getOrDefault(body.level(), Map.of()).get(key);
		if (hold == null || hold.owner() == body || !hold.owner().isAlive() || areEnemies(hold.owner(), body)) {
			YIELDS.remove(body);
			return Optional.empty();
		}
		return Optional.of(new Yield(key, hold.run(), hold.owner()));
	}

	public static void forgetYield(CitizenEntity body) {
		YIELDS.remove(body);
	}

	private static void claim(Map<BlockPos, Hold> holds, CitizenEntity body, Chokepoint choke, long now) {
		Hold hold = holds.get(choke.key());
		if (hold == null || hold.owner() == body || areEnemies(hold.owner(), body)) {
			holds.put(choke.key(), new Hold(body, choke.travel(), choke.run(), now));
			YIELDS.remove(body);
		} else if (hold.travel() != choke.travel()) {
			YIELDS.put(body, choke.key());
		}
	}

	private static boolean areEnemies(CitizenEntity one, CitizenEntity other) {
		return one.villageId() != other.villageId() && one.level() instanceof ServerLevel level
			&& BodySides.enemies(CivServer.get(level.getServer()).state(), one, other);
	}

	private static boolean clearOf(CitizenEntity body, Set<BlockPos> run) {
		for (BlockPos pos : run) {
			double dx = body.getX() - (pos.getX() + 0.5);
			double dz = body.getZ() - (pos.getZ() + 0.5);
			if (dx * dx + dz * dz <= CLEAR_DISTANCE_SQR) {
				return false;
			}
		}
		return true;
	}

	public static Optional<Chokepoint> upcoming(CitizenEntity body) {
		Path path = body.getNavigation().getPath();
		if (path == null || path.isDone()) {
			return Optional.empty();
		}
		int from = Math.max(0, path.getNextNodeIndex() - 1);
		int to = Math.min(path.getNodeCount() - 1, path.getNextNodeIndex() + LOOKAHEAD_NODES);
		for (int i = from; i <= to; i++) {
			Optional<Direction> travel = travelAt(body, path, i);
			if (travel.isPresent() && isChoke(body.level(), path.getNode(i).asBlockPos(), travel.get())) {
				Set<BlockPos> run = runFrom(body, path, i);
				BlockPos key = run.stream().min(Comparator.naturalOrder()).orElseThrow();
				return Optional.of(new Chokepoint(key, run, travel.get()));
			}
		}
		return Optional.empty();
	}

	private static Set<BlockPos> runFrom(CitizenEntity body, Path path, int start) {
		Set<BlockPos> run = new LinkedHashSet<>();
		for (int i = start; i < path.getNodeCount() && run.size() < MAX_RUN; i++) {
			Optional<Direction> travel = travelAt(body, path, i);
			BlockPos pos = path.getNode(i).asBlockPos();
			if (travel.isEmpty() || !isChoke(body.level(), pos, travel.get())) {
				break;
			}
			run.add(pos);
		}
		return run;
	}

	private static Optional<Direction> travelAt(CitizenEntity body, Path path, int index) {
		BlockPos here = path.getNode(index).asBlockPos();
		BlockPos before = index > 0 ? path.getNode(index - 1).asBlockPos() : body.blockPosition();
		BlockPos after = index + 1 < path.getNodeCount() ? path.getNode(index + 1).asBlockPos() : here;
		int dx = after.getX() - before.getX();
		int dz = after.getZ() - before.getZ();
		if (dx == 0 && dz == 0) {
			return Optional.empty();
		}
		if (Math.abs(dx) >= Math.abs(dz)) {
			return Optional.of(dx > 0 ? Direction.EAST : Direction.WEST);
		}
		return Optional.of(dz > 0 ? Direction.SOUTH : Direction.NORTH);
	}

	private static boolean isChoke(Level level, BlockPos pos, Direction travel) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FenceGateBlock) {
			return true;
		}
		return blocked(level, pos.relative(travel.getClockWise()))
			&& blocked(level, pos.relative(travel.getCounterClockWise()));
	}

	private static boolean blocked(Level level, BlockPos pos) {
		return !hasRoomToStand(level, pos);
	}

	public static boolean hasRoomToStand(Level level, BlockPos feet) {
		return level.getBlockState(feet).getCollisionShape(level, feet).max(Direction.Axis.Y) <= MAX_FLOOR_COVER
			&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
	}
}
