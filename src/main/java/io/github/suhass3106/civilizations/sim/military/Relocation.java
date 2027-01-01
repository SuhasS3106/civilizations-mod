package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Citizens;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Prisoner;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithWork;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Relocation {
	private Relocation() {
	}

	public static void moveEverybody(CivWorldState state, Village from, Village to) {
		Map<SoldierId, SoldierId> ids = new HashMap<>();
		for (Citizen citizen : List.copyOf(from.citizens)) {
			SoldierId before = new SoldierId(from.id, citizen.id);
			ids.put(before, new SoldierId(to.id, Citizens.move(citizen, from, to).id));
		}
		moveArmies(state, from, to, ids);
		moveCrafts(state, from, to, ids);
		state.military.training.replaceAll(training -> training.villageId() != from.id ? training
			: new Training(training.id(), to.id, training.unitId(), training.citizens().stream()
				.map(citizen -> ids.get(new SoldierId(from.id, citizen))).filter(Objects::nonNull)
				.map(SoldierId::citizenId).toList(), training.daysLeft()));
		state.military.records.prisoners.replaceAll(prisoner -> {
			SoldierId now = ids.get(new SoldierId(prisoner.villageId(), prisoner.citizenId()));
			return now == null ? prisoner
				: new Prisoner(now.villageId(), now.citizenId(), prisoner.warId(), prisoner.holderId());
		});
		ids.forEach((before, now) -> {
			GunsmithWork work = state.military.gunsmiths.remove(before);
			if (work != null) {
				state.military.gunsmiths.put(now, work);
			}
		});
	}

	private static void moveArmies(CivWorldState state, Village from, Village to, Map<SoldierId, SoldierId> ids) {
		state.military.armies.removeIf(army -> army.garrison && Objects.equals(army.homeVillageId, from.id));
		for (Army army : state.military.armies) {
			if (Objects.equals(army.homeVillageId, from.id)) {
				army.homeVillageId = to.id;
			}
			army.general = now(ids, army.general);
			for (Squad squad : army.squads) {
				squad.leader = now(ids, squad.leader);
				squad.members.replaceAll(soldier -> ids.containsKey(soldier.id) ? soldier.withId(ids.get(soldier.id))
					: soldier);
			}
		}
	}

	private static void moveCrafts(CivWorldState state, Village from, Village to, Map<SoldierId, SoldierId> ids) {
		state.military.crafts.removeIf(craft -> craft.isAPost() && Objects.equals(craft.homeVillageId, from.id));
		for (Craft craft : state.military.crafts) {
			if (Objects.equals(craft.homeVillageId, from.id)) {
				craft.homeVillageId = to.id;
			}
			craft.crew.replaceAll((seat, soldier) -> now(ids, soldier));
		}
	}

	private static SoldierId now(Map<SoldierId, SoldierId> ids, SoldierId before) {
		return ids.getOrDefault(before, before);
	}
}
