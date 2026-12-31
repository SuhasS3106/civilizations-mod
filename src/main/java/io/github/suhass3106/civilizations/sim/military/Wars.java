package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.Peace;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarMood;
import io.github.suhass3106.civilizations.sim.military.siege.Minefields;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class Wars {
	private Wars() {
	}

	public static War declare(CivWorldState state, Kingdom attacker, Kingdom defender, String reason, long tick) {
		if (attacker.id == defender.id) {
			throw new IllegalArgumentException("a kingdom cannot start a war against itself: " + attacker.id);
		}
		Optional<War> existing = between(state, attacker.id, defender.id);
		if (existing.isPresent()) {
			return existing.get();
		}
		Peace.attack(state, attacker, defender, Time.day(tick));
		War war = new War(state.military.newId(), reason, tick);
		war.attackers.add(attacker.id);
		war.defenders.add(defender.id);
		state.kingdoms.stream()
			.filter(k -> k.id != attacker.id && k.id != defender.id)
			.filter(k -> allied(k, defender) && !allied(k, attacker))
			.forEach(k -> war.defenders.add(k.id));
		state.military.wars.add(war);
		WarMood.started(state, attacker.id);
		return war;
	}

	private static boolean allied(Kingdom a, Kingdom b) {
		return Relations.state(a, b) == RelationState.ALLIANCE;
	}

	public static Optional<War> between(CivWorldState state, int a, int b) {
		return state.military.wars.stream().filter(w -> w.opposes(a, b)).findFirst();
	}

	public static boolean atWar(CivWorldState state, int a, int b) {
		return between(state, a, b).isPresent();
	}

	public static boolean isAtWarWithOwner(CivWorldState state, int kingdomId, int villageId) {
		return Kingdoms.of(state, villageId).filter(owner -> atWar(state, kingdomId, owner.id)).isPresent();
	}

	public static void end(CivWorldState state, int warId) {
		state.military.wars.stream().filter(w -> w.id == warId).forEach(war -> Minefields.clearAfter(state, war));
		state.military.wars.removeIf(w -> w.id == warId);
	}

	static void removeDeadLinks(CivWorldState state) {
		Set<Integer> kingdoms = state.kingdoms.stream().map(k -> k.id).collect(Collectors.toSet());
		Set<Integer> villages = state.villages.stream().map(v -> v.id).collect(Collectors.toSet());
		state.military.records.minefields.removeIf(field -> !kingdoms.contains(field.kingdomId()));
		for (War war : state.military.wars) {
			war.attackers.retainAll(kingdoms);
			war.defenders.retainAll(kingdoms);
			war.score.keySet().retainAll(kingdoms);
			war.occupied.retainAll(villages);
		}
		state.military.wars.removeIf(w -> w.attackers.isEmpty() || w.defenders.isEmpty());
	}
}
