package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.Ordered;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import io.github.suhass3106.civilizations.sim.rail.plan.TrackWork;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class DealScene {
	public static final RailSettings SETTINGS = RailSettings.defaults();
	public static final long COINS = 100_000;

	public final RailScene rails = new RailScene();
	public final CivWorldState state = rails.state;
	public final int own;
	public final int theirs;
	public final Kingdom us;
	public final Kingdom them;

	public DealScene() {
		own = rails.station(0, 0, 1);
		theirs = rails.station(1000, 0, 1);
		us = kingdom(1, own);
		them = kingdom(2, theirs);
		ruled(us, 1);
		ruled(them, 2);
	}

	public Kingdom kingdom(int id, int village) {
		Kingdom kingdom = new Kingdom(id);
		kingdom.villageIds.add(village);
		kingdom.capitalId = village;
		state.kingdoms.add(kingdom);
		return kingdom;
	}

	public static void ruled(Kingdom kingdom, int player) {
		kingdom.rulers.add(new PlayerRef(new UUID(0, player)));
	}

	public Village village(int id) {
		return state.villages.get(id - 1);
	}

	public long coins(int village) {
		return village(village).treasury.balance();
	}

	public RailDeal propose() {
		Ordered ordered = assertInstanceOf(Ordered.class, RailDeals.propose(state, own, theirs, false));
		return state.rail.dealOn(ordered.edgeId()).orElseThrow();
	}

	public RailEdge route(RailDeal deal, Set<Integer> crossed) {
		RailEdge edge = state.rail.edge(deal.edgeId).orElseThrow();
		Vec3d from = state.rail.node(edge.fromNode).orElseThrow().position();
		Vec3d to = state.rail.node(edge.toNode).orElseThrow().position();
		CubicBezier3D line = CubicBezier3D.line(from, to);
		RailOrders.planned(state, edge.id,
			new FitResult(List.of(line), List.of(new TrackWork(from.subtract(to).length(), 0, 0, 0)), List.of()),
			SETTINGS, state.lastTick);
		RailDeals.routed(state, edge.id, crossed);
		return state.rail.edge(deal.edgeId).orElseThrow();
	}

	public RailEdge agreed() {
		RailDeal deal = propose();
		RailEdge edge = route(deal, Set.of());
		RailDeals.accept(state, deal.id, them.id, SETTINGS);
		return edge;
	}

	public RailEdge open() {
		RailEdge edge = agreed();
		edge.status = EdgeStatus.ACTIVE;
		edge.builtDistance = edge.length();
		RailDeals.step(state, SETTINGS, state.lastTick);
		return edge;
	}

	public void war() {
		Wars.declare(state, us, them, "test", state.lastTick);
	}

	public void step() {
		RailDeals.step(state, SETTINGS, state.lastTick);
	}

	public RailDeal deal(RailEdge edge) {
		return state.rail.dealOn(edge.id).orElseThrow();
	}
}
