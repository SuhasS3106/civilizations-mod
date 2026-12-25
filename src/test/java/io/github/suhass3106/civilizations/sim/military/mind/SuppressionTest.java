package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SuppressionTest {
	private static final long NOW = 1000;

	private static Squad squad(double experience) {
		Squad squad = new Squad(1, "", Order.hold(Vec3d.ZERO));
		Soldier soldier = new Soldier(new SoldierId(1, 1), "");
		soldier.experience = experience;
		squad.members.add(soldier);
		return squad;
	}

	private static Enemy enemy(int id, double x) {
		return Enemy.normal(id, new Vec3d(x, 0, 0), NOW);
	}

	@Test
	void bulletsNearASquadSuppressIt() {
		Squad squad = squad(0);
		assertEquals(0, Suppression.of(squad, NOW));
		Suppression.near(squad, 5, NOW);
		assertEquals(0.3, Suppression.of(squad, NOW), 1e-9);
		Suppression.near(squad, 100, NOW);
		assertEquals(Suppression.FULL, Suppression.of(squad, NOW));
		assertTrue(Suppression.stops(squad, NOW));
	}

	@Test
	void suppressionEndsAfterFiveSeconds() {
		Squad squad = squad(0);
		Suppression.near(squad, 100, NOW);
		assertEquals(0.5, Suppression.of(squad, NOW + 50), 1e-9);
		assertFalse(Suppression.stops(squad, NOW + 50));
		assertEquals(0, Suppression.of(squad, NOW + 100));
	}

	@Test
	void suppressedSquadIsSlowerAndLessAccurate() {
		Squad squad = squad(0);
		assertEquals(1, Suppression.speed(squad, NOW));
		assertEquals(1, Suppression.spread(squad, NOW));
		Suppression.near(squad, 100, NOW);
		assertEquals(0.5, Suppression.speed(squad, NOW), 1e-9);
		assertEquals(2.5, Suppression.spread(squad, NOW), 1e-9);
	}

	@Test
	void veteranSquadIsLessSuppressed() {
		Squad recruits = squad(0);
		Squad veterans = squad(1000);
		Suppression.near(recruits, 5, NOW);
		Suppression.near(veterans, 5, NOW);
		assertTrue(Suppression.of(veterans, NOW) < Suppression.of(recruits, NOW));
	}

	@Test
	void machineGunMovesFromTargetToTarget() {
		List<Enemy> inSight = List.of(enemy(1, 0), enemy(2, 3), enemy(3, 6), enemy(4, 40));
		List<Integer> hit = IntStream.range(0, 4).map(shot -> Sweep.targets(enemy(1, 0), inSight, shot).getFirst())
			.boxed().toList();
		assertEquals(List.of(1, 2, 3, 1), hit);
	}

	@Test
	void sweepWithNobodyInSightKeepsTheClaim() {
		assertEquals(List.of(7), Sweep.targets(enemy(7, 0), List.of(), 3));
	}
}
