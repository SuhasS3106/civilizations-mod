package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OutpostLinksTest {
	private final RailScene scene = new RailScene();
	private int town;
	private int middle;
	private int mine;
	private RailEdge first;
	private RailEdge second;

	@BeforeEach
	void aTownAMiddleStationAndAMine() {
		town = scene.station(0, 0, 2);
		middle = scene.station(1000, 0, 2);
		mine = scene.station(2000, 0, 2);
		Village outpost = village(mine);
		outpost.kind = VillageKind.OUTPOST;
		outpost.parentId = town;
		outpost.districtKey = "r:0:0:1";
		first = scene.line(town, middle);
		second = scene.line(middle, mine);
	}

	private Village village(int id) {
		return Villages.byId(scene.state, id).orElseThrow();
	}

	private long railLinks() {
		OutpostLinks.refresh(scene.state);
		return scene.state.links.stream().filter(link -> link.kind == LinkKind.RAIL).count();
	}

	private long sentByRoad(long day) {
		Link road = scene.state.links.stream().filter(link -> link.kind == LinkKind.ROAD).findFirst().orElseThrow();
		road.shipments.clear();
		village(mine).stockpile.add(Goods.COAL, 10);
		LinkStep.run(scene.state, (day - 1) * Time.DAY, day * Time.DAY);
		return road.shipments.stream().mapToLong(Link.Shipment::amount).sum();
	}

	@Test
	void onlyNeighboursWithAnOpenLineHaveARailLink() {
		assertEquals(2, railLinks());
		assertEquals(2, railLinks());
		Link toTheMine = scene.state.links.getLast();
		assertEquals(List.of(mine, middle), List.of(toTheMine.fromVillageId, toTheMine.toVillageId));
		scene.line(town, CardinalDir.WEST, middle, CardinalDir.EAST);
		assertEquals(2, railLinks());
		second.status = EdgeStatus.BLOCKED;
		assertEquals(1, railLinks());
	}

	@Test
	void aStationThatIsGoneHasNoRailLink() {
		scene.network.replaceNode(scene.gate(mine, CardinalDir.WEST).withoutStation());
		assertEquals(1, railLinks());
	}

	@Test
	void theRoadStopsWhileATrainHasBothStops() {
		scene.state.links.add(new Link(mine, town, LinkKind.ROAD, LinkState.WORKING, 100));
		assertTrue(sentByRoad(1) > 0);
		TrainState train = scene.train(town, first);
		assertFalse(OutpostLinks.trainsCarry(scene.state, mine, town));
		train.service = Service.from(town, List.of(town, middle, mine));
		assertTrue(OutpostLinks.trainsCarry(scene.state, mine, town));
		assertEquals(0, sentByRoad(2));

		second.status = EdgeStatus.BLOCKED;
		assertTrue(sentByRoad(3) > 0);
		second.status = EdgeStatus.ACTIVE;
		assertEquals(0, sentByRoad(4));
		scene.network.trains.clear();
		assertTrue(sentByRoad(5) > 0);
	}
}
