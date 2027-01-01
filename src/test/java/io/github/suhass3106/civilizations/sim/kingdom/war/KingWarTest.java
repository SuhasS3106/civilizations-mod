package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingWarTest {
	private static final long DAY = 50;
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(1, 2));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 60);
	private final Kingdom brenn = scene.kingdom("Brenn", 60);
	private PlayerPlaces players = PlayerPlaces.NOBODY;
	private RoutePlanner routes = RoutePlanner.STRAIGHT;

	private Army army(Kingdom kingdom, int soldiers) {
		int half = soldiers / 2;
		scene.squad(kingdom, half);
		Army army = state.military.armies.getLast();
		Squad second = scene.squad(kingdom, soldiers - half);
		army.squads.add(second);
		state.military.armies.removeLast();
		army.squads.stream().flatMap(squad -> squad.members.stream())
			.forEach(soldier -> soldier.position = TownHallClock.hallPlace(scene.capital(kingdom)));
		army.homeVillageId = kingdom.capitalId;
		return army;
	}

	private void day() {
		KingWar.daily(state, SimConfig.defaults(), TestCatalogs.real(), TopicTree.EMPTY, players, routes, DAY);
	}

	@Test
	void aForeignBaseNeedsAnAggressiveKingAndAWinningArmy() {
		arden.personality = io.github.suhass3106.civilizations.sim.kingdom.Personality.AGGRESSIVE;
		assertFalse(KingWar.canEstablishBase(state, TestCatalogs.real(), players, arden, brenn, DAY));
		army(arden, 20);
		assertTrue(KingWar.canEstablishBase(state, TestCatalogs.real(), players, arden, brenn, DAY));
		arden.personality = io.github.suhass3106.civilizations.sim.kingdom.Personality.DEFENSIVE;
		assertFalse(KingWar.canEstablishBase(state, TestCatalogs.real(), players, arden, brenn, DAY));
	}

	@Test
	void armyWithoutALandRouteStaysAtHome() {
		Army army = army(arden, 20);
		hate();
		routes = (world, marching, from, to, then) -> { };
		day();
		assertTrue(war(), "the war starts");
		assertNull(army.march, "there is no way to the enemy");
	}

	@Test
	void lateRouteDoesNotReplaceAnotherOrder() {
		Army army = army(arden, 20);
		hate();
		List<Runnable> late = new ArrayList<>();
		routes = (world, marching, from, to, then) -> late.add(() -> then.accept(March.straight(from, to, 1)));
		day();
		March other = March.straight(ArmyScene.PLACE, ArmyScene.PLACE, 1);
		army.march = other;
		late.forEach(Runnable::run);
		assertEquals(other, army.march);
	}

	private void hate() {
		Relations.event(arden, brenn.id, "attack", WarReason.REVENGE_AT);
	}

	private boolean war() {
		return Wars.atWar(state, arden.id, brenn.id);
	}

	private String reason() {
		return state.military.wars.getFirst().reason;
	}

	@Test
	void noReasonMeansNoWar() {
		army(arden, 14);
		day();
		assertFalse(war());
	}

	@Test
	void revengeStartsAWarAndTheArmyMarches() {
		Army army = army(arden, 14);
		hate();
		day();
		assertTrue(war());
		assertEquals(WarReason.REVENGE.key, reason());
		assertNotNull(army.march);
		assertEquals(TownHallClock.hallPlace(scene.capital(brenn)), army.march.end());
	}

	private Village baseOfBrenn(long lastDay) {
		Village base = scene.village(brenn, 0);
		base.kind = VillageKind.COMPLEX;
		Relations.event(arden, brenn.id, Relations.BASE, WarReason.REVENGE_AT);
		Removals.demand(state, arden, brenn, base, lastDay, 3);
		return base;
	}

	@Test
	void aKingWaitsForTheRemovalOfABaseUntilTheLimit() {
		army(arden, 14);
		baseOfBrenn(DAY + 1);
		day();
		assertFalse(war());
	}

	@Test
	void aBaseThatStaysAfterTheLimitIsAReasonForWar() {
		army(arden, 14);
		baseOfBrenn(DAY);
		day();
		assertTrue(war());
		assertEquals(WarReason.BASE.key, reason());
	}

	@Test
	void aRefusalEndsTheLimit() {
		army(arden, 14);
		baseOfBrenn(DAY + 3);
		Removals.refuse(state, Removals.between(state, arden.id, brenn.id).orElseThrow(), DAY);
		day();
		assertTrue(war());
	}

	@Test
	void aBaseThatIsGoneInTimeIsForgiven() {
		army(arden, 14);
		Kingdoms.removeVillage(state, baseOfBrenn(DAY + 1));
		Removals.dropSettled(state);
		assertTrue(state.military.records.removals.isEmpty());
		assertEquals(Optional.empty(), WarReason.of(state, arden, brenn, 1));
	}

	@Test
	void lowChanceMeansNoWar() {
		army(arden, 12);
		army(brenn, 14);
		hate();
		day();
		assertFalse(war());
	}

	@Test
	void smallArmyStartsNoWar() {
		army(arden, KingWar.SMALLEST_ARMY - 1);
		hate();
		day();
		assertFalse(war());
	}

	@Test
	void shortageIsAReason() {
		army(arden, 14);
		Village rich = scene.capital(brenn);
		rich.stockpile.setCapacity(5000);
		rich.stockpile.add(Goods.METAL, WarReason.MUCH);
		assertEquals(Optional.of(WarReason.SHORTAGE), WarReason.of(state, arden, brenn, 1));
	}

	@Test
	void onlyAnAggressiveKingAttacksTheWeak() {
		assertEquals(Optional.empty(), WarReason.of(state, arden, brenn, 1));
		arden.personality = Personality.AGGRESSIVE;
		assertEquals(Optional.of(WarReason.WEAKNESS), WarReason.of(state, arden, brenn, 1));
	}

	@Test
	void unpopularKingIsWeak() {
		double probable = WarReason.EASY_VICTORY - 0.1;
		arden.personality = Personality.AGGRESSIVE;
		assertEquals(Optional.empty(), WarReason.of(state, arden, brenn, probable));
		scene.capital(brenn).approval.set(WarReason.LOW_APPROVAL - 1);
		assertEquals(Optional.of(WarReason.WEAKNESS), WarReason.of(state, arden, brenn, probable));
	}

	@Test
	void kingWithAnArmyAwayIsWeak() {
		double probable = WarReason.EASY_VICTORY - 0.1;
		arden.personality = Personality.AGGRESSIVE;
		Army away = army(brenn, 10);
		assertEquals(Optional.empty(), WarReason.of(state, arden, brenn, probable));
		RoutePlanner.STRAIGHT.plan(state, away, TownHallClock.hallPlace(scene.capital(brenn)),
			TownHallClock.hallPlace(scene.capital(arden)), march -> away.march = march);
		assertEquals(Optional.of(WarReason.WEAKNESS), WarReason.of(state, arden, brenn, probable));
	}

	private void outpost(Kingdom kingdom, ResourceLands.Resource resource) {
		Village outpost = new Village(100 + kingdom.id, "Outpost", scene.capital(arden).centre, 1);
		outpost.kind = VillageKind.OUTPOST;
		outpost.resource = resource;
		state.villages.add(outpost);
		Kingdoms.addVillage(state, kingdom, outpost);
	}

	@Test
	void anAggressiveKingWantsAMissingResource() {
		outpost(brenn, ResourceLands.Resource.ORE);
		assertEquals(Optional.empty(), WarReason.of(state, arden, brenn, 0.6));
		arden.personality = Personality.AGGRESSIVE;
		assertEquals(Optional.of(WarReason.LAND), WarReason.of(state, arden, brenn, 0.6));
		outpost(arden, ResourceLands.Resource.ORE);
		assertEquals(Optional.empty(), WarReason.of(state, arden, brenn, 0.6));
	}

	@Test
	void attackOnAnAllyIsAReason() {
		army(arden, 14);
		Kingdom corin = scene.kingdom("Corin", 10);
		arden.relations.put(corin.id, Relations.ALLIANCE_AT);
		corin.relations.put(arden.id, Relations.ALLIANCE_AT);
		assertEquals(Optional.empty(), WarReason.of(state, arden, brenn, 1));
		Wars.declare(state, brenn, corin, "land", 0);
		assertEquals(Optional.of(WarReason.ALLIANCE), WarReason.of(state, arden, brenn, 1));
	}

	@Test
	void truceStopsAWar() {
		army(arden, 14);
		hate();
		state.military.records.truces.add(new WarRecords.Truce(arden.id, brenn.id, DAY + 5));
		day();
		assertFalse(war());
	}

	@Test
	void offlineKingdomGetsNoDeclaration() {
		army(arden, 14);
		hate();
		brenn.rulers.add(PLAYER);
		day();
		assertFalse(war());
		players = player -> Optional.of(ArmyScene.PLACE);
		day();
		assertTrue(war());
		assertTrue(brenn.pendingNotices.getFirst().contains(KingWar.DECLARED + WarReason.REVENGE.key));
	}

	@Test
	void kingMarchesAndCapturesAnUndefendedTown() {
		Village town = scene.village(brenn, 10);
		town.approval.set(100);
		army(arden, 14);
		hate();
		day();
		for (int step = 0; step < 24_000 / 20 && war(); step++) {
			Marches.advance(state, TestCatalogs.real(), 20);
			TownHallClock.advance(state, TopicTree.EMPTY, players, step * 20L, 20, false);
		}
		assertEquals(2, arden.villageIds.size());
	}

	@Test
	void newRulerHasTenDaysOfPeace() {
		army(arden, 14);
		hate();
		brenn.rulers.add(PLAYER);
		brenn.crownedDay = DAY - KingWar.PEACE_FOR_A_NEW_RULER + 1;
		players = player -> Optional.of(ArmyScene.PLACE);
		day();
		assertFalse(war());
	}

	@Test
	void armyGoesHomeAfterTheWar() {
		Army army = army(arden, 14);
		army.squads.stream().flatMap(squad -> squad.members.stream())
			.forEach(s -> s.position = TownHallClock.hallPlace(scene.capital(brenn)));
		day();
		assertEquals(TownHallClock.hallPlace(scene.capital(arden)), army.march.end());
	}

	@Test
	void armyAtHomeStaysInPeace() {
		Army army = army(arden, 14);
		day();
		assertNull(army.march);
	}

	@Test
	void playerCommandsTheirOwnArmy() {
		Army army = army(arden, 14);
		arden.rulers.add(PLAYER);
		hate();
		day();
		assertFalse(war());
		assertNull(army.march);
	}

	@Test
	void kingWithACampRecruitsAndPays() {
		Village home = scene.capital(arden);
		home.buildings.add(new Building(900, "civilizations:army_camp", 1, home.centre, 0, Set.of(), 0, 0));
		home.buildingEffects.put(900, Effects.camp(20, 20, 0));
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.WOOD, 1000);
		home.stockpile.add(Goods.METAL, 1000);
		day();
		assertEquals(KingWar.RECRUITS_IN_A_DAY, home.citizens.stream().filter(c -> c.soldier()).count());
		day();
		assertEquals(2, state.military.training.stream().map(training -> training.unitId()).distinct().count());
	}

	@Test
	void easyKingNeedsABetterChance() {
		army(arden, 14);
		army(brenn, 10);
		hate();
		WarDifficulty.EASY.set(state);
		day();
		assertFalse(war());
		WarDifficulty.NORMAL.set(state);
		day();
		assertTrue(war());
	}

	@Test
	void newRulerHasTenQuietDaysOnHard() {
		army(arden, 14);
		hate();
		WarDifficulty.HARD.set(state);
		brenn.rulers.add(PLAYER);
		brenn.crownedDay = DAY - 9;
		players = player -> Optional.of(ArmyScene.PLACE);
		day();
		assertFalse(war());
		brenn.crownedDay = DAY - 10;
		day();
		assertTrue(war());
	}

	@Test
	void aChangeDuringAWarKeepsTheWar() {
		army(arden, 14);
		hate();
		WarDifficulty.HARD.set(state);
		day();
		assertTrue(war());
		WarDifficulty.EASY.set(state);
		day();
		assertTrue(war());
	}
}
