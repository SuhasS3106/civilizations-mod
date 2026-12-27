package io.github.suhass3106.civilizations.sim.military.march;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.craft.CraftLife;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute.Cell;
import io.github.suhass3106.civilizations.sim.military.craft.TestSea;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.March.Way;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SeaMarchTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String COG = "civilizations:cog";
	private static final int DEPTH = 2;
	private static final int CLOSED = 3000;
	private static final int STEP = 20;
	private static final int MOST_STEPS = 2000;
	private static final MarchCosts COSTS = new MarchCosts(Set.of());
	private static final TestSea TWO_COASTS = new TestSea((x, z) -> x > 96 && x < 800 ? 40 : 70);
	private static final Vec3d START = new Vec3d(8, 71, 8);
	private static final Vec3d SHIP = new Vec3d(120, 63, 8);
	private static final Vec3d TARGET = new Vec3d(900, 71, 8);

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 60);
	private final Army army;

	SeaMarchTest() {
		scene.squad(arden, 12);
		army = state.military.armies.getFirst();
		placeTheArmy();
	}

	private void placeTheArmy() {
		army.squads.forEach(squad -> squad.members.forEach(soldier -> soldier.position = START));
	}

	private void sailors(int count) {
		Squad crew = scene.squad(arden, count);
		state.military.armies.remove(state.military.armies.getLast());
		crew.unitId = COG;
		crew.members.forEach(soldier -> soldier.unitId = COG);
		army.squads.add(crew);
		placeTheArmy();
	}

	private Craft cog(Vec3d place) {
		Craft cog = new Craft(state.military.newId(), "Cog", COG, arden.id, CraftMotion.at(place, 0));
		state.military.crafts.add(cog);
		return cog;
	}

	private March crossing() {
		return SeaMarch.find(TWO_COASTS, COSTS, START, SHIP, DEPTH, TARGET).orElseThrow();
	}

	@Test
	void marchHasLandThenShipThenLand() {
		March march = crossing();
		List<Way> ways = new ArrayList<>();
		march.legs().stream().map(Leg::way).forEach(way -> {
			if (ways.isEmpty() || ways.getLast() != way) {
				ways.add(way);
			}
		});
		assertEquals(List.of(Way.LAND, Way.BOAT, Way.SHIP, Way.BOAT, Way.LAND), ways);
		assertEquals(TARGET, march.end());
	}

	@Test
	void noCoastGivesNoSeaMarch() {
		TestSea land = new TestSea((x, z) -> 70);
		assertEquals(Optional.empty(), SeaMarch.find(land, COSTS, START, SHIP, DEPTH, TARGET));
	}

	@Test
	void cogMovesAnArmyAndLandsIt() {
		sailors(4);
		Craft cog = cog(SHIP);
		Voyages.Ready ready = (Voyages.Ready) Voyages.prepare(state, CATALOG, army);
		assertTrue(Voyages.board(state, CATALOG, army, ready.ships()));
		assertTrue(Marches.start(state, army.id, crossing(), Order.Giver.NOBODY));
		boolean sailed = false;
		for (int step = 0; step < MOST_STEPS && army.march != null; step++) {
			boolean onLand = !army.isAboard();
			Marches.advance(state, CATALOG, STEP);
			CraftLife.step(state, CATALOG, STEP);
			assertTrue(isWater(cog), "the ship leaves the water at " + cog.motion.position());
			sailed |= army.isAboard();
			if (onLand && !sailed) {
				assertEquals(SHIP, cog.motion.position());
			}
		}
		assertTrue(sailed);
		assertNull(army.march);
		assertTrue(cog.motion.position().x() > 700, "the ship stays at " + cog.motion.position());
		assertTrue(army.squads.stream().flatMap(squad -> squad.members.stream())
			.allMatch(soldier -> soldier.position.subtract(TARGET).horizontalLength() < 20));
	}

	private Craft sailUntilAtSea() {
		sailors(4);
		Craft cog = cog(SHIP);
		Voyages.board(state, CATALOG, army, List.of(cog.id));
		assertTrue(Marches.start(state, army.id, crossing(), Order.Giver.NOBODY));
		for (int step = 0; step < MOST_STEPS && army.march.way() != Way.SHIP; step++) {
			sail();
		}
		assertEquals(Way.SHIP, army.march.way());
		return cog;
	}

	private void sail() {
		Marches.advance(state, CATALOG, STEP);
		CraftLife.step(state, CATALOG, STEP);
	}

	private static SeaLookout.Search search() {
		return (march, depth, home, blocked, then) ->
			then.accept(SeaMarch.aroundOrLand(TWO_COASTS, COSTS, march, depth, home, blocked));
	}

	private static Set<Cell> closedStrait() {
		return IntStream.rangeClosed(-CLOSED, CLOSED).mapToObj(z -> Cell.of(new Pos(400, 0, z)))
			.collect(Collectors.toSet());
	}

	private static Optional<March> landing(TestSea sea, Vec3d ship) {
		return SeaMarch.landWhenBlocked(sea, COSTS, ship, DEPTH, TARGET, START, closedStrait());
	}

	@Test
	void closedRouteLandsAtTheNearestCoastAndWalksToTheTarget() {
		TestSea bay = new TestSea((x, z) -> x > 96 && x < 800 && z < 96 ? 40 : 70);
		March march = landing(bay, new Vec3d(200, 63, 8)).orElseThrow();
		assertEquals(TARGET, march.end());
		assertEquals(Way.LAND, march.legs().getLast().way());
	}

	@Test
	void armyGoesHomeWithoutALandRoute() {
		March march = landing(TWO_COASTS, new Vec3d(200, 63, 8)).orElseThrow();
		assertEquals(START, march.end());
	}

	private static boolean isWall(Pos place) {
		return place.x() >= 400 && place.x() <= 402 && Math.abs(place.z()) <= 60;
	}

	@Test
	void shipSailsAroundAWallOfAPlayer() {
		Craft cog = sailUntilAtSea();
		SeaLookout lookout = new SeaLookout();
		for (int step = 0; step < MOST_STEPS && army.march != null; step++) {
			lookout.look(state, CATALOG, SeaMarchTest::isWall, search());
			sail();
			Vec3d place = cog.motion.position();
			assertFalse(isWall(new Pos((int) Math.floor(place.x()), 0, (int) Math.floor(place.z()))),
				"the ship is in the wall at " + place);
		}
		assertNull(army.march);
		assertTrue(cog.motion.position().x() > 700, "the ship stays at " + cog.motion.position());
	}

	@Test
	void docksAtBothEndsDoNotStopAShip() {
		sailUntilAtSea();
		List<Pos> route = SeaMarch.places(army.march.shipRoute());
		Set<Cell> docks = Set.of(Cell.of(route.getFirst()), Cell.of(route.getLast()));
		SeaLookout lookout = new SeaLookout();
		for (int second = 0; second < 5; second++) {
			lookout.look(state, CATALOG, place -> docks.contains(Cell.of(place)), search());
		}
		assertFalse(army.waitsAtSea);
	}

	@Test
	void shipWaitsWhileNoOtherWayExists() {
		Craft cog = sailUntilAtSea();
		SeaLookout lookout = new SeaLookout();
		Vec3d before = cog.motion.position();
		for (int step = 0; step < 50; step++) {
			lookout.look(state, CATALOG, place -> place.x() == 400, (march, depth, home, blocked, then) -> then.accept(Optional.empty()));
			sail();
		}
		assertEquals(before, cog.motion.position());
		assertEquals(SquadReport.cannot(SeaLookout.BLOCKED), army.squads.getFirst().report);
		lookout.look(state, CATALOG, place -> false, search());
		sail();
		assertNotEquals(before, cog.motion.position());
	}

	private static boolean isWater(Craft ship) {
		Vec3d place = ship.motion.position();
		return TWO_COASTS.naturalY((int) Math.floor(place.x()), (int) Math.floor(place.z())) < TestSea.SEA_LEVEL;
	}

	@Test
	void soldiersDoNotStandInTheWaterAfterTheLanding() {
		March march = crossing();
		double landing = 0;
		Vec3d from = march.start();
		int last = 0;
		for (int i = 0; i < march.legs().size(); i++) {
			last = march.legs().get(i).way() == Way.LAND ? last : i;
		}
		for (Leg leg : march.legs().subList(0, last + 1)) {
			landing += leg.to().subtract(from).horizontalLength();
			from = leg.to();
		}
		March landed = march.at(landing + 2);
		assertFalse(landed.isAboard());
		assertEquals(landing, landed.behind(30), 1e-9);
	}

	@Test
	void anArmyAtSeaDoesNotStopForAnOrder() {
		sailors(4);
		cog(SHIP);
		army.march = new March(SHIP, List.of(new Leg(SHIP.add(new Vec3d(300, 0, 0)), 1, Way.SHIP)), 10);
		assertFalse(Marches.start(state, army.id, crossing(), Order.Giver.NOBODY));
	}

	@Test
	void shipsNeedSailorsAndRoom() {
		assertEquals(new Voyages.Refused(Voyages.NO_SHIP), Voyages.prepare(state, CATALOG, army));
		cog(SHIP);
		assertEquals(new Voyages.Refused(Voyages.NO_SAILORS), Voyages.prepare(state, CATALOG, army));
		sailors(4);
		assertTrue(Voyages.prepare(state, CATALOG, army) instanceof Voyages.Ready);
	}

	@Test
	void aShipFarAwayDoesNotCount() {
		sailors(4);
		cog(SHIP.add(new Vec3d(2 * Voyages.SHIP_IS_NEAR, 0, 0)));
		assertEquals(new Voyages.Refused(Voyages.NO_SHIP), Voyages.prepare(state, CATALOG, army));
	}
}
