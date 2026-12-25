package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.construction.WorldExecutor;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.NearWork;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;

public final class RailBuilderDispatch {
	private RailBuilderDispatch() {
	}

	public static void tick(ServerLevel level, CivServer civ, BiConsumer<Bucket, WorkItem> apply,
			Consumer<Bucket> completed) {
		List<RailEdge> edges = civ.state().rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status == EdgeStatus.BUILDING)
			.sorted(Comparator.comparingInt(e -> e.id))
			.toList();
		Set<Integer> buildingIds = new HashSet<>();
		edges.forEach(e -> buildingIds.add(e.id));
		releaseStale(civ, buildingIds);
		for (RailEdge edge : edges) {
			Optional<Village> village = Villages.byId(civ.state(), edge.ownerVillageId);
			Optional<Bucket> frontier = civ.railWorkQueue().first(edge.id);
			List<Citizen> builders = village.map(v -> builders(v, edge)).orElse(List.of());
			boolean near = frontier.filter(b -> !b.items().isEmpty())
				.filter(b -> WorldExecutor.nearPlayer(level, b.items().peek().pos(), civ.visibleRadius()))
				.isPresent();
			boolean bodies = builders.stream().anyMatch(c -> body(civ, edge.ownerVillageId, c).isPresent());
			if (!near || !bodies) {
				reset(civ, edge, builders);
				continue;
			}
			civ.railWorkQueue().hold(edge.id, true);
			work(level, civ, edge, frontier.get(), builders, apply, completed);
		}
	}

	public static void reached(CivServer civ, CitizenEntity body) {
		body.village().stream().flatMap(village -> village.citizens.stream())
			.filter(citizen -> citizen.id == body.citizenId() && citizen.railBuilder())
			.flatMap(citizen -> Optional.ofNullable(civ.railNearWork().get(citizen.railEdgeId)).stream())
			.forEach(work -> work.reached(body.citizenId()));
	}

	private static void work(ServerLevel level, CivServer civ, RailEdge edge, Bucket bucket, List<Citizen> builders,
			BiConsumer<Bucket, WorkItem> apply, Consumer<Bucket> completed) {
		NearWork work = civ.railNearWork().computeIfAbsent(edge.id, id -> new NearWork());
		long tick = level.getGameTime();
		List<WorkItem> items = new ArrayList<>(bucket.items());
		List<Integer> idle = builders.stream()
			.filter(c -> body(civ, edge.ownerVillageId, c).filter(b -> b.task().isEmpty()).isPresent())
			.map(c -> c.id)
			.toList();
		Map<Integer, Integer> claims = work.assign(idle, items.size(), tick, index -> false);
		claims.forEach((citizenId, index) -> civ.bodies().body(edge.ownerVillageId, citizenId)
			.ifPresent(b -> b.assign(items.get(index))));
		int grace = NearWork.graceTicks(items.size(), civ.executionSettings().nearCatchUpThreshold(),
			civ.builderGraceTicks(), civ.catchUpGraceTicks());
		int applied = civ.railWorkQueue().applyFront(bucket, work.ready(tick, grace), apply, completed);
		for (int citizenId : work.applied(applied)) {
			civ.bodies().body(edge.ownerVillageId, citizenId).ifPresent(CitizenEntity::clearTask);
		}
		if (bucket.items().isEmpty()) {
			civ.railNearWork().remove(edge.id);
		}
	}

	private static void releaseStale(CivServer civ, Set<Integer> buildingIds) {
		Set<Integer> stale = new HashSet<>(civ.railWorkQueue().heldEdges());
		stale.addAll(civ.railNearWork().keySet());
		stale.removeAll(buildingIds);
		for (int edgeId : stale) {
			Optional<RailEdge> edge = RailConstructionService.find(civ.state().rail, edgeId);
			if (edge.isPresent()) {
				List<Citizen> builders = Villages.byId(civ.state(), edge.get().ownerVillageId)
					.map(v -> builders(v, edge.get()))
					.orElse(List.of());
				reset(civ, edge.get(), builders);
			} else {
				civ.railWorkQueue().hold(edgeId, false);
				civ.railNearWork().remove(edgeId);
			}
		}
	}

	private static void reset(CivServer civ, RailEdge edge, List<Citizen> builders) {
		civ.railWorkQueue().hold(edge.id, false);
		if (civ.railNearWork().remove(edge.id) != null) {
			builders.forEach(c -> civ.bodies().body(edge.ownerVillageId, c.id).ifPresent(CitizenEntity::clearTask));
		}
	}

	private static List<Citizen> builders(Village village, RailEdge edge) {
		return village.citizens.stream()
			.filter(c -> c.railBuilder() && c.railEdgeId == edge.id)
			.sorted(Comparator.comparingInt(c -> c.id))
			.toList();
	}

	private static Optional<CitizenEntity> body(CivServer civ, int villageId, Citizen citizen) {
		return civ.bodies().body(villageId, citizen.id).filter(b -> b.isAlive() && !b.isRemoved());
	}
}
