package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.Raids;
import java.util.Optional;

public final class Sides {
	public enum Relation {
		SELF,
		ALLY,
		NEUTRAL,
		ENEMY
	}

	private Sides() {
	}

	public static Relation relation(CivWorldState state, int kingdomA, int kingdomB) {
		if (kingdomA == kingdomB) {
			return Relation.SELF;
		}
		if (Wars.atWar(state, kingdomA, kingdomB) || Raids.between(state, kingdomA, kingdomB)) {
			return Relation.ENEMY;
		}
		if (state.military.wars.stream().anyMatch(w -> w.unites(kingdomA, kingdomB)) || allied(state, kingdomA, kingdomB)) {
			return Relation.ALLY;
		}
		return Relation.NEUTRAL;
	}

	private static boolean allied(CivWorldState state, int kingdomA, int kingdomB) {
		Optional<Kingdom> a = Kingdoms.byId(state, kingdomA);
		Optional<Kingdom> b = Kingdoms.byId(state, kingdomB);
		return a.isPresent() && b.isPresent() && Relations.state(a.get(), b.get()) == RelationState.ALLIANCE;
	}

	public static boolean hurtingCostsReputation(CivWorldState state, PlayerRef attacker, int victimKingdom,
			Citizen victim) {
		boolean fights = victim.job == Job.SOLDIER || victim.job == Job.GUARD;
		return !fights || Roles.kingdomOf(state, attacker)
			.filter(k -> relation(state, k.id, victimKingdom) == Relation.ENEMY)
			.isEmpty();
	}
}
