package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Kind;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SquadMindTest {
	private static final Vec3d HOME = new Vec3d(0, 0, -60);
	private static final CombatValues SWORD = new CombatValues(20, 6, 20, 2, "", 0, 0, 0, 0, 0, false);
	private static final CombatValues BOW = new CombatValues(20, 5, 40, 16, "", 0, 0, 0, 0, 0, false);

	private final SquadMind mind = new SquadMind(new EnemyClaims(), HOME);
	private final KnownEnemies enemies = new KnownEnemies();
	private TestGround ground = new TestGround(Set.of(), Set.of());

	private record TestGround(Set<Integer> wallsAtX, Set<Vec3d> doors) implements SquadGround {
		@Override
		public boolean canStand(Vec3d place) {
			return !wallsAtX.contains((int) Math.floor(place.x()));
		}

		@Override
		public boolean narrow(Vec3d place) {
			return doors.contains(place);
		}

		@Override
		public double height(Vec3d place) {
			return 0;
		}
	}

	private static Vec3d at(double x, double z) {
		return new Vec3d(x, 0, z);
	}

	private static Squad squad(int count, Order order) {
		Squad squad = new Squad(1, "", order);
		for (int i = 0; i < count; i++) {
			Soldier soldier = new Soldier(new SoldierId(1, i), "");
			soldier.combat = SWORD;
			soldier.position = at(i, 0);
			squad.members.add(soldier);
		}
		squad.leader = count == 0 ? null : squad.members.getFirst().id;
		return squad;
	}

	private static Order hold(Vec3d place) {
		return Order.hold(place);
	}

	private void see(int id, Vec3d place, long tick) {
		enemies.see(Enemy.normal(id, place, tick));
	}

	private static long claimsOn(SquadPlan plan, int enemy) {
		return plan.claims().values().stream().filter(claimed -> claimed == enemy).count();
	}

	@Test
	void sixSoldiersAndThreeEnemiesGiveTwoClaimsEach() {
		Squad squad = squad(6, hold(at(0, 0)));
		for (int id = 1; id <= 3; id++) {
			see(id, at(id * 2, 8), 0);
		}
		SquadPlan plan = mind.plan(squad, enemies, ground, 0);
		for (int id = 1; id <= 3; id++) {
			assertEquals(2, claimsOn(plan, id));
		}
		assertEquals(SquadReport.State.FIGHTING, squad.report.state());
	}

	@Test
	void deadEnemyReleasesClaimsAtOnce() {
		Squad squad = squad(4, hold(at(0, 0)));
		see(1, at(0, 5), 0);
		see(2, at(3, 5), 0);
		mind.plan(squad, enemies, ground, 0);
		mind.claims().dead(1);
		assertEquals(0, mind.claims().count(1));
		assertEquals(2, mind.claims().count(2));
	}

	@Test
	void strongEnemyGetsTwoMoreClaims() {
		Squad squad = squad(6, hold(at(0, 0)));
		enemies.see(new Enemy(1, at(0, 5), 0, 1, new Kind(true, false, false, false), 0));
		assertEquals(4, claimsOn(mind.plan(squad, enemies, ground, 0), 1));
		assertEquals(2, EnemyClaims.max(20, false));
		assertEquals(1, EnemyClaims.max(5, false));
	}

	@Test
	void ridersPassTheSpearsAndStrikeTheArchers() {
		enemies.see(new Enemy(1, at(0, 4), 0, 1, new Kind(false, false, false, false, false, true), 0));
		see(2, at(0, 8), 0);
		enemies.see(new Enemy(3, at(0, 12), 0, 1, new Kind(false, false, false, true), 0));
		Squad onFoot = squad(1, hold(at(0, 0)));
		assertEquals(1, claimsOn(mind.plan(onFoot, enemies, ground, 0), 1));
		Squad riders = squad(1, hold(at(0, 0)));
		riders.members.forEach(soldier -> soldier.rides = true);
		assertEquals(1, claimsOn(new SquadMind(new EnemyClaims(), HOME).plan(riders, enemies, ground, 0), 3));
	}

	@Test
	void archersShareAHeroAndSwordsmenDoNot() {
		Kind hero = new Kind(true, false, false, false, true);
		enemies.see(new Enemy(1, at(0, 14), 0, 1, hero, 0));
		see(2, at(0, 5), 0);
		Squad archers = squad(8, hold(at(0, 0)));
		archers.members.forEach(soldier -> soldier.combat = BOW);
		assertEquals(8, claimsOn(mind.plan(archers, enemies, ground, 0), 1));
		Squad swords = squad(8, hold(at(0, 0)));
		assertEquals(4, claimsOn(new SquadMind(new EnemyClaims(), HOME).plan(swords, enemies, ground, 0), 1));
	}

	@Test
	void almostEqualEnemiesCauseNoChange() {
		Squad squad = squad(1, hold(at(0, 0)));
		see(1, at(0, 8), 0);
		see(2, at(0, 9), 0);
		assertEquals(1, claimsOn(mind.plan(squad, enemies, ground, 0), 1));
		for (int tick = 10; tick <= 100; tick += 10) {
			see(1, at(0, tick % 20 == 0 ? 8 : 9), tick);
			see(2, at(0, tick % 20 == 0 ? 9 : 8), tick);
			assertEquals(1, claimsOn(mind.plan(squad, enemies, ground, tick), 1));
		}
	}

	@Test
	void swordsmanTurnsToAMuchNearerEnemy() {
		Squad squad = squad(1, hold(at(0, 0)));
		see(1, at(0, 7), 0);
		assertEquals(1, claimsOn(mind.plan(squad, enemies, ground, 0), 1));
		see(1, at(0, 7), 10);
		see(2, at(0, 3), 10);
		assertEquals(1, claimsOn(mind.plan(squad, enemies, ground, 10), 2));
	}

	@Test
	void archerKeepsItsTargetWhenAnotherIsALittleNearer() {
		Squad squad = squad(1, hold(at(0, 0)));
		squad.members.forEach(soldier -> soldier.combat = BOW);
		see(1, at(0, 7), 0);
		assertEquals(1, claimsOn(mind.plan(squad, enemies, ground, 0), 1));
		see(1, at(0, 7), 10);
		see(2, at(0, 3), 10);
		assertEquals(1, claimsOn(mind.plan(squad, enemies, ground, 10), 1));
	}

	@Test
	void squadsOfOneSideShareClaims() {
		EnemyClaims shared = new EnemyClaims();
		see(1, at(0, 5), 0);
		Squad first = squad(3, hold(at(0, 0)));
		Squad second = new Squad(2, "", hold(at(0, 0)));
		Soldier soldier = new Soldier(new SoldierId(2, 1), "");
		soldier.combat = SWORD;
		second.members.add(soldier);
		assertEquals(2, claimsOn(new SquadMind(shared, HOME).plan(first, enemies, ground, 0), 1));
		assertEquals(0, claimsOn(new SquadMind(shared, HOME).plan(second, enemies, ground, 0), 1));
	}

	@Test
	void lastKnownPlaceKeepsItsAge() {
		see(1, at(0, 5), 100);
		Enemy lost = enemies.lost(150).getFirst();
		assertEquals(50, lost.age(150));
		assertEquals(at(0, 5), lost.place());
		enemies.forgetOld(100 + KnownEnemies.FORGET_TICKS + 1);
		assertTrue(enemies.isEmpty());
	}

	@Test
	void twoSoldiersSearchTheOthersHold() {
		Squad squad = squad(5, Order.of(Order.PATROL, new OrderTarget.Route(List.of()), Order.Giver.NOBODY, 0));
		see(1, at(0, 20), 0);
		SquadPlan plan = mind.plan(squad, enemies, ground, 50);
		assertEquals(2, plan.places().values().stream().filter(at(0, 20)::equals).count());
		assertEquals(at(4, 0), plan.places().get(new SoldierId(1, 4)));
		squad.members.getFirst().position = at(0, 18);
		mind.plan(squad, enemies, ground, 60);
		assertTrue(enemies.isEmpty());
	}

	@Test
	void badGroundMovesThePlace() {
		ground = new TestGround(Set.of(0), Set.of());
		List<Vec3d> places = Formations.places(Formations.LINE, 6, at(0.5, 0), 0, ground);
		assertEquals(6, new HashSet<>(places).size());
		assertTrue(places.stream().allMatch(ground::canStand));
	}

	@Test
	void doorGivesAnArcInside() {
		Vec3d door = at(0, 0);
		ground = new TestGround(Set.of(), Set.of(door));
		Squad squad = squad(5, hold(door));
		see(1, at(0, 12), 0);
		SquadPlan plan = mind.plan(squad, enemies, ground, 0);
		assertTrue(plan.places().values().stream().allMatch(place -> place.z() <= 0.01));
		assertTrue(plan.places().values().stream().allMatch(place -> place.length() >= 2.9));
	}

	@Test
	void retreatChangesHalves() {
		Squad squad = squad(4, Order.of(Order.RETREAT, new OrderTarget.Place(HOME), Order.Giver.NOBODY, 0));
		see(1, at(0, 5), 0);
		Set<SoldierId> first = mind.plan(squad, enemies, ground, 0).goingBack();
		see(1, at(0, 5), SquadMind.HALF_TICKS);
		Set<SoldierId> second = mind.plan(squad, enemies, ground, SquadMind.HALF_TICKS).goingBack();
		assertEquals(2, first.size());
		assertEquals(2, second.size());
		assertNotEquals(first, second);
	}

	@Test
	void brokenSquadRunsTogetherAndRecovers() {
		Squad squad = squad(4, hold(at(0, 0)));
		squad.morale = 10;
		see(1, at(0, 5), 0);
		assertEquals(4, mind.plan(squad, enemies, ground, 0).goingBack().size());
		for (int tick = 100; tick < 2000; tick += 10) {
			mind.plan(squad, enemies, ground, tick);
		}
		assertTrue(squad.morale > 40);
		assertTrue(mind.plan(squad, enemies, ground, 2000).goingBack().isEmpty());
	}

	@Test
	void woundedSoldierChangesPlace() {
		Squad squad = squad(3, hold(at(0, 0)));
		squad.members.getFirst().healthPart = 0.2;
		squad.members.get(1).healthPart = 0.2;
		see(1, at(0, 5), 0);
		SquadPlan plan = mind.plan(squad, enemies, ground, 0);
		assertTrue(plan.claims().containsKey(new SoldierId(1, 2)));
		assertEquals(2, plan.claims().size());
	}

	@Test
	void flexibleSquadReturnsToItsOrder() {
		Squad squad = squad(3, hold(at(0, 0)));
		see(1, at(0, 15), 0);
		assertFalse(mind.plan(squad, enemies, ground, 0).claims().isEmpty());
		enemies.forget(1);
		SquadPlan plan = mind.plan(squad, enemies, ground, 10);
		assertTrue(plan.claims().isEmpty());
		assertTrue(plan.places().values().stream().allMatch(place -> place.length() < 5));
		see(2, at(0, SquadMind.LEASH + 1), 20);
		assertTrue(mind.plan(squad, enemies, ground, 20).claims().isEmpty());
	}

	@Test
	void strictSquadHolds() {
		Squad squad = squad(3, hold(at(0, 0)));
		squad.strict = true;
		see(1, at(0, 8), 0);
		assertTrue(mind.plan(squad, enemies, ground, 0).claims().isEmpty());
		see(1, at(0, 2), 10);
		assertFalse(mind.plan(squad, enemies, ground, 10).claims().isEmpty());
	}

	@Test
	void unreachableEnemyIsReportedWithAReason() {
		Squad squad = squad(3, hold(at(0, 0)));
		see(1, at(0, 8), 0);
		mind.plan(squad, enemies, ground, 0);
		squad.members.forEach(soldier -> mind.cannotReach(soldier, enemies.get(1).orElseThrow(), 1));
		see(1, at(0, 8), 10);
		mind.plan(squad, enemies, ground, 10);
		assertEquals(SquadReport.cannot(SquadMind.NO_WAY), squad.report);
	}

	@Test
	void flyingPlayerCausesNoNewSearchFor200Ticks() {
		Squad squad = squad(1, hold(at(0, 0)));
		Kind flies = new Kind(true, false, true, false);
		enemies.see(new Enemy(1, at(0, 8), 0, 1, flies, 0));
		mind.cannotReach(squad.members.getFirst(), enemies.get(1).orElseThrow(), 0);
		for (int tick = 10; tick < 200; tick += 10) {
			enemies.see(new Enemy(1, at(tick % 20, 8), tick, 1, flies, 0));
			assertTrue(mind.plan(squad, enemies, ground, tick).claims().isEmpty());
		}
		enemies.see(new Enemy(1, at(0, 8), 200, 1, flies, 0));
		assertFalse(mind.plan(squad, enemies, ground, 200).claims().isEmpty());
	}

	@Test
	void lastSoldierLeadsTheSquadAlone() {
		Squad squad = squad(3, hold(at(0, 0)));
		see(1, at(0, 5), 0);
		mind.plan(squad, enemies, ground, 0);
		squad.members.getFirst().state = SoldierState.DEAD;
		squad.members.get(1).state = SoldierState.DEAD;
		see(1, at(0, 5), 10);
		mind.plan(squad, enemies, ground, 10);
		assertEquals(new SoldierId(1, 2), squad.leader);
		assertEquals(1, squad.members.size());
		assertTrue(squad.morale < Squad.FULL_MORALE);
	}

	@Test
	void archersTakeDifferentEnemiesAndTheCreeper() {
		Squad squad = squad(3, hold(at(0, 0)));
		squad.members.getFirst().combat = BOW;
		squad.members.get(1).combat = BOW;
		enemies.see(new Enemy(1, at(0, 8), 0, 1, new Kind(false, true, false, false), 0));
		see(2, at(3, 8), 0);
		SquadPlan plan = mind.plan(squad, enemies, ground, 0);
		assertEquals(1, claimsOn(plan, 1));
		assertEquals(2, claimsOn(plan, 2));
		assertEquals(2, plan.claims().get(new SoldierId(1, 2)));
	}

	private static Order patrol(Vec3d... points) {
		return Order.of(Order.PATROL, new OrderTarget.Route(List.of(points)), Order.Giver.NOBODY, 0);
	}

	@Test
	void sleepingSoldierGetsNoClaimAndNoPlace() {
		Squad squad = squad(3, patrol(at(0, 10)));
		SoldierId sleeper = squad.members.get(1).id;
		mind.offDuty(Set.of(sleeper));
		see(1, at(1, 5), 0);
		SquadPlan plan = mind.plan(squad, enemies, ground, 0);
		assertFalse(plan.claims().containsKey(sleeper));
		assertFalse(plan.places().containsKey(sleeper));
		assertEquals(2, claimsOn(plan, 1));
	}

	@Test
	void soldiersWithNoClaimSupportAtSixBlocks() {
		Squad squad = squad(5, patrol(at(0, 40)));
		Vec3d enemy = at(2, 12);
		see(1, enemy, 0);
		SquadPlan plan = mind.plan(squad, enemies, ground, 0);
		List<Soldier> free = squad.members.stream().filter(s -> !plan.claims().containsKey(s.id)).toList();
		assertEquals(3, free.size());
		for (Soldier soldier : free) {
			assertEquals(6, plan.places().get(soldier.id).subtract(enemy).horizontalLength(), 0.01);
		}
		assertEquals(3, free.stream().map(soldier -> plan.places().get(soldier.id)).distinct().count());
	}

	@Test
	void patrolGoesOnWhenNoEnemyCanBeReached() {
		Vec3d point = at(0, 40);
		Squad squad = squad(1, patrol(point));
		Soldier soldier = squad.members.getFirst();
		see(1, at(0, 12), 0);
		mind.cannotReach(soldier, enemies.get(1).orElseThrow(), 0);
		assertEquals(point, mind.plan(squad, enemies, ground, 0).places().get(soldier.id));
	}

	@Test
	void patrolSkipsAClosedPoint() {
		Vec3d first = at(0, 10);
		Vec3d second = at(0, 20);
		Vec3d third = at(0, 30);
		Squad squad = squad(1, Order.of(Order.PATROL, new OrderTarget.Route(List.of(first, second, third)),
			Order.Giver.NOBODY, 0));
		Soldier soldier = squad.members.getFirst();
		assertEquals(first, mind.plan(squad, enemies, ground, 0).places().get(soldier.id));
		mind.patrol().cannotReach(soldier, second, 0);
		soldier.position = first;
		mind.plan(squad, enemies, ground, 10);
		assertEquals(third, mind.plan(squad, enemies, ground, 50).places().get(soldier.id));
	}
}
