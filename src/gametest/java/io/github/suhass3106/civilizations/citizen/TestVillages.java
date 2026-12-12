package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Set;
import net.minecraft.server.MinecraftServer;

final class TestVillages {
	private TestVillages() {
	}

	static Village contented(MinecraftServer server, int id, Pos centre) {
		Village village = new Village(id, "Test " + id, centre, 1L);
		village.status = Village.Status.RULED;
		village.food = 1_000_000_000L;
		village.taxRate = 0;
		village.jobTargets.put(Job.BUILDER, 100);
		village.buildings.add(new Building(village.newId(), Building.HOUSE, 1, centre, 0, Set.of(), false, 1000, 0));
		CivServer.get(server).state().villages.add(village);
		return village;
	}
}
