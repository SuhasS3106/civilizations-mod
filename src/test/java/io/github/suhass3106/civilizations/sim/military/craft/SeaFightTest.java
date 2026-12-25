package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SeaFightTest {
	private static final double BEST = 48;
	private static final int MINUTE = 1200;
	private static final CraftShape SHIP = CraftShape.of(TestCatalogs.real().unit("civilizations:sailing_warship")
		.orElseThrow());
	private static final CraftView ENEMY = CraftView.target(new Vec3d(0, 63, 200));
	private static final TestGround DEEP = TestGround.depths((x, z) -> 10);

	private CraftMotion motion = CraftMotion.at(new Vec3d(0, 63, 0), 0);

	private double distance() {
		return ENEMY.position().subtract(motion.position()).horizontalLength();
	}

	private Optional<GunSide> side() {
		return GunSide.of(motion.yaw(), Formations.yaw(motion.position(), ENEMY.position()));
	}

	private void sail(boolean left, boolean right, MotionGround ground, int ticks) {
		for (int i = 0; i < ticks; i++) {
			CraftView own = new CraftView(motion.position(), motion.yaw(), left, right);
			motion = SHIP.movement().step(motion, SeaFight.steer(motion, SeaFight.course(own, ENEMY, BEST)), SHIP.profile(),
				ground);
		}
	}

	@Test
	void warshipShowsItsSide() {
		sail(true, true, DEEP, MINUTE);
		assertTrue(side().isPresent(), "yaw " + motion.yaw() + " at " + motion.position());
	}

	@Test
	void warshipShowsTheSideThatIsLoaded() {
		sail(true, false, DEEP, MINUTE);
		assertEquals(Optional.of(GunSide.LEFT), side());
		sail(false, true, DEEP, MINUTE);
		assertEquals(Optional.of(GunSide.RIGHT), side());
	}

	@Test
	void warshipKeepsItsBestRange() {
		sail(true, true, DEEP, MINUTE);
		double nearest = distance();
		double farthest = distance();
		for (int i = 0; i < 2 * MINUTE; i++) {
			sail(true, true, DEEP, 1);
			nearest = Math.min(nearest, distance());
			farthest = Math.max(farthest, distance());
		}
		assertTrue(nearest > BEST * 0.6 && farthest < BEST * 1.4, nearest + " to " + farthest);
	}

	@Test
	void shipWithoutLoadedGunsTurnsAway() {
		sail(true, true, DEEP, MINUTE);
		double before = distance();
		sail(false, false, DEEP, MINUTE);
		assertTrue(distance() > before + 100, before + " to " + distance());
	}

	@Test
	void warshipDoesNotEnterWaterOfDepth2() {
		TestGround bank = TestGround.depths((x, z) -> z > 100 ? 2 : 10);
		for (int i = 0; i < 2 * MINUTE; i++) {
			sail(true, true, bank, 1);
			Vec3d half = Heading.forward(motion.yaw(), 0).scale(SHIP.length() / 2.0);
			assertTrue(motion.position().add(half).z() <= 100.5 && motion.position().subtract(half).z() <= 100.5,
				"tick " + i + " at " + motion);
		}
	}
}
