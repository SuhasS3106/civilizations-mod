package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Kind;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Arms;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Foe;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Way;
import io.github.suhass3106.civilizations.sim.military.type.Loadout;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GunMindTest {
	private static final int FOE = 7;
	private static final Vec3d HOME = new Vec3d(0, 0, -60);
	private static final CombatValues MUSKET = TestCatalogs.real().combat("civilizations:musketeer");
	private static final Loadout LOADOUT = Loadout.of(TestCatalogs.real(), "civilizations:musketeer");

	private static SoldierAction decide(Arms arms, double distance, boolean friendInFront) {
		Foe foe = new Foe(FOE, new Vec3d(0, 0, distance), distance <= 2, false, true);
		SoldierView view = new SoldierView(new SoldierId(1, 2), Senses.NONE, Vec3d.ZERO, 0, false, arms, Way.OPEN,
			OptionalInt.of(FOE), List.of(foe), true, friendInFront, false);
		return new RuleMind().decide(view, SquadPlan.nothing(Order.hold(Vec3d.ZERO), HOME));
	}

	private static Arms arms(boolean ready, boolean loaded, boolean bayonetReady, boolean mayThrow) {
		return new Arms(ready, loaded, false, true, bayonetReady, LOADOUT.range(), mayThrow);
	}

	private static Squad squad(int count, String formation) {
		Order order = new Order(Order.HOLD, new OrderTarget.Place(Vec3d.ZERO), formation, Order.Limits.NORMAL,
			Order.Giver.NOBODY, 0);
		Squad squad = new Squad(1, "", order);
		for (int i = 0; i < count; i++) {
			Soldier soldier = new Soldier(new SoldierId(1, i), "");
			soldier.combat = MUSKET;
			soldier.ammunition = 5;
			soldier.position = new Vec3d(i, 0, 0);
			squad.members.add(soldier);
		}
		return squad;
	}

	@Test
	void musketeerFiresFarAndHoldsFireBehindAFriend() {
		assertEquals(new SoldierAction.Shoot(FOE), decide(arms(true, true, true, false), 50, false));
		assertInstanceOf(SoldierAction.GoToPlace.class, decide(arms(true, true, true, false), 50, true));
		assertInstanceOf(SoldierAction.Watch.class, decide(arms(false, true, true, false), 50, false));
	}

	@Test
	void musketeerStandsAndUsesTheBayonet() {
		assertEquals(new SoldierAction.Hit(FOE), decide(arms(true, true, true, false), 1.5, false));
		assertEquals(new SoldierAction.Hit(FOE), decide(arms(false, true, true, false), 1.5, false));
		assertInstanceOf(SoldierAction.Watch.class, decide(arms(true, true, false, false), 1.5, false));
	}

	@Test
	void emptyMusketeerCharges() {
		assertInstanceOf(SoldierAction.GoToSlot.class, decide(arms(true, false, true, false), 9, false));
		assertEquals(new SoldierAction.Hit(FOE), decide(arms(false, false, true, false), 1.5, false));
	}

	@Test
	void grenadeComesBeforeTheShot() {
		assertEquals(new SoldierAction.Throw(FOE), decide(arms(true, true, true, true), 10, false));
	}

	@Test
	void lineWaitsUntilAllAreLoaded() {
		Volley volley = new Volley();
		Squad squad = squad(4, Formations.LINE);
		squad.members.getLast().attackCooldown = 12;
		assertFalse(volley.mayFire(squad, 100));
		squad.members.getLast().attackCooldown = 0;
		assertTrue(volley.mayFire(squad, 101));
		squad.members.getFirst().attackCooldown = 70;
		assertTrue(volley.mayFire(squad, 105));
		assertFalse(volley.mayFire(squad, 130));
	}

	@Test
	void lineDoesNotWaitForever() {
		Volley volley = new Volley();
		Squad squad = squad(4, Formations.LINE);
		squad.members.getLast().attackCooldown = 500;
		for (long tick = 0; tick < Volley.LONGEST_WAIT; tick++) {
			assertFalse(volley.mayFire(squad, tick));
		}
		assertTrue(volley.mayFire(squad, Volley.LONGEST_WAIT));
	}

	@Test
	void otherFormationsFireFreely() {
		Squad squad = squad(4, Formations.LOOSE);
		squad.members.getLast().attackCooldown = 12;
		assertTrue(new Volley().mayFire(squad, 100));
	}

	@Test
	void looseFormationAgainstGuns() {
		assertEquals(4, nearestNeighbour(places(new Kind(false, false, false, true, false, false, true), "")), 1e-6);
		assertEquals(1.5, nearestNeighbour(places(new Kind(false, false, false, true), "")), 1e-6);
		assertEquals(1.5, nearestNeighbour(places(new Kind(false, false, false, true, false, false, true),
			Formations.LINE)), 1e-6);
	}

	private static List<Vec3d> places(Kind kind, String formation) {
		KnownEnemies enemies = new KnownEnemies();
		enemies.see(new Enemy(FOE, new Vec3d(0, 0, 20), 0, 1, kind, 0));
		SquadPlan plan = new SquadMind(new EnemyClaims(), HOME).plan(squad(6, formation), enemies, new Meadow(), 0);
		return Map.copyOf(plan.places()).values().stream().toList();
	}

	private static double nearestNeighbour(List<Vec3d> places) {
		return places.stream().flatMapToDouble(one -> places.stream().filter(other -> !other.equals(one))
			.mapToDouble(other -> other.subtract(one).length())).min().orElseThrow();
	}

	private record Meadow() implements SquadGround {
		@Override
		public boolean canStand(Vec3d place) {
			return true;
		}

		@Override
		public boolean narrow(Vec3d place) {
			return Set.of().contains(place);
		}

		@Override
		public double height(Vec3d place) {
			return 0;
		}
	}
}
