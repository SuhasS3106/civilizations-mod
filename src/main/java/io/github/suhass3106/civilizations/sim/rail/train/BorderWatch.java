package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

final class BorderWatch {
	private record Stretch(double start, double end, boolean enemy) {
	}

	private record Ahead(boolean isInEnemyLand, double border) {
	}

	private BorderWatch() {
	}

	static void watch(CivWorldState state, TrainState train, RailSettings settings, long tick) {
		Optional<Kingdom> own = Kingdoms.of(state, train.villageId);
		if (own.isEmpty() || train.troops.isPresent()) {
			return;
		}
		Set<Integer> enemies = enemies(state, own.get());
		boolean isDocked = train.phase == TrainPhase.DOCKED && train.route.isEmpty();
		int station = state.rail.villageOf(train.atNode);
		if (enemies.isEmpty() || isDocked && isOf(state, station, own.get().id)) {
			train.homeBy = TrainState.NOT_EXPELLED;
			return;
		}
		if (isDocked) {
			if (isHeldBy(state, station, enemies)) {
				expel(state, train, own.get(), station, settings, tick);
			}
			return;
		}
		Optional<RouteChain> chain = TrainDispatch.chain(state.rail, train.route);
		if (chain.isEmpty()) {
			return;
		}
		Ahead ahead = ahead(state, train, chain.get(), enemies);
		int end = RailTraffic.track(state.rail, train).map(near -> state.rail.villageOf(near.fromNode))
			.orElse(RailEdge.NONE);
		if (ahead.isInEnemyLand()) {
			expel(state, train, own.get(), holder(state, train, chain.get()), settings, tick);
		}
		if (Double.isFinite(ahead.border()) || ahead.isInEnemyLand() && isHeldBy(state, end, enemies)) {
			headHome(state, train, own.get());
			TrainRecovery.turnBack(state.rail, train);
		}
	}

	static double limit(CivWorldState state, TrainState train, RouteChain chain) {
		return Kingdoms.of(state, train.villageId).filter(own -> train.troops.isEmpty())
			.map(own -> ahead(state, train, chain, enemies(state, own)).border()).orElse(Double.POSITIVE_INFINITY);
	}

	private static Set<Integer> enemies(CivWorldState state, Kingdom own) {
		return state.kingdoms.stream().map(kingdom -> kingdom.id).filter(id -> Wars.atWar(state, own.id, id))
			.collect(Collectors.toSet());
	}

	private static boolean isOf(CivWorldState state, int villageId, int kingdomId) {
		return isHeldBy(state, villageId, Set.of(kingdomId));
	}

	private static boolean isHeldBy(CivWorldState state, int villageId, Set<Integer> kingdoms) {
		return Kingdoms.of(state, villageId).filter(owner -> kingdoms.contains(owner.id)).isPresent();
	}

	private static Ahead ahead(CivWorldState state, TrainState train, RouteChain chain, Set<Integer> enemies) {
		double front = train.distance;
		boolean isInEnemyLand = false;
		boolean isAfterEnemyLand = false;
		for (Stretch stretch : enemies.isEmpty() ? List.<Stretch>of() : stretches(state, train, chain, enemies)) {
			if (stretch.end() <= front) {
				isAfterEnemyLand = stretch.enemy();
				continue;
			}
			if (stretch.start() <= front) {
				isInEnemyLand = stretch.enemy();
			} else if (stretch.enemy() && !isAfterEnemyLand) {
				return new Ahead(isInEnemyLand, Math.max(front, stretch.start() - RailMaintenance.GAP_RADIUS));
			}
			isAfterEnemyLand = stretch.enemy();
		}
		return new Ahead(isInEnemyLand, Double.POSITIVE_INFINITY);
	}

	private static List<Stretch> stretches(CivWorldState state, TrainState train, RouteChain chain,
			Set<Integer> enemies) {
		List<Stretch> stretches = new ArrayList<>();
		for (int p = 0; p < train.route.size(); p++) {
			DirectedEdge part = train.route.get(p);
			Optional<RailEdge> line = state.rail.edge(part.edgeId())
				.filter(edge -> edge.kind == EdgeKind.MAIN && edge.landOwners.size() == edge.chunkIndex.size());
			if (line.isEmpty()) {
				continue;
			}
			RailEdge edge = line.get();
			double offset = chain.startOf(p);
			for (int i = 0; i < edge.chunkIndex.size(); i++) {
				int index = part.reversed() ? edge.chunkIndex.size() - 1 - i : i;
				ChunkSpan span = edge.chunkIndex.get(index);
				double start = offset + (part.reversed() ? edge.length() - span.sMax() : span.sMin());
				double end = offset + (part.reversed() ? edge.length() - span.sMin() : span.sMax());
				stretches.add(new Stretch(start, end, enemies.contains(edge.landOwners.get(index))));
			}
		}
		return stretches;
	}

	private static int holder(CivWorldState state, TrainState train, RouteChain chain) {
		DirectedEdge part = train.route.get(chain.partAt(train.distance));
		RailEdge edge = state.rail.edge(part.edgeId()).orElseThrow();
		double along = train.distance - chain.startOf(chain.partAt(train.distance));
		double s = part.reversed() ? edge.length() - along : along;
		for (int i = 0; i < edge.landOwners.size(); i++) {
			if (s <= edge.chunkIndex.get(i).sMax()) {
				return Kingdoms.byId(state, edge.landOwners.get(i)).map(kingdom -> kingdom.capitalId)
					.orElse(RailEdge.NONE);
			}
		}
		return RailEdge.NONE;
	}

	private static void expel(CivWorldState state, TrainState train, Kingdom own, int captor, RailSettings settings,
			long tick) {
		if (train.homeBy == TrainState.NOT_EXPELLED) {
			train.homeBy = tick + settings.deals().homeDays() * Time.DAY;
			headHome(state, train, own);
		} else if (tick >= train.homeBy) {
			Villages.byId(state, captor).ifPresent(village -> {
				Villages.byId(state, train.villageId).ifPresent(home -> home.log("The enemy took a train"));
				village.log("A train of the enemy is ours now");
				train.villageId = village.id;
				train.service = new Service(List.of(village.id), 0);
				train.orders.clear();
				train.homeBy = TrainState.NOT_EXPELLED;
			});
		}
	}

	private static void headHome(CivWorldState state, TrainState train, Kingdom own) {
		for (int i = 0; i < train.service.stops().size() && !isOf(state, train.service.nextStop(), own.id); i++) {
			train.service = train.service.advance();
		}
		if (!isOf(state, train.service.nextStop(), own.id)) {
			train.service = new Service(List.of(train.villageId), 0);
		}
	}
}
