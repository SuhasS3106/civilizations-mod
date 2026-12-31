package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.war.Prisoners;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Armies {
	private Armies() {
	}

	public static Army create(CivWorldState state, int kingdomId, String name) {
		Army army = new Army(state.military.newId(), kingdomId, name);
		state.military.armies.add(army);
		return army;
	}

	public static Squad addSquad(CivWorldState state, Army army, String unitId, Vec3d place) {
		Squad squad = new Squad(state.military.newId(), unitId, Order.hold(place));
		army.squads.add(squad);
		return squad;
	}

	public static Optional<Army> byId(CivWorldState state, int armyId) {
		return state.military.armies.stream().filter(a -> a.id == armyId).findFirst();
	}

	public static Optional<Army> ofSquad(CivWorldState state, int squadId) {
		return state.military.armies.stream().filter(a -> a.squads.stream().anyMatch(s -> s.id == squadId)).findFirst();
	}

	public static Optional<Squad> squad(CivWorldState state, int squadId) {
		return squads(state).filter(s -> s.id == squadId).findFirst();
	}

	public static Optional<Squad> squadOf(CivWorldState state, SoldierId id) {
		return squads(state).filter(s -> s.member(id).isPresent()).findFirst();
	}

	public static Optional<Soldier> soldier(CivWorldState state, SoldierId id) {
		return squads(state).flatMap(s -> s.member(id).stream()).findFirst();
	}

	public static Stream<Squad> squads(CivWorldState state) {
		return state.military.armies.stream().flatMap(a -> a.squads.stream());
	}

	public static List<Soldier> soldiers(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).toList();
	}

	public static Optional<Vec3d> middle(Army army) {
		return middle(soldiers(army));
	}

	public static Optional<Vec3d> middle(List<Soldier> soldiers) {
		int size = soldiers.size();
		if (size == 0) {
			return Optional.empty();
		}
		double x = 0;
		double y = 0;
		double z = 0;
		for (int i = 0; i < size; i++) {
			Vec3d pos = soldiers.get(i).position;
			x += pos.x();
			y += pos.y();
			z += pos.z();
		}
		double inv = 1.0 / size;
		return Optional.of(new Vec3d(x * inv, y * inv, z * inv));
	}

	public static Optional<Citizen> citizen(CivWorldState state, SoldierId id) {
		return Villages.byId(state, id.villageId()).stream()
			.flatMap(v -> v.citizens.stream())
			.filter(c -> c.id == id.citizenId())
			.findFirst();
	}

	public static Optional<Soldier> enlist(CivWorldState state, int squadId, SoldierId id, String unitId) {
		Optional<Squad> squad = squad(state, squadId).filter(s -> s.members.size() < Squad.MAX_SOLDIERS);
		Optional<Citizen> citizen = citizen(state, id).filter(Citizen::livingAdult);
		if (squad.isEmpty() || citizen.isEmpty() || soldier(state, id).isPresent()) {
			return Optional.empty();
		}
		Soldier soldier = new Soldier(id, unitId);
		squad.get().members.add(soldier);
		if (squad.get().leader == null) {
			squad.get().leader = id;
		}
		citizen.get().job = Job.SOLDIER;
		citizen.get().striking = false;
		return Optional.of(soldier);
	}

	public static void release(CivWorldState state, SoldierId id) {
		squadOf(state, id).ifPresent(s -> s.members.removeIf(m -> m.id.equals(id)));
		citizen(state, id).ifPresent(Armies::sendHome);
		removeDeadLinks(state);
	}

	public static void disband(CivWorldState state, int armyId) {
		state.military.armies.removeIf(a -> a.id == armyId);
		removeDeadLinks(state);
	}

	public static void removeDeadLinks(CivWorldState state) {
		MilitaryState military = state.military;
		Set<Integer> kingdoms = state.kingdoms.stream().map(k -> k.id).collect(Collectors.toSet());
		military.armies.removeIf(a -> !kingdoms.contains(a.kingdomId));
		military.crafts.removeIf(c -> !c.isForEverybody() && !kingdoms.contains(c.kingdomId));

		Map<SoldierId, Citizen> adults = military.armies.isEmpty() ? Map.of() : adults(state);
		military.armies.removeIf(a -> a.garrison && Villages.byId(state, a.homeVillageId).isEmpty());
		military.alarms.removeIf(id -> Villages.byId(state, id).isEmpty());
		military.armies.forEach(a -> a.squads.forEach(s -> removeLost(s, adults, a.garrison ? Job.GUARD : Job.SOLDIER)));
		Set<SoldierId> soldiers = squads(state).flatMap(s -> s.members.stream()).map(m -> m.id).collect(Collectors.toSet());
		military.chests.keySet().retainAll(kingdoms);
		Set<SoldierId> atWork = new HashSet<>(soldiers);
		military.training.forEach(t -> t.citizens().forEach(id -> atWork.add(new SoldierId(t.villageId(), id))));
		Prisoners.release(state);
		atWork.addAll(Prisoners.of(state));
		sendHomeWithoutASquad(state.villages, atWork);

		Set<Integer> crafts = military.crafts.stream().map(c -> c.id).collect(Collectors.toSet());
		squads(state).forEach(s -> s.crafts.removeIf(id -> !crafts.contains(id)));
		military.crafts.forEach(c -> c.crew.values().removeIf(id -> !soldiers.contains(id)));
		military.armies.stream().filter(a -> !soldiers.contains(a.general)).forEach(a -> a.general = null);
		removeEndedBattles(state);
		Wars.removeDeadLinks(state);
		Roles.removeDeadLinks(state);
	}

	private static Map<SoldierId, Citizen> adults(CivWorldState state) {
		Map<SoldierId, Citizen> adults = new HashMap<>();
		for (Village village : state.villages) {
			village.citizens.stream().filter(Citizen::livingAdult)
				.forEach(c -> adults.put(new SoldierId(village.id, c.id), c));
		}
		return adults;
	}

	private static void removeLost(Squad squad, Map<SoldierId, Citizen> adults, Job job) {
		squad.members.removeIf(m -> m.state == SoldierState.DEAD || !adults.containsKey(m.id)
			|| job == Job.GUARD && adults.get(m.id).job != job);
		squad.members.forEach(m -> adults.get(m.id).job = job);
		if (squad.leader == null || squad.member(squad.leader).isEmpty()) {
			squad.leader = squad.members.isEmpty() ? null : squad.members.getFirst().id;
		}
	}

	private static void sendHomeWithoutASquad(List<Village> villages, Set<SoldierId> soldiers) {
		for (Village village : villages) {
			for (Citizen citizen : village.citizens) {
				if (citizen.job == Job.SOLDIER && !soldiers.contains(new SoldierId(village.id, citizen.id))) {
					sendHome(citizen);
				}
			}
		}
	}

	private static void sendHome(Citizen citizen) {
		citizen.job = Job.IDLE;
	}

	private static void removeEndedBattles(CivWorldState state) {
		Set<Integer> armies = new HashSet<>();
		state.military.armies.forEach(a -> armies.add(a.id));
		Set<Integer> squads = squads(state).map(s -> s.id).collect(Collectors.toSet());
		for (Iterator<Battle> battles = state.military.battles.iterator(); battles.hasNext();) {
			Battle battle = battles.next();
			battle.sides.replaceAll(side -> new BattleSide(
				side.armyIds().stream().filter(armies::contains).toList(),
				side.reserveSquadIds().stream().filter(squads::contains).toList()));
			if (battle.sides.stream().anyMatch(side -> side.armyIds().isEmpty())) {
				battles.remove();
			}
		}
	}
}
