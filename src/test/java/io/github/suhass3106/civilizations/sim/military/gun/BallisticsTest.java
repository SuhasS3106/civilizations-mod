package io.github.suhass3106.civilizations.sim.military.gun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.WeaponCodecsTest;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class BallisticsTest {
	private static final GunStats MUSKET = WeaponCodecsTest.musket();
	private static final Vec3d EYE = new Vec3d(0, 100, 0);
	private static final Vec3d EAST = new Vec3d(1, 0, 0);

	private static Bullet flat() {
		return new Bullet(1, 1, MUSKET.id(), EYE, EAST.scale(MUSKET.speed()), 0, 0);
	}

	private static double dropAt(double distance) {
		Bullet bullet = flat();
		while (bullet.position().x() < distance) {
			bullet = Ballistics.step(bullet, MUSKET);
		}
		return EYE.y() - bullet.position().y();
	}

	private static double degreesFrom(Vec3d look, Bullet bullet) {
		double cosine = look.normalize().dot(bullet.velocity().normalize());
		return Math.toDegrees(Math.acos(Math.min(1, cosine)));
	}

	@Test
	void fullDamageInTheGoodRange() {
		assertEquals(14, Ballistics.damageAt(MUSKET, 0));
		assertEquals(14, Ballistics.damageAt(MUSKET, 60));
	}

	@Test
	void halfDamageAtTwoTimesTheRange() {
		assertEquals(10.5, Ballistics.damageAt(MUSKET, 90), 1e-9);
		assertEquals(7, Ballistics.damageAt(MUSKET, 120), 1e-9);
		assertEquals(7, Ballistics.damageAt(MUSKET, 200), 1e-9);
	}

	@Test
	void bulletFallsAtALongDistance() {
		assertTrue(dropAt(30) < 0.5, "drop at 30 blocks: " + dropAt(30));
		assertTrue(dropAt(60) > 1.5, "drop at 60 blocks: " + dropAt(60));
	}

	@Test
	void sameSeedGivesTheSameSpread() {
		List<Bullet> first = Ballistics.fire(MUSKET, EYE, EAST, false, new SplittableRandom(5));
		assertEquals(first, Ballistics.fire(MUSKET, EYE, EAST, false, new SplittableRandom(5)));
	}

	@Test
	void spreadStaysInItsCone() {
		SplittableRandom random = new SplittableRandom(1);
		for (Vec3d look : List.of(EAST, Vec3d.UP, Vec3d.UP.scale(-1), new Vec3d(3, -2, 5))) {
			double widest = 0;
			for (int i = 0; i < 1000; i++) {
				Bullet aimed = Ballistics.fire(MUSKET, EYE, look, true, random).getFirst();
				Bullet hip = Ballistics.fire(MUSKET, EYE, look, false, random).getFirst();
				assertTrue(degreesFrom(look, aimed) <= MUSKET.spreadAimed() + 1e-3);
				assertTrue(degreesFrom(look, hip) <= MUSKET.spreadHip() + 1e-3);
				assertEquals(MUSKET.speed(), hip.velocity().length(), 1e-9);
				widest = Math.max(widest, degreesFrom(look, hip));
			}
			assertTrue(widest > MUSKET.spreadHip() / 2, "the spread is used: " + widest);
		}
	}

	@Test
	void bulletEndsAfterFourTimesTheRange() {
		Bullet bullet = flat();
		while (!Ballistics.spent(bullet, MUSKET)) {
			assertTrue(bullet.travelled() < 240);
			bullet = Ballistics.step(bullet, MUSKET);
		}
		assertTrue(bullet.travelled() >= 240);
		assertTrue(bullet.age() <= Ballistics.lifeTicks(MUSKET));
		assertFalse(Ballistics.spent(flat(), MUSKET));
	}
}
