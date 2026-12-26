package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FarBulletsTest {
	private static Fighter fighter() {
		Squad squad = new Squad(1, "civilizations:soldier", Order.of(Order.HOLD, new OrderTarget.Place(Vec3d.ZERO), Order.Giver.NOBODY, 0L));
		Soldier soldier = new Soldier(new SoldierId(1, 1), "civilizations:soldier");
		soldier.combat = new CombatValues(20.0, 4.0, 20, 2.0, "", 0.0, 0.0, 0.0, 0, 0, false);
		return Fighter.soldier(squad, soldier, new Dice(1L, 0L, 0L), Optional.empty());
	}

	@Test
	void threeBulletsInBurstTakeFullDamage() {
		Fighter f = fighter();
		f.takeBullet(3.5, 0, false);
		f.takeBullet(3.5, 3, false);
		f.takeBullet(3.5, 6, false);
		assertEquals(9.5, f.soldier.healthPart * 20.0, 1e-6);
	}

	@Test
	void twoEqualMeleeBlowsCountOnce() {
		Fighter f = fighter();
		f.take(new Hit(3.5, true, 0), false);
		f.take(new Hit(3.5, true, 3), false);
		assertEquals(16.5, f.soldier.healthPart * 20.0, 1e-6);
	}

	@Test
	void bulletAfterProtectionStartsNewTotal() {
		Fighter f = fighter();
		f.takeBullet(3.5, 0, false);
		f.takeBullet(3.5, 12, false);
		assertEquals(13.0, f.soldier.healthPart * 20.0, 1e-6);
	}
}
