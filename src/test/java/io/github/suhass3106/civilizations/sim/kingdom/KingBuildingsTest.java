package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingBuildingsTest {
	private static final int DAYS = 60;

	private final ResearchScene scene = new ResearchScene();
	private final Kingdom arden = scene.kingdom("Arden");

	private Optional<KingOrder> order(long day) {
		return KingBuildings.order(scene.state, arden, ResearchScene.TREE, day);
	}

	private Optional<KingOrder> ask(Need need) {
		return Optional.of(new KingOrder.AskFor(arden.capitalId, need));
	}

	@Test
	void libraryCampAndTownTakeTurns() {
		assertEquals(ask(Need.KNOWLEDGE), order(1));
		assertEquals(ask(Need.SOLDIERS), order(2));
		assertEquals(Optional.empty(), order(3));
		assertEquals(ask(Need.KNOWLEDGE), order(4));
	}

	@Test
	void kingWithBothBuildingsAsksForNothing() {
		scene.build(arden, Knowledge.LIBRARY, 1);
		scene.build(arden, Building.ARMY_CAMP, 1);
		for (long day = 1; day <= 3; day++) {
			assertEquals(Optional.empty(), order(day));
		}
	}

	@Test
	void playerDoesNotKeepTheWishOfTheOldKing() {
		Village capital = scene.scene.capital(arden);
		capital.need = Need.SOLDIERS;
		arden.rulers.add(new PlayerRef(new UUID(1, 2)));
		KingOrders.daily(scene.state, 1, GrowingWorld.CONFIG, KingdomSettings.defaults(), ResearchScene.TREE);
		assertEquals(null, capital.need);
	}

	@Test
	void eachKingLearnsAndHasAnArmyInAGeneratedWorld() {
		GrowingWorld world = new GrowingWorld();
		Kingdom first = world.kingdom(0, 0, 11);
		Kingdom second = world.kingdom(1, 1500, 111);
		for (int day = 1; day <= DAYS / 3; day++) {
			world.day();
		}
		for (Kingdom kingdom : new Kingdom[] {first, second}) {
			assertFalse(Research.finished(world.state, kingdom.id).isEmpty(), kingdom.name + " learned nothing");
			assertTrue(VictoryChance.fieldStrength(world.state, kingdom.id) >= 10, kingdom.name + " has no army");
		}
	}

	@Test
	void aggressiveKingAttacksANeighbourWithoutAnArmy() {
		GrowingWorld world = new GrowingWorld();
		Kingdom strong = world.kingdom(0, 0, 11);
		Kingdom weak = world.kingdom(1, 1500, 111);
		strong.personality = Personality.AGGRESSIVE;
		weak.personality = Personality.TRADER;
		world.neverVisited(weak);
		boolean attacked = false;
		for (int day = 1; day <= DAYS && !attacked; day++) {
			world.day();
			attacked = world.state.military.wars.stream().anyMatch(war -> war.attackers.contains(strong.id))
				|| !world.state.military.records.raids.isEmpty();
		}
		assertTrue(attacked, "no war and no raid in " + DAYS + " days");
	}
}
