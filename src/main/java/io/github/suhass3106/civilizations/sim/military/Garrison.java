package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class Garrison {
	private static final int ONE_ARCHER_FOR = 3;

	public record Units(String close, String ranged) {
	}

	private Garrison() {
	}

	public static Optional<Army> find(CivWorldState state, int villageId) {
		return state.military.armies.stream()
			.filter(army -> army.garrison && Objects.equals(army.homeVillageId, villageId))
			.findFirst();
	}

	public static Optional<Army> of(CivWorldState state, Village village, Units units) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, village.id);
		state.military.armies.removeIf(army -> army.garrison && Objects.equals(army.homeVillageId, village.id)
			&& kingdom.filter(k -> k.id == army.kingdomId).isEmpty());
		List<Citizen> guards = village.citizens.stream().filter(Garrison::isGuard).toList();
		if (kingdom.isEmpty()) {
			return Optional.empty();
		}
		Optional<Army> known = find(state, village.id);
		if (known.isEmpty() && guards.isEmpty()) {
			return Optional.empty();
		}
		Army army = known.orElseGet(() -> create(state, kingdom.get().id, village));
		removeLost(army, village);
		for (Citizen guard : guards) {
			SoldierId id = new SoldierId(village.id, guard.id);
			if (army.squads.stream().allMatch(squad -> squad.member(id).isEmpty())) {
				squadWithRoom(state, army, units).members.add(new Soldier(id, unitForTheNext(army, units)));
			}
		}
		return Optional.of(army);
	}

	private static boolean isGuard(Citizen citizen) {
		return citizen.job == Job.GUARD && citizen.livingAdult();
	}

	private static Army create(CivWorldState state, int kingdomId, Village village) {
		Army army = Armies.create(state, kingdomId, village.name);
		army.homeVillageId = village.id;
		army.garrison = true;
		return army;
	}

	private static void removeLost(Army army, Village village) {
		for (Squad squad : army.squads) {
			for (Soldier soldier : squad.members) {
				if (village.citizens.stream().noneMatch(c -> c.id == soldier.id.citizenId() && !c.dead)) {
					soldier.state = SoldierState.DEAD;
				}
			}
			Losses.settle(squad, false, 1);
			squad.members.removeIf(soldier -> village.citizens.stream()
				.noneMatch(c -> c.id == soldier.id.citizenId() && isGuard(c)));
		}
		army.squads.removeIf(squad -> squad.members.isEmpty());
	}

	private static Squad squadWithRoom(CivWorldState state, Army army, Units units) {
		return army.squads.stream().filter(squad -> squad.members.size() < Squad.MAX_SOLDIERS).findFirst()
			.orElseGet(() -> {
				Order patrol = Order.of(Order.PATROL, new OrderTarget.Route(List.of()), Order.Giver.NOBODY, state.lastTick);
				Squad squad = new Squad(state.military.newId(), units.close(), patrol);
				army.squads.add(squad);
				return squad;
			});
	}

	private static String unitForTheNext(Army army, Units units) {
		List<Soldier> soldiers = army.squads.stream().flatMap(squad -> squad.members.stream()).toList();
		long archers = soldiers.stream().filter(soldier -> soldier.unitId.equals(units.ranged())).count();
		return archers < (soldiers.size() + 1) / ONE_ARCHER_FOR ? units.ranged() : units.close();
	}
}
