package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.UnitUpgrade;
import io.github.suhass3106.civilizations.sim.military.Upgrades;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForeignHelpTest {
	private static final String ARCHER = "civilizations:archer";
	private static final String MUSKETEER = "civilizations:musketeer";
	private static final int CAMP_ID = 900;
	private static final long COINS = 5000;
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom weak = scene.kingdom("Arden", 60);
	private final Kingdom enemy = scene.kingdom("Brenn", 60);
	private final Kingdom friend = scene.kingdom("Corin", 60);
	private final Village home = scene.capital(weak);
	private final Village shop = scene.capital(friend);

	@BeforeEach
	void warAgainstALaterEra() {
		enemy.era = "gunpowder";
		friend.era = "gunpowder";
		Wars.declare(state, enemy, weak, "test", 0);
		home.treasury.deposit(COINS);
		home.stockpile.setCapacity(1000);
		home.buildRadius = 80;
		home.buildings.add(new Building(CAMP_ID, Building.ARMY_CAMP, 1, home.centre, 0, Set.of(), 0, 0));
		home.buildingEffects.put(CAMP_ID, Effects.camp(60, 20, 0));
		shop.stockpile.setCapacity(1000);
		shop.stockpile.add(Goods.METAL, 100);
		shop.stockpile.add(Goods.LIGHT_AMMUNITION, 200);
		state.military.research.computeIfAbsent(friend.id, id -> new ResearchState()).finished.add("musketeers");
	}

	private void relation(int value) {
		weak.relations.put(friend.id, value);
		friend.relations.put(weak.id, value);
	}

	private Squad archers(int count) {
		Army army = Armies.create(state, weak.id, "Bows");
		Vec3d place = new Vec3d(home.centre.x(), home.centre.y(), home.centre.z());
		Squad squad = Armies.addSquad(state, army, ARCHER, place);
		home.citizens.stream().filter(citizen -> citizen.civilianAdult()).limit(count).toList().forEach(citizen ->
			Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), ARCHER).orElseThrow().position = place);
		return squad;
	}

	private void day() {
		ForeignHelp.daily(state, CATALOG, ResearchScene.TREE, weak);
	}

	@Test
	void weakerKingSendsAGiftToAKingdomThatIsNotAnEnemy() {
		day();
		assertEquals(ForeignHelp.GIFT, giftsTo(friend));
		assertTrue(Relations.eventsTotal(friend, weak.id) > 0);
		assertEquals(0, Relations.eventsTotal(enemy, weak.id));
	}

	private long giftsTo(Kingdom kingdom) {
		long goods = ForeignHelp.METAL_IN_A_DAY * ForeignHelp.PRICE_OF_METAL
			+ ForeignHelp.AMMUNITION_IN_A_DAY * ForeignHelp.PRICE_OF_AMMUNITION;
		return scene.capital(kingdom).treasury.balance() - goods;
	}

	@Test
	void weakerKingBuysMetalAndAmmunition() {
		day();
		assertEquals(ForeignHelp.METAL_IN_A_DAY, home.stockpile.count(Goods.METAL));
		assertEquals(ForeignHelp.AMMUNITION_IN_A_DAY, home.stockpile.count(Goods.LIGHT_AMMUNITION));
		assertEquals(100 - ForeignHelp.METAL_IN_A_DAY, shop.stockpile.count(Goods.METAL));
		assertEquals(COINS, home.treasury.balance() + shop.treasury.balance());
	}

	@Test
	void fullStoreBuysNothingAndPaysNothing() {
		home.stockpile.setCapacity(0);
		day();
		assertEquals(100, shop.stockpile.count(Goods.METAL));
		assertEquals(COINS - ForeignHelp.GIFT, home.treasury.balance());
	}

	@Test
	void tradePartnerSellsTheWeaponsOfALaterEra() {
		relation(Relations.TRADE_AT);
		Squad squad = archers(5);
		day();
		UnitUpgrade bought = state.military.records.upgrades.getFirst();
		assertEquals(MUSKETEER, bought.unitId());
		Upgrades.step(state, CATALOG, Upgrades.DURATION);
		assertEquals(MUSKETEER, squad.unitId);
		assertEquals(COINS, home.treasury.balance() + shop.treasury.balance());
		assertTrue(shop.stockpile.count(Goods.METAL) < 100 - ForeignHelp.METAL_IN_A_DAY);
	}

	@Test
	void neutralKingdomSellsNoWeapons() {
		archers(5);
		day();
		assertTrue(state.military.records.upgrades.isEmpty());
	}

	@Test
	void warAgainstTheSameEraNeedsNoHelp() {
		enemy.era = weak.era;
		day();
		assertEquals(COINS, home.treasury.balance());
	}
}
