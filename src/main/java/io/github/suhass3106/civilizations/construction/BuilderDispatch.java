package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ExecutionBudget.ExecutionSettings;
import io.github.suhass3106.civilizations.sim.construction.NearWork;
import io.github.suhass3106.civilizations.sim.construction.WorkApplication;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class BuilderDispatch {
	private BuilderDispatch() {
	}

	private static List<Citizen> builders(Village village) {
		return village.citizens.stream()
			.filter(Citizen::townBuilder)
			.sorted(Comparator.comparingInt(c -> c.id))
			.toList();
	}

	private static Optional<CitizenEntity> body(CivServer civ, Village village, Citizen citizen) {
		return civ.bodies().body(village.id, citizen.id).filter(b -> b.isAlive() && !b.isRemoved());
	}

	public static boolean hasBuilderBodies(CivServer civ, Village village) {
		return builders(village).stream().anyMatch(c -> body(civ, village, c).isPresent());
	}

	public static int itemsToApply(ServerLevel level, CivServer civ, Village village, long tick,
			ExecutionSettings settings) {
		NearWork work = civ.nearWork().computeIfAbsent(village.id, id -> new NearWork());
		Optional<Integer> dismantler = dismantler(level, civ, village);
		List<Integer> idle = builders(village).stream()
			.filter(c -> body(civ, village, c).filter(b -> b.task().isEmpty()).isPresent())
			.map(c -> c.id)
			.filter(id -> dismantler.map(d -> !d.equals(id)).orElse(true))
			.toList();
		Map<Integer, Integer> claims = work.assign(idle, village.backlog.size(), tick,
			index -> alreadyDone(level, village, village.backlog.get(index)));
		claims.forEach((citizenId, index) -> civ.bodies().body(village.id, citizenId)
			.ifPresent(b -> b.assign(village.backlog.get(index))));
		int grace = NearWork.graceTicks(village.backlog.size(), settings.nearCatchUpThreshold(),
			civ.builderGraceTicks(), civ.catchUpGraceTicks());
		return work.ready(tick, grace);
	}

	private static Optional<Integer> dismantler(ServerLevel level, CivServer civ, Village village) {
		List<Citizen> present = builders(village).stream()
			.filter(c -> body(civ, village, c).isPresent())
			.toList();
		double reach = civ.builderReach();
		if (present.size() < 2 || village.scaffolding.isEmpty()) {
			return Optional.empty();
		}
		Set<Pos> retired = ScaffoldingSupport.retired(level, village, reach);
		if (retired.isEmpty() || present.stream().anyMatch(c -> body(civ, village, c)
				.filter(b -> ScaffoldingSupport.standsAboveBuildingNear(level, village, reach, b, retired))
				.isPresent())) {
			return Optional.empty();
		}
		return Optional.of(present.get(present.size() - 1).id);
	}

	private static boolean alreadyDone(ServerLevel level, Village village, WorkItem item) {
		BlockPos pos = Positions.toBlockPos(item.pos());
		if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		boolean trackedScaffolding = village.scaffolding.contains(item.pos()) && state.is(Blocks.SCAFFOLDING);
		return WorkApplication.decide(item, BlockStrings.of(state), trackedScaffolding).kind()
			== WorkApplication.Kind.SKIP;
	}

	public static void applied(CivServer civ, Village village, int n) {
		NearWork work = civ.nearWork().get(village.id);
		if (work == null) {
			return;
		}
		for (int citizenId : work.applied(n)) {
			civ.bodies().body(village.id, citizenId).ifPresent(CitizenEntity::clearTask);
		}
	}

	public static void reset(CivServer civ, Village village) {
		NearWork work = civ.nearWork().remove(village.id);
		if (work == null) {
			return;
		}
		for (Citizen citizen : village.citizens) {
			civ.bodies().body(village.id, citizen.id).ifPresent(CitizenEntity::clearTask);
		}
	}
}
