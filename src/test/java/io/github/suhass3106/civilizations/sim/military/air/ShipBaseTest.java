package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.air.Missions.Result;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ShipBaseTest {
	private static final RunwayPlan SHORT = new RunwayPlan(new Vec3d(0, 0, 0), new Vec3d(0, 0, 80),
		List.of(new Vec3d(10, 0, 10)), false);

	private static Craft carrier(AirScene scene, Vec3d pos, double fuel, int lightAmmo, int heavyAmmo) {
		Craft ship = scene.craft(scene.own, "civilizations:aircraft_carrier");
		ship.homeVillageId = null;
		ship.motion = CraftMotion.at(pos, 0);
		ship.crew.put("driver", scene.scene.squad(scene.own, 4).members.getFirst().id);
		ship.fuel = fuel;
		ship.lightAmmunition = lightAmmo;
		ship.heavyAmmunition = heavyAmmo;
		return ship;
	}

	private static Craft hostedFighter(AirScene scene, Craft ship) {
		Craft fighter = scene.craft(scene.own, "civilizations:fighter");
		fighter.homeVillageId = null;
		fighter.fuel = 0;
		fighter.lightAmmunition = 0;
		Hangar.of(scene.state, AirScene.CATALOG, ship).store(fighter);
		return fighter;
	}

	@Test
	void aMissionStartsFromAShip() {
		AirScene scene = new AirScene(SHORT);
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 500, 200, 100);
		Craft fighter = hostedFighter(scene, ship);
		assertEquals(Result.GIVEN, scene.give(fighter, Kind.PATROL));
		assertNotNull(fighter.mission);
		assertEquals(Optional.of(ship.id), fighter.mission.shipId());
		scene.step();
		assertEquals(Manoeuvre.TAKE_OFF, fighter.mission.manoeuvre());
	}

	@Test
	void thePlaneComesBackToTheShipAtItsNewPlace() {
		AirScene scene = new AirScene(SHORT);
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 500, 200, 100);
		Craft fighter = hostedFighter(scene, ship);
		assertEquals(Result.GIVEN, scene.give(fighter, Kind.PATROL));
		scene.step();
		scene.step();
		Vec3d newPos = new Vec3d(120, 62, 80);
		ship.motion = CraftMotion.at(newPos, 0);
		fighter.mission = fighter.mission.now(Manoeuvre.RETURN);
		for (int i = 0; i < 60 && fighter.mission != null; i++) {
			scene.step();
		}
		assertNull(fighter.mission);
		assertTrue(fighter.motion.position().subtract(newPos).horizontalLength() < 40,
			"Expected fighter back at moved ship, got " + fighter.motion.position());
	}

	@Test
	void theShipGivesFuelAndAmmunition() {
		AirScene scene = new AirScene(SHORT);
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 500, 200, 100);
		Craft fighter = hostedFighter(scene, ship);
		assertEquals(Result.GIVEN, scene.give(fighter, Kind.PATROL));
		assertTrue(fighter.fuel > 0);
		assertTrue(fighter.lightAmmunition > 0);
		assertTrue(ship.fuel < 500);
		assertTrue(ship.lightAmmunition < 200);
	}

	@Test
	void withoutFuelInTheShipNoMissionStarts() {
		AirScene scene = new AirScene(SHORT);
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 0, 200, 100);
		Craft fighter = hostedFighter(scene, ship);
		assertEquals(Result.NO_FUEL, scene.give(fighter, Kind.PATROL));
		assertNull(fighter.mission);
	}

	@Test
	void aSunkShipSendsItsPlanesToAnAirfield() {
		AirScene scene = new AirScene(SHORT);
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 500, 200, 100);
		Craft fighter = hostedFighter(scene, ship);
		assertEquals(Result.GIVEN, scene.give(fighter, Kind.PATROL));
		scene.step();
		scene.step();
		scene.state.military.crafts.remove(ship);
		scene.step();
		assertEquals(scene.home.id, fighter.homeVillageId);
		assertNull(fighter.homeShipId);
		assertNotNull(fighter.mission);
		assertEquals(Manoeuvre.RETURN, fighter.mission.manoeuvre());
	}

	@Test
	void aSunkShipDoesNotKeepItsParkedPlanes() {
		AirScene scene = new AirScene(SHORT);
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 500, 200, 100);
		List<Craft> planes = Stream.generate(() -> hostedFighter(scene, ship)).limit(6).toList();
		assertTrue(planes.getLast().stowed);
		scene.state.military.crafts.remove(ship);
		scene.step();
		for (Craft plane : planes) {
			assertNull(plane.homeShipId);
			assertEquals(scene.home.id, plane.homeVillageId);
			assertFalse(plane.stowed);
		}
	}

	@Test
	void aPlaneInTheAirIsNotBelowTheDeck() {
		AirScene scene = new AirScene(SHORT);
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 5000, 2000, 1000);
		List<Craft> planes = List.of(hostedFighter(scene, ship), hostedFighter(scene, ship), hostedFighter(scene, ship));
		planes.forEach(plane -> assertEquals(Result.GIVEN, scene.give(plane, Kind.PATROL)));
		for (int i = 0; i < 20; i++) {
			scene.step();
			planes.stream().filter(Missions::isFlying).forEach(plane -> {
				assertFalse(plane.stowed);
				assertNull(plane.deckPlace);
			});
		}
		assertTrue(planes.stream().allMatch(Missions::isFlying));
	}

	@Test
	void withoutAnAirfieldTheyLandOnTheNearestGround() {
		AirScene scene = new AirScene(SHORT);
		scene.home.buildings.clear();
		scene.home.buildingEffects.clear();
		Craft ship = carrier(scene, new Vec3d(20, 62, 20), 500, 200, 100);
		Craft fighter = hostedFighter(scene, ship);
		assertEquals(Result.GIVEN, scene.give(fighter, Kind.PATROL));
		scene.step();
		scene.step();
		scene.state.military.crafts.remove(ship);
		scene.step();
		assertNull(fighter.mission);
		assertNull(fighter.homeShipId);
		assertTrue(scene.state.military.crafts.contains(fighter));
	}

	@Test
	void oldMissionsLoad() {
		AirScene scene = new AirScene(SHORT);
		Craft fighter = scene.inTheAir(scene.own, "civilizations:fighter", new Vec3d(50, 90, 50));
		JsonObject json = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, scene.state).getOrThrow().getAsJsonObject();
		JsonObject craftJson = json.getAsJsonObject("military").getAsJsonArray("crafts").get(0).getAsJsonObject();
		craftJson.getAsJsonObject("mission").remove("ship");
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE, json).getOrThrow();
		Craft loadedCraft = loaded.military.crafts.stream().filter(c -> c.id == fighter.id).findFirst().orElseThrow();
		assertNotNull(loadedCraft.mission);
		assertEquals(Optional.empty(), loadedCraft.mission.shipId());
	}

	@Test
	void aKingUsesHisCarrier() {
		AirScene scene = new AirScene(SHORT);
		scene.home.buildings.clear();
		scene.home.buildingEffects.clear();
		Craft ship = carrier(scene, new Vec3d(1800, 62, 0), 500, 200, 100);
		Craft fighter = hostedFighter(scene, ship);
		KingAir.daily(scene.state, AirScene.CATALOG, 100);
		assertNotNull(fighter.mission);
		assertEquals(Optional.of(ship.id), fighter.mission.shipId());
	}
}
