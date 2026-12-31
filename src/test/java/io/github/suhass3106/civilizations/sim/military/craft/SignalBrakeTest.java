package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections.Red;
import org.junit.jupiter.api.Test;

class SignalBrakeTest {
	private static final Red AHEAD = new Red(true, false);
	private static final CraftControl FORWARD = new CraftControl(1, 0, 0, 0, false);
	private static final CraftControl BACK = new CraftControl(-1, 0, 0, 0, false);
	private static final CraftControl NOTHING = new CraftControl(0, 0, 0, 0, false);

	private final SignalBrake brake = new SignalBrake();

	private static CraftMotion speed(double speed) {
		return new CraftMotion(Vec3d.ZERO, 0, 0, 0, speed);
	}

	@Test
	void aRedSignalBrakesButNotInTheOtherDirection() {
		assertTrue(SignalBrake.obey(FORWARD, speed(0.5), AHEAD).brake());
		assertTrue(SignalBrake.obey(FORWARD, speed(0), AHEAD).brake());
		assertEquals(BACK, SignalBrake.obey(BACK, speed(0), AHEAD));
		assertEquals(FORWARD, SignalBrake.obey(FORWARD, speed(0.5), Red.NONE));
	}

	@Test
	void aPlayerReleasesTheBrakeWithASecondPress() {
		assertTrue(brake.control(FORWARD, speed(0.5), AHEAD).brake());
		assertTrue(brake.control(FORWARD, speed(0), AHEAD).brake());
		assertTrue(brake.holds());
		brake.control(NOTHING, speed(0), AHEAD);
		assertEquals(FORWARD, brake.control(FORWARD, speed(0), AHEAD));
		assertEquals(FORWARD, brake.control(FORWARD, speed(0.3), AHEAD));
		assertFalse(brake.holds());
	}

	@Test
	void theBrakeWorksAgainAtTheNextSignal() {
		aPlayerReleasesTheBrakeWithASecondPress();
		brake.control(FORWARD, speed(0.5), Red.NONE);
		assertTrue(brake.control(FORWARD, speed(0.5), AHEAD).brake());
	}

	@Test
	void aPressWhileTheTrainStillMovesDoesNotReleaseTheBrake() {
		brake.control(FORWARD, speed(0.5), AHEAD);
		brake.control(NOTHING, speed(0.4), AHEAD);
		assertTrue(brake.control(FORWARD, speed(0.3), AHEAD).brake());
	}
}
