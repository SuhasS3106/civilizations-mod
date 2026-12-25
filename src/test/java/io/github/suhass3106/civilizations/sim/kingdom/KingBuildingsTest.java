package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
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
	private static final int LONG = 150;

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
	void kingUpgradesTheLibraryLearnsCavalryAndTrainsKnights() {
		GrowingWorld world = new GrowingWorld();
		Kingdom king = world.kingdom(0, 0, 11);
		king.personality = Personality.AGGRESSIVE;
		for (int day = 1; day <= LONG; day++) {
			world.day();
		}
		Village capital = world.capital(king);
		String state = "library " + Knowledge.libraryLevel(world.state, king) + ", topics "
			+ Research.finished(world.state, king.id) + ", crowns " + capital.treasury.balance() + ", goods "
			+ capital.stockpile.counts() + ", refused " + world.refused + ", need " + capital.need;
		assertTrue(Knowledge.libraryLevel(world.state, king) >= 2, state);
		assertTrue(capital.buildings.stream().anyMatch(b -> b.definitionId().equals(Building.STABLE)), state);
		assertTrue(world.state.military.armies.stream().flatMap(army -> army.squads.stream())
			.flatMap(squad -> squad.members.stream()).anyMatch(s -> s.unitId.equals("civilizations:knight")), state);
	}

	@Test
	void aggressiveKingUpgradesTheCampAndATraderDoesNot() {
		GrowingWorld world = new GrowingWorld();
		Kingdom strong = world.kingdom(0, 0, 11);
		Kingdom trader = world.kingdom(1, 1500, 111);
		strong.personality = Personality.AGGRESSIVE;
		trader.personality = Personality.TRADER;
		for (int day = 1; day <= LONG; day++) {
			world.day();
		}
		double traderStrength = VictoryChance.fieldStrength(world.state, trader.id);
		assertTrue(VictoryChance.fieldStrength(world.state, strong.id) > traderStrength);
		assertTrue(campLevel(world.capital(strong)) == 2);
		assertTrue(campLevel(world.capital(trader)) == 1);
	}

	private static int campLevel(Village town) {
		return town.buildings.stream().filter(building -> building.definitionId().equals(Building.ARMY_CAMP))
			.mapToInt(Building::level).max().orElse(0);
	}

	@Test
	void kingWithCavalryAsksForAStable() {
		scene.build(arden, Knowledge.LIBRARY, 1);
		scene.build(arden, Building.ARMY_CAMP, 1);
		assertEquals(Optional.empty(), order(1));
		scene.research(arden).finished.add("cavalry");
		assertEquals(ask(Need.HORSES), order(1));
		scene.build(arden, Building.STABLE, 1);
		assertEquals(Optional.empty(), order(1));
	}

	@Test
	void richKingBuysMetalAndKeepsAReserve() {
		Village capital = scene.scene.capital(arden);
		capital.stockpile.remove(Goods.METAL, capital.stockpile.count(Goods.METAL));
		KingTrade.buy(capital, KingTrade.METAL_IN_A_DAY);
		assertEquals(KingTrade.METAL_IN_A_DAY, capital.stockpile.count(Goods.METAL));
		assertEquals(100_000 - KingTrade.METAL_IN_A_DAY * KingTrade.PRICE_OF_METAL, capital.treasury.balance());
		assertTrue(KingTrade.order(capital).isPresent());
		capital.treasury.withdrawUpTo(capital.treasury.balance() - KingTrade.RESERVE);
		assertTrue(KingTrade.order(capital).isEmpty());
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
