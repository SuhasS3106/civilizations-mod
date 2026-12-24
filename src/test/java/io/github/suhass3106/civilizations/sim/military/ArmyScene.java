package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class ArmyScene {
	public static final Vec3d PLACE = new Vec3d(10, 64, 10);
	public static final String SWORDSMAN = "civilizations:swordsman";

	public final CivWorldState state = new CivWorldState();

	public Kingdom kingdom(String name, int adults) {
		Kingdom kingdom = Kingdoms.create(state, name, state.kingdoms.size());
		village(kingdom, adults);
		return kingdom;
	}

	public Village village(Kingdom kingdom, int adults) {
		int id = Kingdoms.nextVillageId(state);
		Village village = new Village(id, "V" + id, new Pos(id * 1000, 64, 0), id);
		for (int i = 0; i < adults; i++) {
			int citizen = village.newId();
			village.citizens.add(new Citizen(citizen, "C" + citizen, false, false));
		}
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);
		return village;
	}

	public Village capital(Kingdom kingdom) {
		return state.villages.stream().filter(v -> v.id == kingdom.capitalId).findFirst().orElseThrow();
	}

	public SoldierId id(Village village, int index) {
		return new SoldierId(village.id, village.citizens.get(index).id);
	}

	public Squad squad(Kingdom kingdom, int soldiers) {
		Army army = Armies.create(state, kingdom.id, "Army of " + kingdom.name);
		Squad squad = Armies.addSquad(state, army, SWORDSMAN, PLACE);
		Village capital = capital(kingdom);
		capital.citizens.stream()
			.filter(Citizen::civilianAdult)
			.limit(soldiers)
			.forEach(c -> Armies.enlist(state, squad.id, new SoldierId(capital.id, c.id), SWORDSMAN).orElseThrow());
		return squad;
	}
}
