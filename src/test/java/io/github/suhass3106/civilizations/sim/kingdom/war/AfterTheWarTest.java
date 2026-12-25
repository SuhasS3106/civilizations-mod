package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer.Term;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import org.junit.jupiter.api.Test;

class AfterTheWarTest {
	private static final long DAY = 24_000;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 30);
	private final Kingdom brenn = scene.kingdom("Brenn", 30);
	private final War war = Wars.declare(state, arden, brenn, "land", 0);

	private Army beaten(int soldiers) {
		scene.squad(brenn, soldiers).members.forEach(soldier -> soldier.state = SoldierState.BROKEN);
		return state.military.armies.getLast();
	}

	private long soldiers() {
		return scene.capital(brenn).citizens.stream().filter(citizen -> citizen.job == Job.SOLDIER).count();
	}

	private void peace(Term... terms) {
		PeaceOffer offer = new PeaceOffer(war.id, arden.id, brenn.id, brenn.id, List.of(terms));
		assertEquals(Peace.Result.ACCEPTED, Peace.accept(state, offer, 1));
	}

	private double event(Kingdom kingdom, String key) {
		return scene.capital(kingdom).approval.events().get(key).amount();
	}

	private void moods(long day) {
		WarMood.daily(state, SimConfig.defaults(), day);
	}

	@Test
	void trappedBrokenSquadSurrenders() {
		Army army = beaten(4);
		Prisoners.take(state, arden.id, List.of(army.id), 12);
		assertEquals(4, state.military.records.prisoners.size());
		assertTrue(army.squads.stream().allMatch(squad -> squad.members.isEmpty()));
		Armies.removeDeadLinks(state);
		assertEquals(4, soldiers(), "prisoners do not work");
	}

	@Test
	void squadWithAWayOutEscapes() {
		Army army = beaten(4);
		Prisoners.take(state, arden.id, List.of(army.id), 11);
		assertTrue(state.military.records.prisoners.isEmpty());
	}

	@Test
	void prisonersGoHomeAtPeace() {
		Prisoners.take(state, arden.id, List.of(beaten(4).id), 12);
		peace();
		Armies.removeDeadLinks(state);
		assertTrue(state.military.records.prisoners.isEmpty());
		assertEquals(0, soldiers());
		assertEquals(30, scene.capital(brenn).citizens.stream().filter(citizen -> !citizen.dead).count());
	}

	@Test
	void weaponLimitEndsAfter30Days() {
		peace(Term.weaponLimit());
		state.lastTick = 30 * DAY;
		assertTrue(Peace.isLimited(state, brenn.id));
		assertFalse(Peace.isLimited(state, arden.id));
		assertEquals(new Recruitment.Refused(Recruitment.LIMITED), Recruitment.order(state, TestCatalogs.real(),
			TopicTree.EMPTY, brenn.capitalId, ArmyScene.SWORDSMAN, 1));
		state.lastTick = 31 * DAY;
		assertFalse(Peace.isLimited(state, brenn.id));
		Peace.daily(state, 31);
		assertTrue(state.military.records.weaponLimits.isEmpty());
	}

	@Test
	void winnerAttackerStaysBelowTheOldApproval() {
		war.score.put(arden.id, 30);
		peace();
		moods(1);
		assertTrue(event(arden, WarMood.STARTED) + event(arden, WarMood.WON) < 0);
		assertTrue(event(brenn, WarMood.LOST) < 0);
	}

	@Test
	void winnerDefenderGetsAboveIt() {
		war.score.put(brenn.id, 30);
		peace();
		moods(1);
		assertTrue(event(brenn, WarMood.WON) > 0);
		assertTrue(event(arden, WarMood.LOST) < 0);
	}

	@Test
	void longWarMakesThePeopleTired() {
		moods(WarMood.PATIENT_DAYS);
		assertFalse(scene.capital(brenn).approval.events().containsKey(WarMood.LONG));
		moods(WarMood.PATIENT_DAYS + 5);
		assertEquals(-5, event(brenn, WarMood.LONG));
		moods(WarMood.PATIENT_DAYS + 90);
		assertEquals(-20, event(arden, WarMood.LONG));
	}
}
