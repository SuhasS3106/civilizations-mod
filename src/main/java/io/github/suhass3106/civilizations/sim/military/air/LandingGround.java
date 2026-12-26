package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.OptionalDouble;
import java.util.Set;

record LandingGround(AirDrop.Ground ground, Set<Long> taken) implements AirDrop.Ground {
	static LandingGround of(CivWorldState state, int kingdomId, AirDrop.Ground ground) {
		Set<Long> taken = new HashSet<>();
		state.villages.stream().flatMap(village -> village.buildings.stream())
			.flatMap(building -> building.footprint().stream()).forEach(pos -> taken.add(column(pos.x(), pos.z())));
		state.military.armies.stream()
			.filter(army -> army.kingdomId == kingdomId || !Wars.atWar(state, kingdomId, army.kingdomId))
			.flatMap(army -> army.squads.stream()).flatMap(squad -> squad.members.stream())
			.forEach(soldier -> take(taken, soldier.position));
		state.military.crafts.stream().filter(craft -> craft.mission == null)
			.forEach(craft -> take(taken, craft.motion.position()));
		return new LandingGround(village(state, kingdomId, ground), taken);
	}

	private static AirDrop.Ground village(CivWorldState state, int kingdomId, AirDrop.Ground ground) {
		return (x, z) -> state.villages.stream()
			.filter(village -> Math.hypot(village.centre.x() - x, village.centre.z() - z) <= village.buildRadius)
			.flatMap(village -> Kingdoms.of(state, village.id).stream())
			.anyMatch(owner -> owner.id != kingdomId && !Wars.atWar(state, kingdomId, owner.id))
			? OptionalDouble.empty() : ground.dry(x, z);
	}

	private static void take(Set<Long> taken, Vec3d place) {
		taken.add(column((int) Math.floor(place.x()), (int) Math.floor(place.z())));
	}

	private static long column(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	@Override
	public OptionalDouble dry(double x, double z) {
		return taken.contains(column((int) Math.floor(x), (int) Math.floor(z))) ? OptionalDouble.empty()
			: ground.dry(x, z);
	}
}
