package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.battle.FootBattles;
import io.github.suhass3106.civilizations.sim.military.type.Loadout;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UpgradesTest {
	private static final String ARCHER = "civilizations:archer";
	private static final String MUSKETEER = "civilizations:musketeer";
	private static final String TOPIC = "musketeers";
	private static final int CAMP_ID = 900;
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 100);
	private final Village home = scene.capital(arden);

	@BeforeEach
	void camp() {
		home.buildings.add(new Building(CAMP_ID, "civilizations:army_camp", 1, home.centre, 0, Set.of(), 0, 0));
		home.buildingEffects.put(CAMP_ID, Effects.camp(60, 20, 0));
		home.buildRadius = 80;
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.METAL, 1000);
		state.military.research.computeIfAbsent(arden.id, id -> new ResearchState()).finished.add(TOPIC);
	}

	private Squad archers(int count) {
		Army army = Armies.create(state, arden.id, "Bows");
		Squad squad = Armies.addSquad(state, army, ARCHER, atHome());
		home.citizens.stream().filter(citizen -> citizen.civilianAdult()).limit(count).toList().forEach(citizen -> {
			Soldier soldier = Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), ARCHER).orElseThrow();
			soldier.position = atHome();
		});
		return squad;
	}

	private Vec3d atHome() {
		return new Vec3d(home.centre.x(), home.centre.y(), home.centre.z());
	}

	private Upgrades.Result order(Squad squad) {
		return Upgrades.order(state, ResearchScene.TREE, CATALOG, squad.id);
	}

	private void waitForTheCamp() {
		Upgrades.step(state, CATALOG, Upgrades.DURATION);
	}

	private static long count(Squad squad, String unit) {
		return squad.members.stream().filter(soldier -> soldier.unitId.equals(unit)).count();
	}

	@Test
	void archerBecomesAMusketeer() {
		Squad squad = archers(5);
		assertEquals(Upgrades.Result.STARTED, order(squad));
		Upgrades.step(state, CATALOG, Upgrades.DURATION - 1);
		assertEquals(5, count(squad, ARCHER));
		Upgrades.step(state, CATALOG, 1);
		assertEquals(5, count(squad, MUSKETEER));
		assertEquals(MUSKETEER, squad.unitId);
		assertEquals(Upgrades.Result.LOCKED, order(squad));
	}

	@Test
	void upgradeKeepsNameExperienceAndMorale() {
		Squad squad = archers(3);
		List<SoldierId> before = squad.members.stream().map(soldier -> soldier.id).toList();
		squad.members.getFirst().experience = 40;
		squad.morale = 71;
		order(squad);
		waitForTheCamp();
		assertEquals(before, squad.members.stream().map(soldier -> soldier.id).toList());
		assertEquals(40, squad.members.getFirst().experience);
		assertEquals(71, squad.morale);
	}

	@Test
	void upgradeNeedsTheTopic() {
		state.military.research.get(arden.id).finished.clear();
		assertEquals(Upgrades.Result.LOCKED, order(archers(3)));
	}

	@Test
	void upgradeNeedsACamp() {
		Squad squad = archers(3);
		squad.members.getLast().position = new Vec3d(home.centre.x() + 500, 64, 0);
		assertEquals(Upgrades.Result.NOT_AT_A_CAMP, order(squad));
		squad.members.getLast().position = atHome();
		order(squad);
		home.buildings.clear();
		waitForTheCamp();
		assertEquals(3, count(squad, ARCHER));
	}

	@Test
	void costIsTheDifferenceOfTheGoods() {
		assertEquals(Map.of(Goods.METAL, 2),
			Upgrades.cost(CATALOG.unit(ARCHER).orElseThrow(), CATALOG.unit(MUSKETEER).orElseThrow()));
		order(archers(4));
		assertEquals(992, home.stockpile.count(Goods.METAL));
	}

	@Test
	void halfASquadWithoutGoodsStaysOld() {
		Squad squad = archers(6);
		squad.members.getLast().experience = 9;
		home.stockpile.remove(Goods.METAL, 994);
		order(squad);
		waitForTheCamp();
		assertEquals(3, count(squad, ARCHER));
		assertEquals(3, count(squad, MUSKETEER));
		assertEquals(MUSKETEER, squad.members.getLast().unitId);
		assertEquals(ARCHER, squad.unitId);
		assertEquals(Upgrades.Result.CANNOT_PAY, order(squad));
	}

	@Test
	void mixedSquadKeepsTwoAmmunitionTypes() {
		Squad squad = archers(4);
		home.stockpile.remove(Goods.METAL, 996);
		order(squad);
		waitForTheCamp();
		Loadout old = Loadout.of(CATALOG, ARCHER);
		Loadout modern = Loadout.of(CATALOG, MUSKETEER);
		assertEquals("minecraft:arrow", old.shot().orElseThrow().ammunition());
		assertEquals("civilizations:paper_cartridge", modern.shot().orElseThrow().ammunition());
		assertTrue(modern.range() > old.range());
		FootBattles.meetAnEnemy(scene, squad);
		Soldier archer = squad.members.stream().filter(s -> s.unitId.equals(ARCHER)).findFirst().orElseThrow();
		Soldier musketeer = squad.members.stream().filter(s -> s.unitId.equals(MUSKETEER)).findFirst().orElseThrow();
		assertEquals("civilizations:bow", archer.combat.weaponId());
		assertEquals("civilizations:musket", musketeer.combat.weaponId());
	}

	@Test
	void kingUpgradesTheBestSquadFirst() {
		Squad young = archers(3);
		Squad old = archers(3);
		old.members.forEach(soldier -> soldier.experience = 50);
		Upgrades.kingDaily(state, ResearchScene.TREE, CATALOG, arden.id);
		assertEquals(List.of(old.id), state.military.records.upgrades.stream().map(UnitUpgrade::squadId).toList());
		Upgrades.kingDaily(state, ResearchScene.TREE, CATALOG, arden.id);
		assertEquals(List.of(old.id, young.id),
			state.military.records.upgrades.stream().map(UnitUpgrade::squadId).toList());
	}

	@Test
	void upgradeSurvivesSaveAndLoad() {
		Squad squad = archers(3);
		order(squad);
		Upgrades.step(state, CATALOG, Upgrades.DURATION / 2);
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE,
			StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow()).getOrThrow();
		assertNotSame(state, loaded);
		assertEquals(state, loaded);
		loaded.villages.getFirst().buildingEffects.put(CAMP_ID, Effects.camp(60, 20, 0));
		Upgrades.step(loaded, CATALOG, Upgrades.DURATION / 2);
		assertEquals(3, count(Armies.squad(loaded, squad.id).orElseThrow(), MUSKETEER));
	}

	@Test
	void everyPostMedievalUnitHasAnUnlockingTopic() {
		int medieval = CATALOG.era("medieval").order();
		List<String> missing = CATALOG.units().stream()
			.filter(unit -> CATALOG.era(unit.era()).order() > medieval)
			.map(UnitType::id)
			.filter(id -> ResearchScene.TREE.all().stream().noneMatch(topic -> topic.unlocks().contains(id)))
			.sorted()
			.toList();
		assertEquals(List.of(), missing);
	}
}
