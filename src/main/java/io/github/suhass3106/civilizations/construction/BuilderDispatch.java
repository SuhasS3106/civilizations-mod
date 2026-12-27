package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.OpenWork;
import io.github.suhass3106.civilizations.sim.construction.SiteClaims;
import io.github.suhass3106.civilizations.sim.construction.WorkApplication;
import io.github.suhass3106.civilizations.sim.construction.WorkChooser;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class BuilderDispatch {
	private static final int OCCUPIED_HOLD_TICKS = 20;
	private static final int SEALING_HOLD_TICKS = 60;
	private static final int MAX_FINISHED_PER_TICK = 64;

	private BuilderDispatch() {
	}

	private static List<Citizen> builders(Village village) {
		return village.citizens.stream()
			.filter(Citizen::townBuilder)
			.sorted(Comparator.comparingInt(c -> c.id))
			.toList();
	}

	private static Optional<CitizenEntity> body(CivServer civ, Village village, int citizenId) {
		return civ.bodies().body(village.id, citizenId).filter(b -> b.isAlive() && !b.isRemoved());
	}

	public static boolean hasBuilderBodies(CivServer civ, Village village) {
		return builders(village).stream().anyMatch(c -> body(civ, village, c.id).isPresent());
	}

	public static boolean buildersAreAway(ServerLevel level, CivServer civ, Village village) {
		return !village.paths.isEmpty() && !level.isPositionEntityTicking(Positions.toBlockPos(village.centre))
			&& builders(village).stream().flatMap(c -> body(civ, village, c.id).stream())
				.noneMatch(body -> canAct(level, body));
	}

	public static boolean watched(ServerLevel level, CivServer civ, Village village) {
		if (civ.rushedSites().contains(village.id)) {
			return false;
		}
		Optional<Pos> site = village.backlog.isEmpty()
			? village.constructionQueue.stream().findFirst().map(job -> job.target.origin())
			: Optional.of(village.backlog.get(0).pos());
		return site.filter(pos -> isLoaded(level, pos) && WorldExecutor.nearPlayer(level, pos, civ.visibleRadius()))
			.isPresent();
	}

	public static void work(ServerLevel level, CivServer civ, Village village) {
		SiteClaims claims = civ.siteClaims().computeIfAbsent(village.id, id -> new SiteClaims());
		dropStaleClaims(level, civ, village, claims);
		claims.reached().forEach((citizenId, item) -> finish(level, civ, village, claims, citizenId, item));
		assign(level, civ, village, claims);
	}

	private static boolean canAct(ServerLevel level, CitizenEntity body) {
		return level.isPositionEntityTicking(body.blockPosition());
	}

	private static void dropStaleClaims(ServerLevel level, CivServer civ, Village village, SiteClaims claims) {
		for (int citizenId : claims.releaseMissing(village.backlog)) {
			body(civ, village, citizenId).ifPresent(CitizenEntity::clearTask);
		}
		for (int citizenId : claims.claims().keySet()) {
			Optional<CitizenEntity> body = body(civ, village, citizenId);
			if (body.flatMap(CitizenEntity::task).isEmpty()) {
				claims.release(citizenId);
			} else if (!canAct(level, body.get())) {
				body.get().clearTask();
				claims.release(citizenId);
			}
		}
		dropTasksWithoutAClaim(civ, village, claims);
	}

	private static void dropTasksWithoutAClaim(CivServer civ, Village village, SiteClaims claims) {
		for (Citizen builder : builders(village)) {
			body(civ, village, builder.id)
				.filter(body -> body.task().isPresent() && !claims.claimOf(builder.id).equals(body.task()))
				.ifPresent(body -> {
					body.clearTask();
					claims.release(builder.id);
				});
		}
	}

	private static void finish(ServerLevel level, CivServer civ, Village village, SiteClaims claims, int citizenId,
			WorkItem item) {
		body(civ, village, citizenId).ifPresent(CitizenEntity::clearTask);
		long tick = level.getGameTime();
		if (blockedByCitizens(level, item)) {
			claims.release(citizenId);
			claims.hold(item, tick + OCCUPIED_HOLD_TICKS);
			return;
		}
		if (TrapGuard.askToLeave(level, civ, village, item)) {
			claims.release(citizenId);
			claims.hold(item, tick + SEALING_HOLD_TICKS);
			return;
		}
		BlockApplier.apply(level, Optional.of(village), item, true);
		village.backlog.remove(item);
		claims.finish(citizenId);
		civ.markDirty();
	}

	private static boolean blockedByCitizens(ServerLevel level, WorkItem item) {
		BlockPos pos = Positions.toBlockPos(item.pos());
		boolean solid = BlockStrings.parse(item.targetBlock())
			.filter(state -> !state.getCollisionShape(level, pos).isEmpty())
			.isPresent();
		if (!solid) {
			return false;
		}
		List<CitizenEntity> inTheWay = level.getEntitiesOfClass(CitizenEntity.class, new AABB(pos));
		for (CitizenEntity body : inTheWay) {
			SpawnSpots.besideAtFeet(level, body.blockPosition(), body.getType(), pos).ifPresent(body::sendTo);
		}
		return !inTheWay.isEmpty();
	}

	private static void assign(ServerLevel level, CivServer civ, Village village, SiteClaims claims) {
		Optional<Integer> dismantler = dismantler(level, civ, village);
		List<CitizenEntity> idle = builders(village).stream()
			.filter(c -> dismantler.map(d -> d != c.id).orElse(true))
			.flatMap(c -> body(civ, village, c.id).stream())
			.filter(b -> b.task().isEmpty() && b.destination().isEmpty() && canAct(level, b))
			.toList();
		if (idle.isEmpty()) {
			return;
		}
		List<OpenWork.Item> open = openWork(level, village);
		int finished = 0;
		for (CitizenEntity body : idle) {
			Optional<WorkItem> choice = choose(civ, body, open, claims, level.getGameTime());
			while (choice.isPresent() && finished < MAX_FINISHED_PER_TICK && alreadyDone(level, village, choice.get())) {
				BlockApplier.apply(level, Optional.of(village), choice.get(), true);
				village.backlog.remove(choice.get());
				civ.markDirty();
				finished++;
				open = openWork(level, village);
				choice = choose(civ, body, open, claims, level.getGameTime());
			}
			choice.ifPresent(item -> {
				claims.claim(body.citizenId(), item);
				body.assign(item);
			});
		}
	}

	private static List<OpenWork.Item> openWork(ServerLevel level, Village village) {
		return OpenWork.of(village.backlog).stream().filter(item -> isLoaded(level, item.work().pos())).toList();
	}

	private static Optional<WorkItem> choose(CivServer civ, CitizenEntity body, List<OpenWork.Item> open,
			SiteClaims claims, long tick) {
		WorkChooser.Builder builder = new WorkChooser.Builder(body.citizenId(), body.getX(), body.getEyeY(),
			body.getZ(), Positions.toPos(body.blockPosition()), civ.builderEyeReach());
		return WorkChooser.choose(builder, open, claims, tick);
	}

	private static Optional<Integer> dismantler(ServerLevel level, CivServer civ, Village village) {
		List<CitizenEntity> present = builders(village).stream()
			.flatMap(c -> body(civ, village, c.id).stream())
			.toList();
		double reach = civ.builderReach();
		if (present.size() < 2 || village.scaffolding.isEmpty()) {
			return Optional.empty();
		}
		Set<Pos> retired = ScaffoldingSupport.retired(level, village, reach);
		if (retired.isEmpty() || present.stream()
				.anyMatch(b -> ScaffoldingSupport.standsAboveBuildingNear(level, village, reach, b, retired))) {
			return Optional.empty();
		}
		return Optional.of(present.get(present.size() - 1).citizenId());
	}

	private static boolean alreadyDone(ServerLevel level, Village village, WorkItem item) {
		BlockState state = level.getBlockState(Positions.toBlockPos(item.pos()));
		boolean trackedScaffolding = village.scaffolding.contains(item.pos()) && state.is(Blocks.SCAFFOLDING);
		return WorkApplication.decide(item, BlockStrings.of(state), trackedScaffolding).kind()
			== WorkApplication.Kind.SKIP;
	}

	private static boolean isLoaded(ServerLevel level, Pos pos) {
		return level.getChunkSource().getChunkNow(pos.x() >> 4, pos.z() >> 4) != null;
	}

	public static void reset(CivServer civ, Village village) {
		SiteClaims claims = civ.siteClaims().remove(village.id);
		if (claims != null) {
			claims.claims().keySet().forEach(id -> civ.bodies().body(village.id, id)
				.ifPresent(CitizenEntity::clearTask));
		}
	}
}
