package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainSections;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.sim.rail.train.Trains;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BranchSiteTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final RailSettings SETTINGS = RailSettings.defaults();
	private static final long TICKS = 30_000;

	private final RailScene scene = new RailScene();
	private final int west = scene.station(0, 0, 1);
	private final int east = scene.station(1800, 0, 1);
	private final int north = scene.station(600, -500, 1);
	private final RailEdge old = scene.line(west, east);

	private RailEdge order() {
		RailEdge order = new RailEdge(scene.network.newId(), EdgeKind.MAIN, scene.gate(north, CardinalDir.EAST).id(),
			scene.gate(east, CardinalDir.WEST).id(), List.of());
		order.ownerVillageId = north;
		order.toPlace = 2;
		scene.network.edges.add(order);
		return order;
	}

	private List<BranchSite> sites(RailEdge order, Set<Integer> owners) {
		return BranchSite.of(scene.network, order, owners);
	}

	private LineBrief direct(RailEdge order) {
		return new LineBrief(Gate.place(scene.gate(north, CardinalDir.EAST), order.fromPlace),
			Gate.place(scene.gate(east, CardinalDir.WEST), order.toPlace), FakeTerrain.flat(), Set.of(), 16, 1, 1,
			LineCrossings.of(scene.network, order.id));
	}

	private static double cost(FitResult fit) {
		return RailOrders.cost(fit.work().getFirst(), SETTINGS);
	}

	private FitResult branch(RailEdge order) {
		return sites(order, Set.of(west, north)).getFirst().cheapest(direct(order), LIMITS, BranchSiteTest::cost)
			.orElseThrow();
	}

	private RailEdge builtBranch() {
		RailEdge order = order();
		RailOrders.planned(scene.state, order.id, branch(order), SETTINGS, 0);
		assertInstanceOf(RailOrders.Confirmed.class, RailOrders.confirm(scene.state, order.id, 1, SETTINGS, 0));
		RailEdge built = scene.network.edge(order.id).orElseThrow();
		built.status = EdgeStatus.ACTIVE;
		built.builtDistance = built.length();
		Gate.layPlaces(scene.network);
		return built;
	}

	@Test
	void onlyTheLineOfAnAllowedOwnerIsASite() {
		RailEdge order = order();
		assertEquals(1, sites(order, Set.of(west)).size());
		assertTrue(sites(order, Set.of(north)).isEmpty());
	}

	@Test
	void aBranchCostsLessThanItsOwnLineAndPaysOnlyTheNewPart() {
		RailEdge order = order();
		FitResult branch = branch(order);
		FitResult own = LineSurvey.survey(direct(order), LIMITS, BranchSiteTest::cost).fitIfAny().orElseThrow();
		assertTrue(cost(branch) < cost(own), cost(branch) + " and " + cost(own));
		assertEquals(branch.branch().orElseThrow().sharedFrom(), branch.work().getFirst().length(), 2);
	}

	@Test
	void theBranchEndsAtTheStationOnTheOldTrack() {
		FitResult branch = branch(order());
		Vec3d end = branch.segments().getLast().p3();
		assertEquals(0, end.subtract(old.spline().sampleAt(old.length())).length(), 0.1);
		for (int joint = 1; joint < branch.segments().size(); joint++) {
			Vec3d gap = branch.segments().get(joint).p0().subtract(branch.segments().get(joint - 1).p3());
			assertEquals(0, gap.length(), 0.1, "joint " + joint);
		}
	}

	@Test
	void anUpgradeOfTheOldLineMakesThePlanUnsafe() {
		RailEdge order = order();
		BranchSite site = sites(order, Set.of(west)).getFirst();
		FitResult fit = site.cheapest(direct(order), LIMITS, BranchSiteTest::cost).orElseThrow();
		assertTrue(site.isStillSafe(scene.network, order.id, fit));
		old.laying = 1;
		assertFalse(site.isStillSafe(scene.network, order.id, fit));
	}

	@Test
	void theSharedTrackIsOneCrossingAndIsNotBuiltAgain() {
		RailEdge branch = builtBranch();
		assertTrue(branch.isABranch());
		assertEquals(1, scene.network.crossingsOn(branch.id).size());
		assertTrue(branch.lengthToBuild() < branch.length() - 100);
		assertFalse(RailOrders.canGrow(scene.network, branch));
	}

	@Test
	void trainsOfBothLinesReachTheStationAndNeverShareTheTrack() {
		RailEdge branch = builtBranch();
		List<TrainState> trains = List.of(scene.train(west, old), scene.train(north, branch));
		Set<Integer> arrived = new HashSet<>();
		for (long tick = 0; tick < TICKS; tick++) {
			Trains.advance(scene.state, tick, tick + 1, SimConfig.defaults(), SETTINGS);
			for (TrainState train : trains) {
				if (train.route.isEmpty() && scene.network.villageOf(train.atNode) == east) {
					arrived.add(train.id);
				}
				if (!train.route.isEmpty()) {
					assertTrue(TrainSections.holdsItsBody(scene.network, train,
						TrainDispatch.chain(scene.network, train.route).orElseThrow()), "train " + train.id + " at " + tick);
				}
			}
		}
		assertEquals(2, arrived.size(), "trains that reached the station: " + arrived);
	}
}
