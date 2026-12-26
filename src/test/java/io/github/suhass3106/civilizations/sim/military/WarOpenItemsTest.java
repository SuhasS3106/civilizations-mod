package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.air.CarrierDeck;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.brain.Brains;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DiveMovement;
import io.github.suhass3106.civilizations.sim.military.craft.GunRelocation;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.march.TrainMarch;
import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import io.github.suhass3106.civilizations.sim.military.siege.Minefield;
import io.github.suhass3106.civilizations.sim.military.siege.Minefields;
import io.github.suhass3106.civilizations.sim.military.siege.TrenchLine;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class WarOpenItemsTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();

	private static Craft craft(int id, String typeId, int kingdomId, Vec3d pos) {
		Craft c = new Craft(id, "c" + id, typeId, kingdomId, CraftMotion.at(pos, 0));
		CATALOG.unit(typeId).orElseThrow().parts().forEach((k, v) -> c.partHealth.put(k, v.health()));
		return c;
	}

	@Test
	void trainedBrainsScaleWithExperienceAndProfessionalTopic() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 10);
		Squad squad = scene.squad(arden, 5);
		assertEquals(BrainLevel.MILITIA, Brains.level(scene.state, squad));
		squad.members.forEach(s -> s.experience = 40);
		assertEquals(BrainLevel.DRILLED, Brains.level(scene.state, squad));
		squad.members.forEach(s -> s.experience = 75);
		assertEquals(BrainLevel.VETERAN, Brains.level(scene.state, squad));
		scene.state.military.research.computeIfAbsent(arden.id, k -> new ResearchState()).finished.add(Brains.PROFESSIONAL_TOPIC);
		assertEquals(BrainLevel.PROFESSIONAL, Brains.level(scene.state, squad));
		assertNotNull(Brains.choose(BrainLevel.PROFESSIONAL, Senses.NONE));
		assertTrue(Brains.accuracyFactor(BrainLevel.PROFESSIONAL) > Brains.accuracyFactor(BrainLevel.MILITIA));
		assertTrue(Brains.fearFactor(BrainLevel.PROFESSIONAL) < Brains.fearFactor(BrainLevel.MILITIA));
	}

	@Test
	void wrecksStayForOneDayThenCleanUp() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 10);
		UnitType tankType = CATALOG.unit("civilizations:tank").orElseThrow();
		Craft tank = craft(1, "civilizations:tank", arden.id, new Vec3d(10, 64, 10));
		scene.state.military.crafts.add(tank);
		scene.state.lastTick = 1000;
		Wrecks.destroy(scene.state, tankType, tank, () -> true);
		assertEquals(1, scene.state.military.records.wrecks.size());
		Wrecks.cleanup(scene.state, 1000 + Simulation.DAY_TICKS - 1);
		assertEquals(1, scene.state.military.records.wrecks.size());
		Wrecks.cleanup(scene.state, 1000 + Simulation.DAY_TICKS);
		assertTrue(scene.state.military.records.wrecks.isEmpty());
	}

	@Test
	void mobileGunRelocatesAndBattleTankFiresBetterInMotion() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 10);
		Squad squad = scene.squad(arden, 3);
		UnitType gunType = CATALOG.unit("civilizations:field_gun").orElseThrow();
		Craft gun = craft(1, "civilizations:field_gun", arden.id, new Vec3d(0, 64, 0));
		gun.crew.put("driver", squad.members.getFirst().id);
		assertTrue(GunRelocation.onHit(scene.state, gun, gunType, new Vec3d(50, 64, 0), 500));
		assertTrue(squad.order.target() instanceof OrderTarget.Place);

		UnitType battleTank = CATALOG.unit("civilizations:battle_tank").orElseThrow();
		Craft movingTank = craft(2, "civilizations:battle_tank", arden.id, new Vec3d(0, 64, 0));
		movingTank.motion = new CraftMotion(new Vec3d(0, 64, 0), 0, 0, 0, 0.3);
		Craft movingGun = craft(3, "civilizations:field_gun", arden.id, new Vec3d(0, 64, 0));
		movingGun.motion = new CraftMotion(new Vec3d(0, 64, 0), 0, 0, 0, 0.2);
		assertTrue(GunRelocation.movingSpreadFactor(movingTank, battleTank)
			< GunRelocation.movingSpreadFactor(movingGun, gunType));
	}

	@Test
	void engineerClearsEnemyMinesAndTrenchesReduceDamage() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 10);
		Kingdom bel = scene.kingdom("Bel", 10);
		Wars.declare(scene.state, arden, bel, "test", 0);
		Squad engineers = scene.squad(arden, 5);
		engineers.unitId = "civilizations:engineer";
		Army army = Armies.ofSquad(scene.state, engineers.id).orElseThrow();
		scene.state.military.records.minefields.add(
			new Minefield(1, bel.id, "civilizations:land_mine", new Vec3d(20, 64, 20), 8, 2));
		assertTrue(Minefields.clear(scene.state, CATALOG, army, engineers, new Vec3d(22, 64, 20)));
		assertEquals(1, scene.state.military.records.minefields.getFirst().mines());

		Village capital = scene.capital(arden);
		capital.buildings.add(new Building(99, TrenchLine.TRENCH_BUILDING, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0));
		assertEquals(TrenchLine.TRENCH_DAMAGE_FACTOR, TrenchLine.damageFactor(scene.state, arden.id, new Vec3d(5, 64, 5)));
	}

	@Test
	void submarineDivesAndCarriersHostAircraft() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 10);
		Squad crew = scene.squad(arden, 4);
		Craft sub = craft(1, "civilizations:submarine", arden.id, new Vec3d(0, 62, 0));
		sub.crew.put("driver", crew.members.getFirst().id);
		assertTrue(DiveMovement.isSubmerged(scene.state, CATALOG, sub));
		assertEquals(62 - DiveMovement.DIVE_DEPTH, DiveMovement.renderPosition(scene.state, CATALOG, sub, 62).y());
		assertTrue(DiveMovement.canHitSubmerged(CATALOG.weapon("civilizations:depth_charge").orElseThrow()));
		assertTrue(DiveMovement.canHitSubmerged(CATALOG.weapon("civilizations:torpedo").orElseThrow()));

		UnitType carrier = CATALOG.unit("civilizations:aircraft_carrier").orElseThrow();
		UnitType jetCarrier = CATALOG.unit("civilizations:jet_carrier").orElseThrow();
		UnitType fighter = CATALOG.unit("civilizations:fighter").orElseThrow();
		UnitType heli = CATALOG.unit("civilizations:helicopter").orElseThrow();
		assertTrue(CarrierDeck.canHost(carrier, fighter));
		assertTrue(CarrierDeck.canHost(jetCarrier, heli));
	}

	@Test
	void telegraphPolesTrainMarchAndMilitaryComplexWork() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 10);
		Village a = scene.capital(arden);
		Village b = new Village(2, "East", new Pos(160, 64, 0), 2L);
		scene.state.villages.add(b);
		arden.villageIds.add(b.id);
		assertFalse(Telegraph.polePositions(scene.state, new Telegraph.Line(a.id, b.id, false)).isEmpty());

		Link railLink = new Link(a.id, b.id, LinkKind.RAIL, LinkState.WORKING, 160);
		scene.state.links.add(railLink);
		Squad squad = scene.squad(arden, 5);
		Army army = Armies.ofSquad(scene.state, squad.id).orElseThrow();
		var march = TrainMarch.planTroopTrain(scene.state, army, a.id, b.id, 0.2);
		assertTrue(march.isPresent());
		assertEquals(0.2 * TrainMarch.SPEED_MULTIPLIER, march.get().legs().getFirst().speed());

		a.buildings.add(new Building(10, "civilizations:army_camp", 1, a.centre, 0, Set.of(), 0, 0));
		a.buildings.add(new Building(11, "civilizations:hospital", 1, a.centre, 0, Set.of(), 0, 0));
		a.buildings.add(new Building(12, "civilizations:supply_depot", 1, a.centre, 0, Set.of(), 0, 0));
		assertTrue(MilitaryComplex.isComplex(a));
		assertTrue(MilitaryComplex.trainingBonus(a) > 1.0);
	}
}
