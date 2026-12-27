package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TownHallClockTest {
	private static final PlayerRef RULER = new PlayerRef(new UUID(0, 1));
	private static final int STEP = 20;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 10);
	private final Kingdom brenn = scene.kingdom("Brenn", 10);
	private final Village capital = scene.capital(brenn);
	private final Village town = scene.village(brenn, 10);
	private final War war = Wars.declare(state, arden, brenn, "land", 0);
	private final Map<PlayerRef, Vec3d> places = new HashMap<>();

	TownHallClockTest() {
		capital.buildings.add(hall(capital));
		town.buildings.add(hall(town));
	}

	private static Building hall(Village village) {
		return new Building(900, Building.TOWN_HALL, 1, village.centre, 0, Set.of(), 0, 0);
	}

	private static Vec3d middle(Village village) {
		return new Vec3d(village.centre.x(), village.centre.y(), village.centre.z());
	}

	private Squad put(Kingdom kingdom, Village place) {
		Squad squad = scene.squad(kingdom, 4);
		squad.members.forEach(soldier -> soldier.position = middle(place));
		return squad;
	}

	private void run(long ticks, boolean live) {
		for (long done = 0; done < ticks; done += STEP) {
			TownHallClock.advance(state, TopicTree.EMPTY, player -> Optional.ofNullable(places.get(player)), done, STEP, live);
		}
	}

	private Kingdom owner(Village village) {
		return Kingdoms.of(state, village.id).orElseThrow();
	}

	@Test
	void oneFullDayCaptures() {
		put(arden, town);
		run(TownHallClock.HOLD_TICKS - STEP, true);
		assertEquals(brenn, owner(town));
		run(STEP, true);
		assertEquals(arden, owner(town));
		assertEquals(WarScore.SETTLEMENT, WarScore.of(war, arden.id));
		assertTrue(town.approval.value() <= Occupation.APPROVAL);
	}

	@Test
	void skippedNightDoesNotCountForAPlayer() {
		arden.rulers.add(RULER);
		put(arden, town);
		run(2 * TownHallClock.HOLD_TICKS, false);
		assertEquals(brenn, owner(town));
	}

	@Test
	void aCouncilMemberAtTheHallDefendsIt() {
		PlayerRef member = new PlayerRef(new UUID(0, 7));
		state.military.appointments.add(new Appointment(brenn.id, member, Role.MEMBER, Optional.empty()));
		put(arden, town);
		places.put(member, middle(town));
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(brenn, owner(town));
	}

	@Test
	void defenderAtTheHallStopsTheClock() {
		put(arden, town);
		run(1000, true);
		Squad defenders = put(brenn, town);
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(1000, state.military.records.clocks.get(town.id).ticks());
		Armies.ofSquad(state, defenders.id).ifPresent(army -> Armies.disband(state, army.id));
		run(TownHallClock.HOLD_TICKS - 1000, true);
		assertEquals(arden, owner(town));
	}

	@Test
	void allyOfTheDefenderStopsTheClock() {
		Kingdom corin = scene.kingdom("Corin", 10);
		war.defenders.add(corin.id);
		put(arden, town);
		put(corin, town);
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(brenn, owner(town));
	}

	@Test
	void clockStartsAgainWhenTheAttackerLeaves() {
		Squad attackers = put(arden, town);
		run(1000, true);
		attackers.members.forEach(soldier -> soldier.position = middle(scene.capital(arden)));
		run(STEP, true);
		assertTrue(state.military.records.clocks.isEmpty());
	}

	@Test
	void offlineKingdomStopsTheClock() {
		brenn.rulers.add(RULER);
		put(arden, town);
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(brenn, owner(town));
		places.put(RULER, new Vec3d(-9000, 64, 0));
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(arden, owner(town));
	}

	@Test
	void lonePlayerCapturesOnlyWithTheSwitch() {
		arden.rulers.add(RULER);
		places.put(RULER, middle(town));
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(brenn, owner(town));
		PlaytestSwitch.LONE_CAPTURE.set(state, "on");
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(arden, owner(town));
	}

	@Test
	void settlementWithoutAHallFallsAtOnce() {
		town.buildings.clear();
		put(arden, town);
		run(STEP, true);
		assertEquals(arden, owner(town));
	}

	@Test
	void lostCapitalMovesTheSeat() {
		put(arden, capital);
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(town.id, brenn.capitalId);
		assertEquals(WarScore.CAPITAL, WarScore.of(war, arden.id));
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
	}

	@Test
	void lastSettlementMakesAnExile() {
		brenn.rulers.add(RULER);
		places.put(RULER, new Vec3d(-9000, 64, 0));
		put(arden, town);
		put(arden, capital);
		run(TownHallClock.HOLD_TICKS + STEP, true);
		assertFalse(state.kingdoms.contains(brenn));
		assertTrue(arden.exiles.contains(RULER));
		assertEquals(1, arden.pendingNotices.size());
		Armies.removeDeadLinks(state);
		assertTrue(state.military.wars.isEmpty());
	}

	private void days(int count) {
		for (int day = 0; day < count; day++) {
			Occupation.daily(state);
		}
	}

	@Test
	void settlementWithoutAGarrisonRebels() {
		Occupation.capture(state, TopicTree.EMPTY, arden, town, 0);
		days(Occupation.REBELLION_DAYS - 1);
		assertEquals(arden, owner(town));
		days(1);
		assertEquals(brenn, owner(town));
		assertTrue(state.military.records.holdings.isEmpty());
	}

	@Test
	void garrisonOfOneForFifteenPreventsRebellion() {
		Occupation.capture(state, TopicTree.EMPTY, arden, town, 0);
		assertEquals(1, Occupation.neededGarrison(town));
		put(arden, town);
		days(3 * Occupation.REBELLION_DAYS);
		assertEquals(arden, owner(town));
	}

	@Test
	void contentSettlementDoesNotRebel() {
		Occupation.capture(state, TopicTree.EMPTY, arden, town, 0);
		town.approval.set(Occupation.CALM_APPROVAL);
		days(3 * Occupation.REBELLION_DAYS);
		assertEquals(arden, owner(town));
	}

	@Test
	void kingdomsAtPeaceCaptureNothing() {
		Wars.end(state, war.id);
		put(arden, town);
		run(TownHallClock.HOLD_TICKS, true);
		assertEquals(brenn, owner(town));
	}
}
