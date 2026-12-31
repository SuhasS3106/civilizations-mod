package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WarsTest {
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(4, 4));

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 6);
	private final Kingdom brenn = scene.kingdom("Brenn", 6);
	private final Kingdom corvo = scene.kingdom("Corvo", 6);

	private static void relate(Kingdom a, Kingdom b, int value) {
		a.relations.put(b.id, value);
		b.relations.put(a.id, value);
	}

	private War declare(Kingdom attacker, Kingdom defender) {
		return Wars.declare(scene.state, attacker, defender, "land", 50);
	}

	@Test
	void relationOfMinus100IsNotAWar() {
		relate(arden, brenn, -100);
		assertEquals(RelationState.HOSTILE, Relations.state(arden, brenn));
		assertFalse(Wars.atWar(scene.state, arden.id, brenn.id));
		assertEquals(Relation.NEUTRAL, Sides.relation(scene.state, arden.id, brenn.id));
	}

	@Test
	void onlyASettlementOfTheEnemyIsAtWarWithUs() {
		int town = scene.capital(brenn).id;
		assertFalse(Wars.isAtWarWithOwner(scene.state, arden.id, town));
		declare(arden, brenn);
		assertTrue(Wars.isAtWarWithOwner(scene.state, arden.id, town));
		assertFalse(Wars.isAtWarWithOwner(scene.state, brenn.id, town));
		assertFalse(Wars.isAtWarWithOwner(scene.state, arden.id, 9999));
	}

	@Test
	void alliesOfTheDefenderJoin() {
		relate(brenn, corvo, 80);
		War war = declare(arden, brenn);
		assertEquals(Set.of(arden.id), war.attackers);
		assertEquals(Set.of(brenn.id, corvo.id), war.defenders);
		assertEquals(Relation.ENEMY, Sides.relation(scene.state, corvo.id, arden.id));
		assertEquals(Relation.ALLY, Sides.relation(scene.state, corvo.id, brenn.id));
	}

	@Test
	void alliesOfTheAttackerDoNotJoinAutomatically() {
		relate(arden, corvo, 80);
		War war = declare(arden, brenn);
		assertEquals(Set.of(arden.id), war.attackers);
		assertEquals(Set.of(brenn.id), war.defenders);
	}

	@Test
	void sameTwoKingdomsHaveOneWar() {
		War war = declare(arden, brenn);
		assertSame(war, declare(brenn, arden));
		assertEquals(List.of(war), scene.state.military.wars);
		Wars.end(scene.state, war.id);
		assertFalse(Wars.atWar(scene.state, arden.id, brenn.id));
	}

	@Test
	void endOfAKingdomLeavesNoWarWithIt() {
		relate(brenn, corvo, 80);
		War war = declare(arden, brenn);
		war.score.put(brenn.id, 5);
		scene.state.kingdoms.remove(brenn);
		Armies.removeDeadLinks(scene.state);
		assertEquals(Set.of(corvo.id), war.defenders);
		assertTrue(war.score.isEmpty());
		scene.state.kingdoms.remove(corvo);
		Armies.removeDeadLinks(scene.state);
		assertTrue(scene.state.military.wars.isEmpty());
	}

	@Test
	void enemySoldierCostsNoReputationInAWar() {
		arden.rulers.add(PLAYER);
		Citizen soldier = scene.capital(brenn).citizens.getFirst();
		soldier.job = Job.SOLDIER;
		assertTrue(Sides.hurtingCostsReputation(scene.state, PLAYER, brenn.id, soldier));
		declare(arden, brenn);
		assertFalse(Sides.hurtingCostsReputation(scene.state, PLAYER, brenn.id, soldier));
		assertTrue(Sides.hurtingCostsReputation(scene.state, PLAYER, corvo.id, soldier));
	}

	@Test
	void civilianStillCostsReputation() {
		arden.rulers.add(PLAYER);
		declare(arden, brenn);
		Citizen farmer = scene.capital(brenn).citizens.getFirst();
		farmer.job = Job.FARMER;
		assertTrue(Sides.hurtingCostsReputation(scene.state, PLAYER, brenn.id, farmer));
	}
}
