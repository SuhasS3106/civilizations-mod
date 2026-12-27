package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Mood;
import io.github.suhass3106.civilizations.sim.military.War;
import java.util.List;
import java.util.Set;

public final class WarMood {
	public static final String STARTED = "war_started";
	public static final String LONG = "long_war";
	public static final String LOST = "war_lost";
	public static final String WON = "war_won";
	public static final int PATIENT_DAYS = 10;
	public static final double ATTACK = -10;
	public static final double DEFEAT = -20;
	public static final double ATTACKER_WINS = 5;
	public static final double DEFENDER_WINS = 15;
	private static final double MOST_TIRED = -20;
	private static final long DAY = Simulation.DAY_TICKS;

	private WarMood() {
	}

	public static void started(CivWorldState state, int attackerId) {
		state.military.records.moods.add(new Mood(attackerId, STARTED, ATTACK));
	}

	static void ended(CivWorldState state, War war) {
		int attackers = war.attackers.stream().mapToInt(id -> WarScore.of(war, id)).max().orElse(0);
		int defenders = war.defenders.stream().mapToInt(id -> WarScore.of(war, id)).max().orElse(0);
		if (attackers != defenders) {
			feel(state, war.attackers, attackers > defenders, ATTACKER_WINS);
			feel(state, war.defenders, defenders > attackers, DEFENDER_WINS);
		}
	}

	private static void feel(CivWorldState state, Set<Integer> side, boolean won, double joy) {
		side.forEach(id -> state.military.records.moods.add(
			won ? new Mood(id, WON, joy) : new Mood(id, LOST, DEFEAT)));
	}

	public static void daily(CivWorldState state, SimConfig config, long day) {
		List<Mood> moods = List.copyOf(state.military.records.moods);
		state.military.records.moods.clear();
		moods.forEach(mood -> tell(state, config, mood));
		for (War war : state.military.wars) {
			double tired = Math.max(MOST_TIRED, PATIENT_DAYS - (day - war.startTick / DAY));
			if (tired < 0) {
				war.attackers.forEach(id -> tell(state, config, new Mood(id, LONG, tired)));
				war.defenders.forEach(id -> tell(state, config, new Mood(id, LONG, tired)));
			}
		}
	}

	private static void tell(CivWorldState state, SimConfig config, Mood mood) {
		state.kingdoms.stream().filter(kingdom -> kingdom.id == mood.kingdomId()).findFirst().ifPresent(kingdom ->
			Occupation.towns(state, kingdom).forEach(town ->
				town.approval.addEvent(mood.event(), mood.amount(), config)));
	}
}
