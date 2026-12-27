package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Wreck;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Healing;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class Wrecks {
	public static final double CREW_LIVES = 0.5;
	public static final double METAL_LEFT = 0.3;
	public static final long STAY_TICKS = Simulation.DAY_TICKS;

	private Wrecks() {
	}

	public static List<SoldierId> destroy(CivWorldState state, UnitType type, Craft craft, BooleanSupplier survives) {
		List<SoldierId> dead = new ArrayList<>();
		for (SoldierId id : List.copyOf(craft.crew.values())) {
			if (!survives.getAsBoolean()) {
				Armies.soldier(state, id).ifPresent(soldier -> Losses.die(state, soldier));
				dead.add(id);
			}
		}
		AirDrop.passengers(state, craft).stream().flatMap(squad -> squad.members.stream()).toList().forEach(soldier -> {
			Losses.die(state, soldier);
			dead.add(soldier.id);
		});
		state.military.crafts.removeIf(other -> other.id == craft.id);
		Armies.squads(state).forEach(squad -> squad.crafts.remove(Integer.valueOf(craft.id)));
		long salvage = metal(type);
		state.military.records.wrecks.add(new Wreck(craft.id, craft.typeId, craft.motion.position(), craft.motion.yaw(),
			salvage, state.lastTick + STAY_TICKS));
		giveMetal(state, type, craft);
		return dead;
	}

	public static void cleanup(CivWorldState state, long tick) {
		state.military.records.wrecks.removeIf(wreck -> wreck.expiresTick() <= tick);
	}

	public static long metal(UnitType type) {
		return (long) Math.floor(type.cost().goods().getOrDefault(Goods.METAL, 0) * METAL_LEFT);
	}

	private static void giveMetal(CivWorldState state, UnitType type, Craft craft) {
		state.villages.stream()
			.filter(village -> Healing.isInside(village, craft.motion.position()))
			.findFirst()
			.ifPresent(village -> village.stockpile.giveBack(Goods.METAL, metal(type)));
	}
}
