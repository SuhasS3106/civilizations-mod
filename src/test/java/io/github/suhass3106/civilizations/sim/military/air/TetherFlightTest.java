package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.TetherMovement;
import io.github.suhass3106.civilizations.sim.military.news.SquadSight;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class TetherFlightTest {
	private static final String BALLOON = "civilizations:balloon";
	private static final String HELICOPTER = "civilizations:helicopter";
	private static final UnitType TYPE = AirScene.CATALOG.unit(BALLOON).orElseThrow();
	private static final Vec3d WINCH = new Vec3d(14, 4, 10);
	private static final RunwayPlan SITE = new RunwayPlan(WINCH, WINCH, List.of(WINCH), true);
	private static final RunwayPlan PAD = new RunwayPlan(WINCH, WINCH, List.of(WINCH));
	private static final double GROUND = 64;
	private static final int LONGEST = 2000;
	private static final MotionGround PLAIN = new MotionGround() {
		@Override
		public double height(double x, double z) {
			return GROUND;
		}

		@Override
		public double waterDepth(double x, double z) {
			return 0;
		}

		@Override
		public boolean ready(int chunkX, int chunkZ) {
			return true;
		}
	};

	private final AirScene scene = new AirScene(SITE);
	private final Craft balloon = scene.craft(scene.own, BALLOON);

	private void step() {
		TetherFlight.step(scene.state, AirScene.CATALOG, scene.tick);
		scene.step();
	}

	private static CraftMotion fly(CraftMotion motion, double nosePitch, int ticks) {
		CraftMotion now = motion;
		for (int i = 0; i < ticks; i++) {
			now = new TetherMovement().step(now, new CraftControl(1, 1, 0, nosePitch, false),
				CraftShape.of(TYPE).profile(), PLAIN);
		}
		return now;
	}

	@Test
	void balloonStaysOnItsRope() {
		CraftMotion up = fly(CraftMotion.at(new Vec3d(5, GROUND, 9), 0), -90, LONGEST);
		assertEquals(new Vec3d(5, GROUND + TetherMovement.ROPE, 9), up.position());
		assertEquals(new Vec3d(5, GROUND, 9), fly(up, 90, LONGEST).position());
	}

	@Test
	void balloonRisesInAWarAndStaysUp() {
		step();
		assertNotNull(balloon.mission);
		for (int i = 0; i < 50; i++) {
			step();
		}
		assertEquals(Manoeuvre.CRUISE, balloon.mission.manoeuvre());
		assertTrue(balloon.motion.position().y() >= GROUND + TetherMovement.ROPE);
	}

	@Test
	void balloonComesDownInAStormAndRisesAfterIt() {
		for (int i = 0; i < 5; i++) {
			step();
		}
		scene.state.military.storm = true;
		for (int i = 0; i < 5; i++) {
			step();
		}
		assertNull(balloon.mission);
		assertTrue(balloon.motion.position().y() < GROUND + TetherMovement.ROPE / 2);
		scene.state.military.storm = false;
		step();
		assertNotNull(balloon.mission);
	}

	@Test
	void hitBalloonComesDown() {
		for (int i = 0; i < 5; i++) {
			step();
		}
		balloon.partHealth.put(CraftParts.BODY, 0.2);
		scene.step();
		scene.step();
		assertTrue(balloon.mission == null || !balloon.mission.manoeuvre().goesOut());
	}

	@Test
	void balloonStaysDownInPeace() {
		scene.state.military.wars.clear();
		step();
		assertNull(balloon.mission);
	}

	@Test
	void onlyOneBalloonOfATownIsUp() {
		Craft second = scene.craft(scene.own, BALLOON);
		step();
		assertNotNull(balloon.mission);
		assertNull(second.mission);
	}

	@Test
	void balloonNeedsASiteWithARope() {
		AirScene pads = new AirScene(PAD);
		Craft lost = pads.craft(pads.own, BALLOON);
		TetherFlight.step(pads.state, AirScene.CATALOG, 0);
		assertNull(lost.mission);
		UnitType helicopter = AirScene.CATALOG.unit(HELICOPTER).orElseThrow();
		assertTrue(Airfield.in(pads.home).allMatch(field -> field.holds(helicopter)));
		assertFalse(Airfield.in(scene.home).anyMatch(field -> field.holds(helicopter)));
	}

	@Test
	void balloonSpotsForTheGuns() {
		for (int i = 0; i < 5; i++) {
			step();
		}
		Vec3d under = balloon.motion.position();
		Vec3d far = under.add(new Vec3d(SquadSight.SCOUT_DISTANCE * 2 - 2, 0, 0));
		assertEquals(1, SquadSight.spotters(scene.state, AirScene.CATALOG, scene.own.id, far).size());
		assertTrue(SquadSight.spotters(scene.state, AirScene.CATALOG, scene.own.id, far.add(new Vec3d(4, 0, 0)))
			.isEmpty());
		assertTrue(SquadSight.spotters(scene.state, AirScene.CATALOG, scene.enemy.id, under).isEmpty());
	}
}
