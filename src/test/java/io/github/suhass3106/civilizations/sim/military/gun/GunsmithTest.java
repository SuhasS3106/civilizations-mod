package io.github.suhass3106.civilizations.sim.military.gun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.GunsmithCodecs;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithOffer.Kind;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GunsmithTest {
	private static final GunsmithShop SHOP = GunsmithCodecs.SHOP.parse(JsonOps.INSTANCE,
		TestCatalogs.json(Path.of("src/main/resources/data/civilizations/civ_gunsmith/shop.json"))).getOrThrow();
	private static final Effects PLACES = new Effects(0, 1, 0, 0, false, 0, 0, null, 0, 0, 0, 1);

	private final CivWorldState state = new CivWorldState();
	private final Village village = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
	private final Citizen smith = new Citizen(7, "Aldric", false, false);
	private final SoldierId id = new SoldierId(1, 7);

	GunsmithTest() {
		state.villages.add(village);
		int kingdom = Kingdoms.create(state, "Ashford", 0).id;
		Kingdoms.addVillage(state, state.kingdoms.getFirst(), village);
		ResearchState research = new ResearchState();
		research.finished.add(SHOP.topic());
		state.military.research.put(kingdom, research);
		Building shop = new Building(3, "civilizations:gunsmith_shop", 1, new Pos(0, 64, 0), 0, Set.of(new Pos(0, 64, 0)), 0, 1);
		village.buildings.add(shop);
		village.buildingEffects.put(shop.id(), PLACES);
		village.citizens.add(smith);
		village.jobTargets.put(Job.GUNSMITH, 1);
		village.stockpile.setCapacity(10_000);
		JobAssigner.assign(village);
	}

	private void made(int guns) {
		state.military.gunsmiths.put(id, GunsmithWork.NEW.made(guns));
	}

	private List<String> attachments(int level) {
		return SHOP.offers(level).stream().flatMap(offer -> offer.attachments().values().stream()).distinct().sorted()
			.toList();
	}

	@Test
	void gunsmithGetsThePlaceInTheShop() {
		assertEquals(Job.GUNSMITH, smith.job);
		assertEquals(3, smith.workplaceId);
	}

	@Test
	void levelFollowsTheGunsMade() {
		int[] guns = {0, 9, 10, 29, 30, 69, 70, 149, 150, 5000};
		int[] levels = {1, 1, 2, 2, 3, 3, 4, 4, 5, 5};
		for (int i = 0; i < guns.length; i++) {
			assertEquals(levels[i], SHOP.level(guns[i]), guns[i] + " guns");
		}
	}

	@Test
	void higherLevelSellsBetterAttachments() {
		assertEquals(List.of(), attachments(1));
		assertEquals(List.of("civilizations:bayonet"), attachments(2));
		assertEquals(3, attachments(4).size());
		assertEquals(4, attachments(5).size());
		assertTrue(SHOP.offers(5).size() > SHOP.offers(1).size());
	}

	@Test
	void levelFourMakesNoMasterwork() {
		made(149);
		assertTrue(Gunsmith.masterwork(state, SHOP, id, 1).isEmpty());
		made(150);
		assertTrue(Gunsmith.masterwork(state, SHOP, id, 1).isPresent());
	}

	@Test
	void oneMasterworkInThirtyDays() {
		made(150);
		assertTrue(Gunsmith.masterwork(state, SHOP, id, 5).isPresent());
		assertTrue(Gunsmith.masterwork(state, SHOP, id, 40).isEmpty(), "the first one is not sold");
		Gunsmith.sellMasterwork(state, id);
		assertTrue(Gunsmith.masterwork(state, SHOP, id, 34).isEmpty());
		assertTrue(Gunsmith.masterwork(state, SHOP, id, 35).isPresent());
	}

	@Test
	void masterworkHasANameAMarkAndOneMoreSlot() {
		made(150);
		GunBuild build = Gunsmith.masterwork(state, SHOP, id, 5).orElseThrow();
		assertTrue(SHOP.masterwork().names().contains(build.name()));
		assertTrue(build.name().length() <= GunBuild.LONGEST_NAME);
		assertEquals("Aldric", build.maker());
		assertEquals(1, build.extraSlots());
	}

	@Test
	void deadGunsmithLosesTheExperience() {
		made(80);
		Gunsmith.forgetTheDead(state);
		assertEquals(4, Gunsmith.level(state, SHOP, id));
		smith.dead = true;
		Gunsmith.forgetTheDead(state);
		assertEquals(1, Gunsmith.level(state, SHOP, id));
		assertTrue(state.military.gunsmiths.isEmpty());
	}

	@Test
	void shopWithoutTheTopicSellsNothing() {
		village.stockpile.add(Goods.METAL, 100);
		village.stockpile.add(Goods.WOOD, 100);
		assertFalse(Gunsmith.offers(state, SHOP, id).isEmpty());
		state.military.research.clear();
		assertTrue(Gunsmith.offers(state, SHOP, id).isEmpty());
		Gunsmith.daily(state, SHOP, village, 1);
		assertTrue(state.military.gunsmiths.isEmpty());
	}

	@Test
	void gunsNeedMetalAndWood() {
		Gunsmith.daily(state, SHOP, village, 1);
		assertEquals(0, Gunsmith.work(state, id).gunsMade());
		village.stockpile.add(Goods.METAL, SHOP.metal() * 2 + 1);
		village.stockpile.add(Goods.WOOD, 100);
		for (int day = 2; day < 6; day++) {
			Gunsmith.daily(state, SHOP, village, day);
		}
		assertEquals(2, Gunsmith.work(state, id).gunsMade());
		assertEquals(1, village.stockpile.count(Goods.METAL));
		assertEquals(1, village.stockpile.count("civilizations:musket"));
		assertEquals(1, village.stockpile.count("civilizations:pistol"));
	}

	@Test
	void gunsmithStopsWhenTheShopIsFull() {
		village.stockpile.add(Goods.METAL, 1000);
		village.stockpile.add(Goods.WOOD, 1000);
		for (int day = 1; day < 20; day++) {
			Gunsmith.daily(state, SHOP, village, day);
		}
		assertEquals(SHOP.mostGuns(), Gunsmith.work(state, id).gunsMade());
	}

	@Test
	void orderUsesMaterialsAndGivesExperience() {
		village.stockpile.add(Goods.METAL, SHOP.metal());
		village.stockpile.add(Goods.WOOD, SHOP.wood());
		GunsmithOffer order = SHOP.offers(5).stream().filter(offer -> offer.kind() == Kind.ORDER).findFirst().orElseThrow();
		assertEquals(1, Gunsmith.stock(village, SHOP, order));
		Gunsmith.sell(state, SHOP, id, order);
		assertEquals(0, Gunsmith.stock(village, SHOP, order));
		assertEquals(1, Gunsmith.work(state, id).gunsMade());
	}

	@Test
	void workOfTheGunsmithIsSaved() {
		made(150);
		Gunsmith.masterwork(state, SHOP, id, 5);
		var json = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		assertEquals(state.military, StateCodecs.STATE.parse(JsonOps.INSTANCE, json).getOrThrow().military);
		assertEquals(state.military, state.military.copy());
	}
}
