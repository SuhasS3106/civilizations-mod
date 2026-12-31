package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.growth.FullTowns;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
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

	private boolean wantsCoal() {
		return KingBuildings.wantsADeposit(scene.state, arden, ResearchScene.TREE, Kind.COAL);
	}

	private void learnAllBeforeTheIndustrialEra() {
		arden.era = "gunpowder";
		ResearchScene.TOPICS.stream().filter(topic -> topic.era().equals("medieval")
			|| topic.era().equals("gunpowder") && !topic.last())
			.forEach(topic -> scene.research(arden).finished.add(topic.id()));
	}

	@Test
	void kingClaimsCoalBeforeTheIndustrialEra() {
		assertFalse(wantsCoal());
		learnAllBeforeTheIndustrialEra();
		assertTrue(wantsCoal());
		assertFalse(KingBuildings.wantsADeposit(scene.state, arden, ResearchScene.TREE, Kind.OIL));
		Village mine = scene.scene.village(arden, 4);
		mine.resource = Resource.COAL;
		assertFalse(wantsCoal());
	}

	@Test
	void kingBuildsNoMineInTheCapital() {
		learnAllBeforeTheIndustrialEra();
		List<String> wanted = KingBuildings.wantedBuildings(scene.state, arden, scene.scene.capital(arden),
			ResearchScene.TREE);
		assertTrue(wanted.contains("civilizations:steelworks"), wanted.toString());
		assertFalse(wanted.contains(OutpostNeeds.COAL_MINE), wanted.toString());
	}

	@Test
	void coalMineOfAnOutpostCountsForTheTopic() {
		learnAllBeforeTheIndustrialEra();
		Village mine = scene.scene.village(arden, 4);
		mine.resource = Resource.COAL;
		mine.buildings.add(new Building(900, OutpostNeeds.COAL_MINE, 1, mine.centre, 0, Set.of(), 0, 4));
		assertEquals(1, Knowledge.level(scene.state, arden, OutpostNeeds.COAL_MINE));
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
		KingOrders.daily(scene.state, 1, GrowingWorld.CONFIG, KingdomSettings.defaults(), ResearchScene.TREE,
			LandNews.NONE);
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
			assertTrue(VictoryChance.fieldStrength(world.state, BattleScene.RULES.catalog(), kingdom.id) >= 10, kingdom.name + " has no army");
		}
	}

	@Test
	void kingUpgradesTheLibraryLearnsCavalryAndTrainsKnights() {
		GrowingWorld world = new GrowingWorld();
		Kingdom king = world.kingdom(0, 0, 11);
		king.personality = Personality.AGGRESSIVE;
		Map<Integer, Set<String>> unitsOfADay = new TreeMap<>();
		for (int day = 1; day <= LONG; day++) {
			world.day();
			unitsOfADay.put(day, world.state.military.armies.stream().flatMap(army -> army.squads.stream())
				.flatMap(squad -> squad.members.stream()).map(soldier -> soldier.unitId).collect(Collectors.toSet()));
		}
		Village capital = world.capital(king);
		String state = "units " + unitsOfADay + ", library " + Knowledge.libraryLevel(world.state, king) + ", topics "
			+ Research.finished(world.state, king.id) + ", crowns " + capital.treasury.balance() + ", goods "
			+ capital.stockpile.counts() + ", refused " + world.refused + ", need " + capital.need;
		assertTrue(Knowledge.libraryLevel(world.state, king) >= 2, state);
		assertTrue(capital.buildings.stream().anyMatch(b -> b.definitionId().equals(Building.STABLE)), state);
		assertTrue(unitsOfADay.values().stream().anyMatch(units -> units.contains("civilizations:knight")), state);
	}

	@Test
	void aggressiveKingUpgradesTheCampAndATraderDoesNot() {
		GrowingWorld world = new GrowingWorld();
		Kingdom strong = world.kingdom(0, 0, 11);
		Kingdom trader = world.kingdom(1, 1500, 111);
		strong.personality = Personality.AGGRESSIVE;
		trader.personality = Personality.TRADER;
		double lead = 0;
		for (int day = 1; day <= LONG; day++) {
			world.day();
			lead = Math.max(lead, VictoryChance.fieldStrength(world.state, BattleScene.RULES.catalog(), strong.id)
				- VictoryChance.fieldStrength(world.state, BattleScene.RULES.catalog(), trader.id));
		}
		assertTrue(lead > 0, describe(world, strong) + ", " + describe(world, trader));
		assertEquals(2, campLevel(world.capital(strong)), describe(world, strong) + ", refused " + world.refused);
		Set<String> learned = Research.finished(world.state, trader.id);
		boolean needsTheCampForTheEra = ResearchScene.TREE.all().stream()
			.filter(topic -> topic.era().equals("medieval") && !topic.last()).allMatch(topic -> learned.contains(topic.id()));
		assertTrue(needsTheCampForTheEra || campLevel(world.capital(trader)) == 1, "topics " + learned);
	}

	@Test
	void kingAsksForTheKeyBuildingsOfTheNextEra() {
		scene.build(arden, Knowledge.LIBRARY, Knowledge.HIGHEST_LIBRARY);
		scene.build(arden, Building.ARMY_CAMP, 1);
		scene.build(arden, Building.STABLE, 1);
		scene.build(arden, Building.SIEGE_WORKSHOP, 1);
		assertEquals(Optional.empty(), order(1));
		ResearchScene.TREE.all().stream().filter(topic -> topic.era().equals("medieval") && !topic.last())
			.forEach(topic -> scene.research(arden).finished.add(topic.id()));
		Village capital = scene.scene.capital(arden);
		List<String> wanted = KingBuildings.wantedBuildings(scene.state, arden, capital, ResearchScene.TREE);
		assertTrue(wanted.containsAll(List.of("civilizations:refinery", "civilizations:gunpowder_factory")), "" + wanted);
		KingOrder.AskFor wish = (KingOrder.AskFor) order(1).orElseThrow();
		assertEquals(Need.WANTED_BUILDING, wish.need());
		assertTrue(wanted.contains(wish.building()));
	}

	@Test
	void kingWithAnEnemyWithCannonsWantsAStarFort() {
		Kingdom brenn = scene.kingdom("Brenn");
		Village capital = scene.scene.capital(arden);
		scene.research(arden).finished.addAll(Set.of("cannon", "star_forts"));
		String fort = "civilizations:star_fort";
		assertFalse(KingBuildings.wantedBuildings(scene.state, arden, capital, ResearchScene.TREE).contains(fort));
		scene.research(brenn).finished.add("cannon");
		assertFalse(KingBuildings.wantedBuildings(scene.state, arden, capital, ResearchScene.TREE).contains(fort));
		Wars.declare(scene.state, brenn, arden, "test", 0);
		assertTrue(KingBuildings.wantedBuildings(scene.state, arden, capital, ResearchScene.TREE).contains(fort));
	}

	private static String describe(GrowingWorld world, Kingdom kingdom) {
		Village camp = world.capital(kingdom);
		return "topics " + Research.finished(world.state, kingdom.id) + ", crowns " + camp.treasury.balance()
			+ ", goods " + camp.stockpile.counts() + ", need " + camp.need + " "
			+ camp.wantedBuilding + ", buildings " + camp.buildings.stream().map(Building::definitionId).toList()
			+ ", soldiers " + world.state.military.armies.stream().filter(army -> army.kingdomId == kingdom.id)
				.flatMap(army -> army.squads.stream()).map(squad -> squad.unitId + " " + squad.members.size()).toList();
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

	private boolean wantsAPortal() {
		return KingBuildings.wantedBuildings(scene.state, arden, scene.scene.capital(arden), ResearchScene.TREE)
			.contains("civilizations:portal_building");
	}

	@Test
	void kingBuildsAPortalOnlyForAFarSettlement() {
		scene.research(arden).finished.add("portal_messengers");
		assertFalse(wantsAPortal());
		scene.scene.village(arden, 4);
		assertFalse(wantsAPortal());
		scene.scene.village(arden, 4);
		assertTrue(wantsAPortal());
	}

	@Test
	void kingBuildsOnlyOnePortal() {
		scene.research(arden).finished.add("portal_messengers");
		scene.scene.village(arden, 4);
		scene.scene.village(arden, 4);
		scene.build(arden, "civilizations:portal_building", 1);
		assertFalse(wantsAPortal());
	}

	private void learnCannonsWithAllOtherBuildings() {
		scene.build(arden, Knowledge.LIBRARY, Knowledge.HIGHEST_LIBRARY);
		scene.build(arden, Building.ARMY_CAMP, 1);
		scene.build(arden, "civilizations:cannon_post", 1);
		scene.research(arden).finished.add("cannon");
	}

	@Test
	void kingAsksAnotherSettlementWhenTheCapitalHasNoPlace() {
		learnCannonsWithAllOtherBuildings();
		Village town = scene.scene.village(arden, 4);
		Village capital = scene.scene.capital(arden);
		String arsenal = "civilizations:arsenal";
		assertEquals(Optional.of(new KingOrder.AskFor(capital.id, Need.WANTED_BUILDING, arsenal)), order(1));
		FullTowns.noPlace(capital, arsenal, 1);
		assertEquals(Optional.of(new KingOrder.AskFor(town.id, Need.WANTED_BUILDING, arsenal)), order(3));
		FullTowns.noPlace(town, arsenal, 3);
		assertEquals(Optional.empty(), order(5));
		long later = 1 + FullTowns.DAYS_UNTIL_THE_NEXT_TRY;
		assertEquals(Optional.of(new KingOrder.AskFor(capital.id, Need.WANTED_BUILDING, arsenal)), order(later + later % 2 - 1));
	}

	@Test
	void buildingOfAnotherSettlementIsEnough() {
		learnCannonsWithAllOtherBuildings();
		Village town = scene.scene.village(arden, 4);
		town.buildings.add(new Building(901, "civilizations:arsenal", 1, town.centre, 0, Set.of(), 0, 4));
		assertEquals(Optional.empty(), order(1));
	}

	@Test
	void kingWhoWantsCoalHasEnoughBuildersForAnOutpost() {
		Village capital = scene.scene.capital(arden);
		capital.citizens.clear();
		for (int i = 0; i < Claims.OUTPOST_BUILDERS; i++) {
			capital.citizens.add(new Citizen(capital.newId(), "C" + i, false, false));
		}
		assertEquals(KingWork.FIRST_BUILDERS + 1, builders(capital));
		learnAllBeforeTheIndustrialEra();
		assertEquals(Claims.OUTPOST_BUILDERS, builders(capital));
	}

	private int builders(Village capital) {
		capital.jobTargets.clear();
		return KingAi.decide(scene.state, arden, new KingView(Optional.empty(), GrowingWorld.CONFIG, ResearchScene.TREE), 1)
			.stream().filter(KingOrder.SetTargets.class::isInstance).map(KingOrder.SetTargets.class::cast)
			.filter(order -> order.villageId() == capital.id).findFirst().orElseThrow().targets().get(Job.BUILDER);
	}

	@Test
	void kingBuysTheMetalOfHisResearch() {
		Village capital = scene.scene.capital(arden);
		capital.stockpile.remove(Goods.METAL, capital.stockpile.count(Goods.METAL));
		capital.stockpile.setCapacity(capital.stockpile.total() + 5000);
		capital.stockpile.add(Goods.METAL, KingTrade.ENOUGH_METAL);
		assertEquals(Optional.empty(), KingTrade.order(capital, 0));
		assertEquals(Optional.of(new KingOrder.BuyMetal(capital.id, KingTrade.METAL_FOR_RESEARCH_IN_A_DAY)),
			KingTrade.order(capital, 250));
		capital.stockpile.add(Goods.METAL, 240);
		assertEquals(Optional.of(new KingOrder.BuyMetal(capital.id, 10)), KingTrade.order(capital, 250));
		capital.treasury.withdrawUpTo(capital.treasury.balance() - KingTrade.RESERVE);
		assertEquals(Optional.empty(), KingTrade.order(capital, 250));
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
