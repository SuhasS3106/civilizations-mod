package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Kind;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SquadMindSensesTest {
	private static final SquadGround FLAT = new SquadGround() {
		@Override
		public boolean canStand(Vec3d place) {
			return true;
		}

		@Override
		public boolean narrow(Vec3d place) {
			return false;
		}

		@Override
		public double height(Vec3d place) {
			return 64;
		}
	};

	@Test
	void sensesUsesOnlyEnemiesInSight() {
		Squad squad = new Squad(1, "test_unit", Order.hold(Vec3d.ZERO));
		Soldier s = new Soldier(new SoldierId(1, 1), "test_unit");
		s.healthPart = 0.8;
		s.position = Vec3d.ZERO;
		squad.members.add(s);

		KnownEnemies enemies = new KnownEnemies();
		Kind plain = new Kind(false, false, false, true, false, false, false);
		enemies.see(new Enemy(10, new Vec3d(12, 0, 0), 100, 0.9, plain, 0));
		enemies.see(new Enemy(20, new Vec3d(20, 0, 0), 1, 0.5, plain, 0));

		SquadMind mind = new SquadMind(new EnemyClaims(), Vec3d.ZERO);
		mind.useNetworks(true);
		mind.plan(squad, enemies, FLAT, 100);

		Senses sensed = mind.lastSenses();
		assertEquals(1, sensed.foes().size());
		assertTrue(sensed.self().health() > 0.7);
		assertTrue(Arrays.stream(sensed.inputs()).anyMatch(v -> v != 0.0));
	}

	@Test
	void soldierBrainSwitchSelectsBetweenRulesAndNetworks() {
		CivWorldState state = new CivWorldState();
		assertEquals("rules", PlaytestSwitch.SOLDIER_BRAIN.value(state));
		assertFalse(SquadMind.useNetworks(state));

		PlaytestSwitch.SOLDIER_BRAIN.set(state, "networks");
		assertTrue(SquadMind.useNetworks(state));

		PlaytestSwitch.SOLDIER_BRAIN.set(state, "rules");
		assertFalse(SquadMind.useNetworks(state));
	}
}
