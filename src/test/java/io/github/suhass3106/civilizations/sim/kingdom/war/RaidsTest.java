package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RaidsTest {
	private static final long STOCK = 1000;
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(1, 2));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 60);
	private final Kingdom brenn = scene.kingdom("Brenn", 60);
	private final Village home = scene.capital(arden);
	private final Village rich = scene.capital(brenn);
	private Army army;
	private long day = 50;

	@BeforeEach
	void prepare() {
		scene.squad(arden, 7);
		army = state.military.armies.getLast();
		Squad second = scene.squad(arden, 7);
		state.military.armies.removeLast();
		army.squads.add(second);
		army.homeVillageId = home.id;
		army.squads.stream().flatMap(squad -> squad.members.stream())
			.forEach(soldier -> soldier.position = TownHallClock.hallPlace(home));
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.WOOD, STOCK);
		rich.stockpile.setCapacity(5000);
		rich.stockpile.add(Goods.METAL, STOCK);
		brenn.rulers.add(PLAYER);
	}

	private void nextDay() {
		state.lastTick = day * 24_000;
		PlayerPlaces online = player -> Optional.of(ArmyScene.PLACE);
		KingWar.daily(state, SimConfig.defaults(), TestCatalogs.real(), TopicTree.EMPTY, online,
			RoutePlanner.STRAIGHT, day);
		day++;
	}

	private void walkUntilTheRaidEnds() {
		for (int step = 0; step < 5000 && !state.military.records.raids.isEmpty(); step++) {
			Marches.advance(state, TestCatalogs.real(), 20);
			Raids.step(state, RoutePlanner.STRAIGHT);
		}
		assertTrue(state.military.records.raids.isEmpty(), "the raid ends");
	}

	private void demandAndRaid() {
		nextDay();
		nextDay();
		nextDay();
	}

	@Test
	void demandWaitsTwoDaysThenRaids() {
		nextDay();
		assertEquals(1, state.military.records.demands.size());
		assertTrue(brenn.pendingNotices.getFirst().contains("demands_goods"));
		nextDay();
		assertTrue(state.military.records.raids.isEmpty(), "the king waits");
		nextDay();
		assertEquals(1, state.military.records.raids.size());
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
		assertEquals(Relation.ENEMY, Sides.relation(state, brenn.id, arden.id));
	}

	@Test
	void raidTakesAFifthAndGoesHome() {
		demandAndRaid();
		walkUntilTheRaidEnds();
		assertEquals(800, rich.stockpile.count(Goods.METAL));
		assertEquals(200, home.stockpile.count(Goods.METAL));
		assertEquals(Relation.NEUTRAL, Sides.relation(state, brenn.id, arden.id));
		assertTrue(TownHallClock.isAtTheHall(home, army.squads.getFirst().members.getFirst().position), "at home");
	}

	@Test
	void raidLeavesTheGoodsThatDoNotFitAtHome() {
		home.stockpile.setCapacity(STOCK + 50);
		demandAndRaid();
		walkUntilTheRaidEnds();
		assertEquals(950, rich.stockpile.count(Goods.METAL));
		assertEquals(50, home.stockpile.count(Goods.METAL));
	}

	@Test
	void paidDemandGivesTenQuietDays() {
		nextDay();
		assertTrue(Raids.pay(state, state.military.records.demands.getFirst(), day));
		assertEquals(STOCK - Raids.DEMANDED, rich.stockpile.count(Goods.METAL));
		assertEquals(Raids.DEMANDED, home.stockpile.count(Goods.METAL));
		assertTrue(Peace.truce(state, arden.id, brenn.id, day + 9));
		nextDay();
		assertTrue(state.military.records.demands.isEmpty(), "no new demand");
	}

	@Test
	void refusedDemandStartsTheRaidAtOnce() {
		nextDay();
		Raids.refuse(state, state.military.records.demands.getFirst(), day);
		nextDay();
		assertEquals(1, state.military.records.raids.size());
	}

	@Test
	void thirdRaidBecomesAWar() {
		state.military.records.raidCounts.add(new WarRecords.RaidCount(arden.id, brenn.id, 2));
		demandAndRaid();
		assertTrue(state.military.records.raids.isEmpty());
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
		assertTrue(state.military.records.raidCounts.isEmpty(), "the war starts a new count");
	}

	@Test
	void beatenRaidersLoseTheLoot() {
		demandAndRaid();
		while (!state.military.records.raids.getFirst().goesHome()) {
			Marches.advance(state, TestCatalogs.real(), 20);
			Raids.step(state, RoutePlanner.STRAIGHT);
		}
		army.squads.forEach(squad -> squad.members.forEach(soldier -> soldier.state = SoldierState.BROKEN));
		walkUntilTheRaidEnds();
		assertEquals(STOCK, rich.stockpile.count(Goods.METAL));
		assertEquals(0, home.stockpile.count(Goods.METAL));
	}

	@Test
	void weakNpcKingPaysAtOnce() {
		brenn.rulers.clear();
		nextDay();
		assertEquals(Raids.DEMANDED, home.stockpile.count(Goods.METAL));
		assertTrue(state.military.records.demands.isEmpty());
	}

	@Test
	void raidersDoNotCaptureTheTown() {
		demandAndRaid();
		army.squads.forEach(squad -> squad.members.forEach(s -> s.position = TownHallClock.hallPlace(rich)));
		TownHallClock.advance(state, TopicTree.EMPTY, PlayerPlaces.NOBODY, 20, 20, false);
		assertTrue(state.military.records.clocks.isEmpty());
	}

	@Test
	void aPaymentThatDoesNotFitStaysWithThePayer() {
		home.stockpile.setCapacity(STOCK + 50);
		nextDay();
		assertTrue(Raids.pay(state, state.military.records.demands.getFirst(), day));
		assertEquals(50, home.stockpile.count(Goods.METAL));
		assertEquals(STOCK - 50, rich.stockpile.count(Goods.METAL));
	}
}
