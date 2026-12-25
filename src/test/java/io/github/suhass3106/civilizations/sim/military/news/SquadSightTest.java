package io.github.suhass3106.civilizations.sim.military.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.news.SquadSight.Statistics;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class SquadSightTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String SCOUT = "civilizations:scout";

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 30);
	private final Kingdom brenn = scene.kingdom("Brenn", 30);
	private final Squad enemy = scene.squad(brenn, 12);

	private Statistics seen(OptionalInt viewer) {
		return SquadSight.of(scene.state, CATALOG, viewer, enemy.members.getFirst().id).orElseThrow();
	}

	private Statistics seenByArden() {
		return seen(OptionalInt.of(arden.id));
	}

	@Test
	void sizeIsApproximate() {
		assertEquals(10, seenByArden().size());
		assertFalse(seenByArden().exact());
	}

	@Test
	void oneSoldierIsNeverShownAsNobody() {
		enemy.members.stream().skip(1).forEach(soldier -> soldier.state = SoldierState.DEAD);
		assertEquals(SquadSight.ROUNDED_TO, seenByArden().size());
	}

	@Test
	void scoutGivesTheExactSize() {
		Squad scouts = scene.squad(arden, 2);
		Squad replaced = new Squad(scouts.id, SCOUT, scouts.order);
		replaced.members.addAll(scouts.members);
		scene.state.military.armies.getLast().squads.set(0, replaced);
		Vec3d place = enemy.members.getFirst().position;
		replaced.members.forEach(soldier -> soldier.position = place.add(new Vec3d(50, 0, 0)));
		assertTrue(seenByArden().exact());
		assertEquals(12, seenByArden().size());
		replaced.members.forEach(soldier -> soldier.position =
			place.add(new Vec3d(SquadSight.SCOUT_DISTANCE + 10, 0, 0)));
		assertFalse(seenByArden().exact());
	}

	@Test
	void ownSquadIsExact() {
		Statistics own = seen(OptionalInt.of(brenn.id));
		assertTrue(own.exact());
		assertEquals(Relation.SELF, own.relation());
	}

	@Test
	void enemyInAWarIsShownAsAnEnemy() {
		Wars.declare(scene.state, arden, brenn, "land", 0);
		assertEquals(Relation.ENEMY, seenByArden().relation());
		assertEquals(Relation.NEUTRAL, seen(OptionalInt.empty()).relation());
	}

	@Test
	void stateIsSteadyShakenOrBroken() {
		enemy.morale = 90;
		assertEquals(Morale.State.STEADY, seenByArden().state());
		enemy.morale = Morale.SHAKEN_BELOW - 1;
		assertEquals(Morale.State.SHAKEN, seenByArden().state());
		enemy.morale = 90;
		enemy.members.forEach(soldier -> soldier.state = SoldierState.BROKEN);
		assertEquals(Morale.State.BROKEN, seenByArden().state());
	}

	@Test
	void unknownSoldierHasNoStatistics() {
		assertEquals(Optional.empty(),
			SquadSight.of(scene.state, CATALOG, OptionalInt.of(arden.id), new SoldierId(999, 999)));
	}
}
