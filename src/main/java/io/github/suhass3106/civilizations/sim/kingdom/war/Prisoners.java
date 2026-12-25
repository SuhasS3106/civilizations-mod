package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Prisoner;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class Prisoners {
	public static final int ENEMIES_FOR_EACH_SOLDIER = 3;

	private Prisoners() {
	}

	public static void take(CivWorldState state, int winnerId, List<Integer> beatenArmies, int winners) {
		List<Army> beaten = beatenArmies.stream().flatMap(id -> Armies.byId(state, id).stream()).toList();
		int left = beaten.stream().flatMap(army -> army.squads.stream()).mapToInt(squad -> squad.members.size()).sum();
		if (left == 0 || winners < ENEMIES_FOR_EACH_SOLDIER * left) {
			return;
		}
		for (Army army : beaten) {
			Optional<War> war = Wars.between(state, winnerId, army.kingdomId);
			if (!army.garrison && war.isPresent()) {
				army.squads.stream().filter(Squad::broken).forEach(squad -> surrender(state, squad, war.get(), winnerId));
			}
		}
	}

	private static void surrender(CivWorldState state, Squad squad, War war, int winnerId) {
		squad.members.forEach(soldier -> state.military.records.prisoners.add(
			new Prisoner(soldier.id.villageId(), soldier.id.citizenId(), war.id, winnerId)));
		squad.members.clear();
		squad.leader = null;
	}

	public static Set<SoldierId> of(CivWorldState state) {
		return state.military.records.prisoners.stream()
			.map(prisoner -> new SoldierId(prisoner.villageId(), prisoner.citizenId())).collect(Collectors.toSet());
	}

	public static void release(CivWorldState state) {
		Set<Integer> wars = state.military.wars.stream().map(war -> war.id).collect(Collectors.toSet());
		state.military.records.prisoners.removeIf(prisoner -> !wars.contains(prisoner.warId())
			|| Armies.citizen(state, new SoldierId(prisoner.villageId(), prisoner.citizenId())).isEmpty());
	}
}
