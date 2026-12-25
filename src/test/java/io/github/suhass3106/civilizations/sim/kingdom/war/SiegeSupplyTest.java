package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SiegeSupplyTest {
	private static final long DAY = Simulation.DAY_TICKS;
	private static final SimConfig CONFIG = SimConfig.defaults();

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 60);
	private final Kingdom brenn = scene.kingdom("Brenn", 60);
	private final Village town = scene.village(brenn, 20);
	private final Village home = scene.capital(arden);
	private final Army besiegers = army(arden, 12, Sieges.camp(town, new Vec3d(0, 64, 0)));
	private long day = 1;

	@BeforeEach
	void aWarWithALongSiege() {
		Wars.declare(state, arden, brenn, "test", 0);
		arden.rulers.add(new PlayerRef(new UUID(0, 1)));
		town.food = 100 * DailyStep.foodConsumption(town, CONFIG);
		home.food = 100_000;
	}

	private Army army(Kingdom kingdom, int soldiers, Vec3d place) {
		Squad squad = scene.squad(kingdom, soldiers);
		squad.members.forEach(soldier -> soldier.position = place);
		return state.military.armies.getLast();
	}

	private void days(int count) {
		for (int i = 0; i < count; i++) {
			Sieges.daily(state, TopicTree.EMPTY, CONFIG, day * DAY);
			SiegeSupply.daily(state, CONFIG, day++ * DAY);
			for (int hour = 0; hour < 24; hour++) {
				Supply.step(state, TestCatalogs.real(), DAY / 24);
			}
		}
	}

	private Vec3d half() {
		Vec3d from = TownHallClock.hallPlace(home);
		return from.lerp(Sieges.camp(town, from), 0.5);
	}

	private boolean heardThatTheSupplyIsCut() {
		return arden.pendingNotices.stream().anyMatch(notice -> notice.contains(SiegeSupply.CUT));
	}

	@Test
	void homeFeedsTheArmyUntilTheTownSurrenders() {
		days(Sieges.LONGEST + 1);
		assertEquals(12, besiegers.squads.getFirst().members.size());
		assertTrue(arden.villageIds.contains(town.id));
		assertTrue(home.food < 100_000, "the food comes from the store of the home town");
		assertFalse(heardThatTheSupplyIsCut());
	}

	@Test
	void anEnemyArmyNearTheRouteStopsTheSupply() {
		army(brenn, 3, half());
		days(Sieges.LONGEST + 1);
		assertTrue(besiegers.squads.getFirst().members.size() < Sieges.SMALLEST_RING);
		assertTrue(brenn.villageIds.contains(town.id));
		assertEquals(100_000, home.food);
		assertTrue(heardThatTheSupplyIsCut());
	}

	@Test
	void anEnemyArmyFarFromTheRouteDoesNotStopIt() {
		army(brenn, 3, half().add(new Vec3d(0, 0, SiegeSupply.CUT_DISTANCE + 1)));
		days(3);
		assertEquals(0, besiegers.hungryTicks);
	}

	@Test
	void anEmptyStoreSendsNothing() {
		home.food = 0;
		days(3);
		assertTrue(besiegers.hungryTicks > 0);
		assertTrue(heardThatTheSupplyIsCut());
	}

	@Test
	void aLongerWayCostsMoreFood() {
		days(1);
		long near = 100_000 - home.food;
		besiegers.homeVillageId = scene.village(arden, 5).id;
		Village other = state.villages.getLast();
		other.food = 1000;
		other.centre = new Pos(-20_000, 64, 0);
		days(1);
		assertTrue(1000 - other.food > near);
	}

	@Test
	void aKingCountsTheSupplyFromHome() {
		assertTrue(Sieges.canOutlast(state, besiegers, town, CONFIG));
		home.food = 0;
		assertFalse(Sieges.canOutlast(state, besiegers, town, CONFIG));
		home.food = 100_000;
		army(brenn, 3, half());
		assertFalse(Sieges.canOutlast(state, besiegers, town, CONFIG));
	}
}
