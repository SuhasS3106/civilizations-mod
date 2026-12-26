package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.brain.Brain;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.brain.Network;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Arms;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Foe;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Way;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

final class SquadMindSensesTest {
	private static final SoldierId SELF = new SoldierId(1, 1);
	private static final SoldierId FRIEND = new SoldierId(1, 2);
	private static final Vec3d EAST = new Vec3d(12, 0, 0);

	private static final SquadGround WALL_AT_FIVE = new SquadGround() {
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
			return 0;
		}

		@Override
		public boolean hides(Vec3d place, Vec3d danger, double height) {
			return place.x() < -4;
		}
	};

	private static Squad squad(Order order) {
		Squad squad = new Squad(1, "test_unit", order);
		Soldier self = new Soldier(SELF, "test_unit");
		self.healthPart = 0.8;
		self.combat = CombatValues.UNARMED;
		Soldier friend = new Soldier(FRIEND, "test_unit");
		friend.position = new Vec3d(4, 0, 0);
		friend.healthPart = 0.2;
		squad.members.add(self);
		squad.members.add(friend);
		return squad;
	}

	private static NetworkMind.Around around(Squad squad, boolean looksForCover) {
		List<Enemy> foes = List.of(Enemy.normal(20, new Vec3d(0, 0, 30), 1), Enemy.normal(10, EAST, 1));
		return SoldierSenses.of(squad, squad.members.getFirst(), SquadPlan.nothing(squad.order, Vec3d.ZERO), foes,
			OptionalInt.empty(), WALL_AT_FIVE, looksForCover, true, 0, id -> id == 10);
	}

	private static Brain always(ActionKind kind) {
		int[] layers = BrainLevel.VETERAN.layers(Brain.OUTPUTS);
		float[] weights = new float[Network.size(layers)];
		int lastLayer = weights.length - Brain.OUTPUTS * (layers[layers.length - 2] + 1);
		weights[lastLayer + kind.ordinal() * (layers[layers.length - 2] + 1)] = 1;
		return new Brain(BrainLevel.VETERAN, new Network(layers, weights));
	}

	private static SoldierAction decide(ActionKind kind, Squad squad, boolean danger, boolean shield, boolean wayBack) {
		Way way = new Way(SoldierView.PathState.GOOD, 0, 1, false, false, false, false, wayBack);
		SoldierView view = new SoldierView(SELF, Senses.NONE, Vec3d.ZERO, 0, danger, new Arms(true, false, shield), way,
			OptionalInt.empty(), List.of(new Foe(10, EAST, false, false, true)), true, false, false);
		return new NetworkMind(new RuleMind(), always(kind), around(squad, true), Optional.empty())
			.decide(view, SquadPlan.nothing(squad.order, Vec3d.ZERO));
	}

	@Test
	void sensesAreRelativeToTheNearestFoe() {
		Senses senses = around(squad(Order.hold(Vec3d.ZERO)), true).senses();
		assertEquals(12 / 64.0, senses.foes().getFirst().distance(), 1e-9);
		assertEquals(1, senses.foes().getFirst().forward(), 1e-9);
		assertEquals(1, senses.foes().getFirst().aimsAtMe());
		assertEquals(1, senses.foes().get(1).right(), 1e-9);
		assertEquals(1, senses.friends().inLineOfFire());
		assertEquals(1, senses.friends().needHelp());
		assertEquals(1, senses.duty().hold());
		assertEquals(5 / 8.0, senses.land().coverDistance(), 1e-9);
	}

	@Test
	void networkSelectsTheActionOfTheSoldier() {
		Squad squad = squad(Order.hold(Vec3d.ZERO));
		assertEquals(new SoldierAction.TakeClaim(10), decide(ActionKind.ATTACK, squad, false, false, true));
		assertEquals(new SoldierAction.RaiseShield(), decide(ActionKind.BLOCK, squad, false, true, true));
		assertEquals(ActionKind.BACK, decide(ActionKind.BACK, squad, false, false, true).kind());
		assertTrue(decide(ActionKind.COVER, squad, false, false, true) instanceof SoldierAction.GoToPlace go
			&& go.place().x() < -4);
	}

	@Test
	void fixedRulesAreStrongerThanTheNetwork() {
		Squad squad = squad(Order.hold(Vec3d.ZERO));
		assertEquals(new SoldierAction.GetOut(), decide(ActionKind.ATTACK, squad, true, false, true));
		squad.strict = true;
		assertFalse(decide(ActionKind.BACK, squad, false, false, true) instanceof SoldierAction.FallBack);
		squad.strict = false;
		assertFalse(decide(ActionKind.BACK, squad, false, false, false) instanceof SoldierAction.FallBack);
		assertFalse(decide(ActionKind.BLOCK, squad, false, false, true) instanceof SoldierAction.RaiseShield);
	}

	@Test
	void coverNeedsABrainThatKnowsTheGround() {
		assertEquals(Optional.empty(), around(squad(Order.hold(Vec3d.ZERO)), false).cover());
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
