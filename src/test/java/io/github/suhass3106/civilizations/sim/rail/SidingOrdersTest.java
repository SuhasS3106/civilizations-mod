package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingPlan;
import io.github.suhass3106.civilizations.sim.rail.plan.TrackWork;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.RailTraffic;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SidingOrdersTest {
	private static final RailSettings SETTINGS = RailSettings.defaults();
	private static final long NOW = 5000L;
	private static final long PLATFORM_PRICE = 60;
	private static final int CAMP = 40;
	private static final int PLATFORM = 41;
	private static final Pos LAND = new Pos(150, 0, 3);

	private final RailScene scene = new RailScene();
	private Village place;
	private int siding;

	@BeforeEach
	void setUp() {
		place = scene.state.villages.get(scene.station(0, 0, 1) - 1);
		place.buildings.add(building(CAMP, "civilizations:lumber_camp"));
		siding = SidingOrders.want(scene.state, place, place.id, gate().id(), place.building(CAMP).orElseThrow());
	}

	private static Building building(int id, String definition) {
		return new Building(id, definition, 1, new Pos(150, 64, 10), 0, Set.of(), 0, 0);
	}

	private RailNode gate() {
		return scene.gate(place.id, CardinalDir.EAST);
	}

	private RailEdge edge() {
		return scene.network.edge(siding).orElseThrow();
	}

	private void offer() {
		Vec3d start = Gate.position(gate(), 1);
		Vec3d end = start.add(new Vec3d(80, 0, 0));
		FitResult fit = new FitResult(List.of(CubicBezier3D.line(start, end)), List.of(new TrackWork(80, 0, 0, 0)),
			List.of());
		SidingOrders.offer(scene.state, siding, new SidingPlan(gate().id(), 1, fit,
			new JunctionSpec(end, CardinalDir.WEST), new Pos(130, 63, 8), 2, Set.of(LAND)), PLATFORM_PRICE, SETTINGS, NOW);
	}

	private void open() {
		offer();
		RailOrders.confirm(scene.state, siding, 1, SETTINGS, NOW);
		edge().status = EdgeStatus.ACTIVE;
		edge().builtDistance = edge().length();
	}

	@Test
	void theOfferContainsThePriceOfThePlatform() {
		offer();
		assertEquals(EdgeStatus.QUOTED, edge().status);
		assertEquals(RailOrders.cost(new TrackWork(80, 0, 0, 0), SETTINGS) + PLATFORM_PRICE, edge().cost);
		assertEquals(new Pos(130, 63, 8), scene.network.siding(siding).orElseThrow().platform());
		assertEquals("civilizations:lumber_camp", SidingOrders.campOf(scene.state, edge()));
	}

	@Test
	void theOfferDoesNotEndAndThePlayerCanPayLater() {
		offer();
		long price = edge().cost;
		long before = place.treasury.balance();
		assertInstanceOf(RailOrders.Confirmed.class,
			RailOrders.confirm(scene.state, siding, 1, SETTINGS, NOW + 1000L * SETTINGS.maxRouteLength()));
		assertEquals(before - price, place.treasury.balance());
		assertEquals(EdgeStatus.BUILDING, edge().status);
	}

	@Test
	void aRefusedOfferStaysRefusedAndFreesItsLand() {
		offer();
		RailOrders.cancel(scene.state, siding);
		assertEquals(EdgeStatus.FAILED, edge().status);
		assertTrue(scene.network.siding(siding).isPresent());
		assertFalse(RailReservations.blocked(scene.network, Set.of(LAND), place.id, RailNode.NO_STATION));
		assertTrue(Gate.freePlaces(scene.network, gate().id()).contains(1));
	}

	@Test
	void aSecondRefusalForgetsTheSidingAndTheGameSearchesAgain() {
		offer();
		RailOrders.cancel(scene.state, siding);
		RailOrders.cancel(scene.state, siding);
		assertTrue(scene.network.edge(siding).isEmpty());
		assertTrue(scene.network.sidings.isEmpty());
	}

	@Test
	void theLandOfASidingIsClosedForTheBuildingsOfItsOwnPlace() {
		offer();
		assertTrue(RailReservations.blocked(scene.network, Set.of(LAND), place.id, RailNode.NO_STATION));
	}

	@Test
	void aSidingEndsWhenItsCampIsGone() {
		offer();
		assertTrue(SidingOrders.closeLost(scene.state).isEmpty());
		place.buildings.removeIf(building -> building.id() == CAMP);
		SidingOrders.closeLost(scene.state);
		assertTrue(scene.network.edge(siding).isEmpty());
		assertTrue(scene.network.sidings.isEmpty());
	}

	@Test
	void anOpenSidingWithoutItsPlatformBecomesAbandonedTrack() {
		open();
		place.buildings.add(building(PLATFORM, Building.LOADING_PLATFORM));
		scene.network.replaceSiding(scene.network.siding(siding).orElseThrow().withPlatform(PLATFORM));
		assertTrue(SidingOrders.closeLost(scene.state).isEmpty());
		place.buildings.removeIf(building -> building.id() == PLATFORM);
		SidingOrders.closeLost(scene.state);
		assertEquals(EdgeStatus.ABANDONED, edge().status);
		assertTrue(scene.network.sidings.isEmpty());
	}

	@Test
	void nobodyCanBuyATrainForASidingAndItGetsNoMoreTracks() {
		open();
		assertInstanceOf(TrainDispatch.Refused.class, TrainDispatch.buy(scene.state, place.id, siding,
			List.of(CarKind.LOCOMOTIVE, CarKind.WAGON)));
		assertFalse(RailTraffic.hasRoom(scene.network, edge()));
		assertFalse(RailOrders.canGrow(scene.network, edge()));
	}
}
