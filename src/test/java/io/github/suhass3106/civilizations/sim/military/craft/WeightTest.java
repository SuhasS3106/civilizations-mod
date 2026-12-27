package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class WeightTest {
	private static final CraftControl AHEAD = new CraftControl(1, 0, 0, 0, false);
	private static final CraftControl BACK = new CraftControl(-1, 0, 0, 0, false);
	private static final CraftControl BRAKE = new CraftControl(0, 0, 0, 0, true);
	private static final CraftControl NOTHING = new CraftControl(0, 0, 0, 0, false);
	private static final CraftControl RIGHT = new CraftControl(0, 1, 0, 0, false);

	private static CraftShape shape(String unit) {
		return CraftShape.of(TestCatalogs.real().unit("civilizations:" + unit).orElseThrow());
	}

	private static CraftMotion after(CraftShape shape, double speed, CraftControl control, int ticks) {
		Movement movement = shape.movement();
		CraftMotion now = new CraftMotion(Vec3d.ZERO, 0, 0, 0, speed);
		for (int tick = 0; tick < ticks; tick++) {
			now = movement.step(now, control, shape.profile(), TestGround.flat());
		}
		return now;
	}

	@Test
	void battleTankNeedsFourSecondsToFullSpeed() {
		CraftShape tank = shape("battle_tank");
		assertTrue(after(tank, 0, AHEAD, 70).speed() < 0.45);
		assertEquals(0.5, after(tank, 0, AHEAD, 80).speed(), 1e-9);
	}

	@Test
	void battleTankStopsInTwoSeconds() {
		CraftShape tank = shape("battle_tank");
		assertTrue(after(tank, 0.5, BRAKE, 35).speed() > 0);
		assertEquals(0, after(tank, 0.5, BRAKE, 40).speed(), 1e-9);
	}

	@Test
	void backwardsKeyBrakesAndNoKeyRollsOut() {
		CraftShape tank = shape("battle_tank");
		assertEquals(after(tank, 0.5, BRAKE, 20).speed(), after(tank, 0.5, BACK, 20).speed(), 1e-9);
		assertEquals(0.25, after(tank, 0.5, NOTHING, 40).speed(), 1e-9);
	}

	@Test
	void heavyTankTurnsSlowlyAtTheStart() {
		CraftShape tank = shape("battle_tank");
		double first = after(tank, 0, RIGHT, 1).yaw();
		double full = after(tank, 0, RIGHT, 21).yaw() - after(tank, 0, RIGHT, 20).yaw();
		assertTrue(first < tank.turnDegrees() / 3, "the first tick turns " + first);
		assertEquals(tank.turnDegrees(), full, 1e-9);
	}

	@Test
	void armouredCarHasEightBlocksEachSecond() {
		assertEquals(0.4, after(shape("armoured_car"), 0, AHEAD, 100).speed(), 1e-9);
	}

	@Test
	void heavierVehiclesNeedMoreTime() {
		assertEquals(Weight.HEAVY, shape("tank").weight());
		assertEquals(Weight.HEAVY, shape("armoured_train").weight());
		assertEquals(Weight.MEDIUM, shape("truck").weight());
		assertEquals(Weight.LIGHT, shape("armoured_car").weight());
	}
}
