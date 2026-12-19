package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.UUID;

public final class TestKingdoms {
	private static final PlayerRef SOMEBODY = new PlayerRef(new UUID(0, 77));

	private TestKingdoms() {
	}

	public static Kingdom npc(CivWorldState state, Village village) {
		state.villages.add(village);
		Kingdom kingdom = Kingdoms.create(state, village.name, 0);
		Kingdoms.addVillage(state, kingdom, village);
		return kingdom;
	}

	public static Kingdom ruled(CivWorldState state, Village village, PlayerRef ruler) {
		Kingdom kingdom = npc(state, village);
		kingdom.rulers.add(ruler);
		return kingdom;
	}

	public static Kingdom ruled(CivWorldState state, Village village) {
		return ruled(state, village, SOMEBODY);
	}

	public static void remove(CivWorldState state, Village village) {
		state.villages.remove(village);
		state.kingdoms.removeIf(k -> k.villageIds.contains(village.id));
	}
}
