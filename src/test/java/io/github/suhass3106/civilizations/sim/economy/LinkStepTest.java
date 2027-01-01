package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LinkStepTest {
	private static final long DAY = Time.DAY;
	private static final String WOOD = Goods.WOOD;
	private static final String ORE = Goods.ORE;

	private static final class Fixture {
		final CivWorldState state = new CivWorldState();
		final Village parent = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		final Village camp = new Village(2, "Camp", new Pos(900, 64, 0), 5L);

		Fixture() {
			parent.stockpile.setCapacity(256);
			camp.kind = VillageKind.OUTPOST;
			camp.parentId = parent.id;
			state.villages.add(parent);
			state.villages.add(camp);
		}

		Link road(int length) {
			Link link = new Link(camp.id, parent.id, LinkKind.ROAD, LinkState.WORKING, length);
			state.links.add(link);
			return link;
		}

		void day(long n) {
			LinkStep.run(state, (n - 1) * DAY, n * DAY);
		}

		long total() {
			long inFlight = state.links.stream()
				.flatMap(l -> l.shipments.stream())
				.mapToLong(Link.Shipment::amount)
				.sum();
			return camp.stockpile.count(WOOD) + camp.stockpile.count(ORE)
				+ parent.stockpile.count(WOOD) + parent.stockpile.count(ORE) + inFlight;
		}
	}

	@Test
	void roadMovesGoodsAfterTheTravelTime() {
		Fixture f = new Fixture();
		f.road(100);
		f.camp.stockpile.add(WOOD, 50);
		f.day(1);
		assertEquals(0, f.parent.stockpile.count(WOOD));
		LinkStep.run(f.state, DAY, DAY + 999);
		assertEquals(0, f.parent.stockpile.count(WOOD));
		LinkStep.run(f.state, DAY + 999, DAY + 1000);
		assertEquals(50, f.parent.stockpile.count(WOOD));
	}

	private static long oreAtHome(boolean ruledByAPlayer) {
		Fixture f = new Fixture();
		Kingdom kingdom = new Kingdom(1);
		kingdom.villageIds.add(f.parent.id);
		if (ruledByAPlayer) {
			kingdom.rulers.add(new PlayerRef(new UUID(1, 2)));
		}
		f.state.kingdoms.add(kingdom);
		f.road(100);
		f.camp.stockpile.setCapacity(1000);
		f.camp.stockpile.add(ORE, 1000);
		for (long day = 1; day <= 10; day++) {
			f.day(day);
		}
		return f.parent.stockpile.count(ORE);
	}

	@Test
	void campFillsOnlyAPartOfTheStorageOfAnNpcKing() {
		assertEquals(100, oreAtHome(false));
		assertEquals(256, oreAtHome(true));
	}

	@Test
	void longerRoadMovesLess() {
		Fixture shortRoad = new Fixture();
		shortRoad.road(1000);
		shortRoad.camp.stockpile.add(WOOD, 1000);
		shortRoad.day(1);
		Fixture longRoad = new Fixture();
		longRoad.road(3000);
		longRoad.camp.stockpile.add(WOOD, 1000);
		longRoad.day(1);
		assertEquals(LinkStep.unitsPerDay(1000), shortRoad.state.links.get(0).shipments.get(0).amount());
		assertEquals(16, longRoad.state.links.get(0).shipments.get(0).amount());
	}

	@Test
	void brokenRoadStopsTheLink() {
		Fixture f = new Fixture();
		Link link = f.road(100);
		link.state = LinkState.BROKEN;
		f.camp.stockpile.add(WOOD, 50);
		f.day(1);
		assertTrue(link.shipments.isEmpty());
		assertEquals(50, f.camp.stockpile.count(WOOD));
	}

	@Test
	void repairedRoadWorksAgain() {
		Fixture f = new Fixture();
		Link link = f.road(100);
		link.state = LinkState.BROKEN;
		f.camp.stockpile.add(WOOD, 50);
		f.day(1);
		link.state = LinkState.WORKING;
		f.day(2);
		assertEquals(1, link.shipments.size());
	}

	@Test
	void fullWarehouseKeepsGoodsAtTheCamp() {
		Fixture f = new Fixture();
		Link link = f.road(100);
		f.parent.stockpile.setCapacity(10);
		f.parent.stockpile.add(ORE, 10);
		f.camp.stockpile.add(WOOD, 100);
		f.day(1);
		assertTrue(link.shipments.isEmpty());
		assertEquals(100, f.camp.stockpile.count(WOOD));
	}

	@Test
	void aRailLinkSendsNothingAndDoesNotStopTheRoad() {
		Fixture f = new Fixture();
		Link road = f.road(100);
		Link rail = new Link(f.camp.id, f.parent.id, LinkKind.RAIL, LinkState.WORKING, 100);
		f.state.links.add(rail);
		f.camp.stockpile.add(WOOD, 50);
		f.day(1);
		assertEquals(1, road.shipments.size());
		assertTrue(rail.shipments.isEmpty());
	}

	@Test
	void nothingIsLostInTenDays() {
		Fixture f = new Fixture();
		f.road(100);
		f.camp.stockpile.add(WOOD, 500);
		f.camp.stockpile.add(ORE, 200);
		long before = f.total();
		for (long day = 1; day <= 10; day++) {
			f.day(day);
		}
		assertEquals(before, f.total());
	}
}
