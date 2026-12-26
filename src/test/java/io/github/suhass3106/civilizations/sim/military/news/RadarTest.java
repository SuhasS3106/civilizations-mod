package io.github.suhass3106.civilizations.sim.military.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.ui.view.RadarViews;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class RadarTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String FIGHTER = "civilizations:fighter";
	private static final String BOMBER = "civilizations:bomber";
	private static final int RADAR = 30;
	private static final int FIELD = 7;
	private static final double RANGE = 1500;
	private static final AirDrop.Ground FLAT = (x, z) -> OptionalDouble.of(64);
	private static final RunwayPlan RUNWAY = new RunwayPlan(new Vec3d(9, 1, 8), new Vec3d(86, 1, 8),
		List.of(new Vec3d(15, 1, 29), new Vec3d(28, 1, 29)));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom own = scene.kingdom("Own", 6);
	private final Kingdom friend = scene.kingdom("Friend", 6);
	private final Kingdom enemy = scene.kingdom("Enemy", 6);
	private final Village home = scene.capital(own);
	private long tick = 1000;

	RadarTest() {
		radar(home);
		Wars.declare(state, own, enemy, "test", 0);
	}

	private static void build(Village village, int id, Effects effects) {
		Pos origin = new Pos(village.centre.x(), 64, village.centre.z());
		village.buildings.add(new Building(id, "civilizations:test_" + id, 1, origin, 0, Set.of(origin), 0, 0));
		village.buildingEffects.put(id, effects);
	}

	private static void radar(Village village) {
		build(village, RADAR, Effects.NONE.with(Works.radar(20, RANGE)));
		village.poweredBuildings.add(RADAR);
	}

	private Craft plane(Kingdom kingdom, String type, double east, double height) {
		Craft craft = new Craft(state.military.newId(), type, type, kingdom.id,
			CraftMotion.at(new Vec3d(home.centre.x() + east, height, home.centre.z()), 0));
		craft.homeVillageId = kingdom.capitalId;
		craft.mission = new Mission(Mission.Kind.STRIKE, FIELD, home.id, new Vec3d(home.centre.x(), 64, home.centre.z()),
			Manoeuvre.CRUISE, tick, 0);
		state.military.crafts.add(craft);
		return craft;
	}

	private void look(AirDrop.Ground ground) {
		Radar.step(state, CATALOG, Optional.of(ground), tick);
	}

	private static AirDrop.Ground mountainAt(double from, double to, double height) {
		return (x, z) -> OptionalDouble.of(x >= from && x <= to ? height : 64);
	}

	@Test
	void radarSeesAircraft() {
		Craft near = plane(enemy, BOMBER, 1000, 160);
		plane(enemy, BOMBER, RANGE + 200, 160);
		look(FLAT);
		assertEquals(1, Radar.areas(state, own.id).size());
		assertEquals(RANGE, Radar.areas(state, own.id).getFirst().radius());
		assertEquals(List.of(new Radar.Contact(near.motion.position(), Domain.AIR)), Radar.contacts(state, own.id));
	}

	@Test
	void ownAndLandedAircraftAreNoContacts() {
		plane(own, BOMBER, 500, 160);
		plane(enemy, BOMBER, 500, 64).mission = null;
		look(FLAT);
		assertEquals(List.of(), Radar.contacts(state, own.id));
	}

	@Test
	void lowAircraftBehindAMountainIsHidden() {
		AirDrop.Ground mountain = mountainAt(home.centre.x() + 400, home.centre.x() + 500, 180);
		Craft low = plane(enemy, BOMBER, 800, 100);
		look(mountain);
		assertEquals(List.of(), Radar.contacts(state, own.id));
		low.motion = CraftMotion.at(low.motion.position().add(new Vec3d(0, 250, 0)), 0);
		look(mountain);
		assertEquals(1, Radar.contacts(state, own.id).size());
	}

	@Test
	void radarDoesNotNameTheType() {
		assertEquals(Set.of("place", "domain"), Arrays.stream(Radar.Contact.class.getRecordComponents())
			.map(part -> part.getName()).collect(Collectors.toSet()));
	}

	@Test
	void alliesSeeTheSameEnemies() {
		ally();
		plane(enemy, BOMBER, 1000, 160);
		look(FLAT);
		assertEquals(List.of(), Radar.contacts(state, friend.id));
		Village town = scene.capital(friend);
		radar(town);
		town.centre = new Pos(home.centre.x() - 9000, 64, 0);
		assertEquals(Set.of(own.id), DataLink.shared(state, friend.id));
		assertEquals(Radar.contacts(state, own.id), Radar.contacts(state, friend.id));
	}

	@Test
	void endOfTheAllianceEndsTheLink() {
		ally();
		radar(scene.capital(friend));
		state.military.crafts.clear();
		assertEquals(Set.of(own.id), DataLink.shared(state, friend.id));
		relation(0);
		assertFalse(Relations.state(own, friend) == RelationState.ALLIANCE);
		assertEquals(Set.of(), DataLink.shared(state, friend.id));
	}

	private void relation(int value) {
		own.relations.put(friend.id, value);
		friend.relations.put(own.id, value);
	}

	private void ally() {
		relation(100);
		assertEquals(RelationState.ALLIANCE, Relations.state(own, friend));
	}

	@Test
	void destroyedRadarForgetsAfterItsTime() {
		plane(enemy, BOMBER, 1000, 160);
		look(FLAT);
		home.buildings.removeIf(building -> building.id() == RADAR);
		tick += Radar.FORGET_TICKS;
		look(FLAT);
		assertEquals(1, Radar.contacts(state, own.id).size());
		tick += 1;
		look(FLAT);
		assertEquals(List.of(), Radar.contacts(state, own.id));
	}

	@Test
	void radarWithoutEnergySeesNothing() {
		home.poweredBuildings.clear();
		plane(enemy, BOMBER, 1000, 160);
		look(FLAT);
		assertEquals(List.of(), Radar.areas(state, own.id));
		assertEquals(List.of(), Radar.contacts(state, own.id));
	}

	@Test
	void interceptStartsFromARadarContact() {
		airfield(home);
		airfield(scene.capital(enemy));
		Craft fighter = new Craft(state.military.newId(), FIGHTER, FIGHTER, own.id, CraftMotion.at(new Vec3d(1, 64, 1), 0));
		fighter.homeVillageId = home.id;
		state.military.crafts.add(fighter);
		assertEquals(Missions.Result.GIVEN, Missions.give(state, CATALOG, fighter, Mission.Kind.INTERCEPT, home, tick));
		Craft raider = plane(enemy, BOMBER, Missions.ALARM + 200, 160);
		Missions.step(state, CATALOG, 20);
		assertEquals(Manoeuvre.WAIT, fighter.mission.manoeuvre());
		raider.motion = CraftMotion.at(new Vec3d(home.centre.x() + Missions.ALARM + 200, 160, home.centre.z()), 0);
		look(FLAT);
		Missions.step(state, CATALOG, 20);
		assertEquals(Manoeuvre.TAKE_OFF, fighter.mission.manoeuvre());
	}

	private static void airfield(Village village) {
		build(village, FIELD, Effects.NONE.with(Works.airfield(RUNWAY)));
		Citizen pilot = village.citizens.getFirst();
		pilot.job = Job.STAFF;
		pilot.workplaceId = FIELD;
		village.stockpile = new Stockpile(100_000);
		village.stockpile.add(Goods.FUEL, 1000);
		village.stockpile.add(Goods.LIGHT_AMMUNITION, 1000);
	}

	@Test
	void clientGetsNoHiddenContact() {
		AirDrop.Ground mountain = mountainAt(home.centre.x() + 400, home.centre.x() + 500, 180);
		plane(enemy, BOMBER, 800, 100);
		Craft seen = plane(enemy, BOMBER, 300, 160);
		look(mountain);
		assertEquals(List.of(new ViewPart.ContactRow((int) seen.motion.position().x(),
			(int) seen.motion.position().z(), Domain.AIR)), RadarViews.radar(state, own.id).contacts());
		assertEquals(List.of(), RadarViews.radar(state, enemy.id).contacts());
	}

	@Test
	void contactsAreSaved() {
		plane(enemy, BOMBER, 1000, 160);
		look(FLAT);
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE,
			StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow()).getOrThrow();
		assertEquals(Radar.contacts(state, own.id), Radar.contacts(loaded, own.id));
		assertEquals(state.military, state.military.copy());
	}
}
