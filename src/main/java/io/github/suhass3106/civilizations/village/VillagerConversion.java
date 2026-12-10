package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.AABB;

public final class VillagerConversion {
	private VillagerConversion() {
	}

	public static List<Citizen> records(ServerLevel level, Village village, SimConfig config, int radius) {
		List<Villager> villagers = nearbyVillagers(level, village, radius);
		NameGenerator names = new NameGenerator(village.seed);
		List<Citizen> records = new ArrayList<>();
		for (int i = 0; i < villagers.size(); i++) {
			records.add(record(villagers.get(i), village.nextId + i, names));
		}
		return records;
	}

	private static List<Villager> nearbyVillagers(ServerLevel level, Village village, int radius) {
		AABB box = new AABB(
			village.centre.x() - radius, level.getMinY(), village.centre.z() - radius,
			village.centre.x() + radius + 1, level.getMaxY(), village.centre.z() + radius + 1);
		return level.getEntitiesOfClass(Villager.class, box, Villager::isAlive).stream()
			.filter(v -> village.centre.horizontalDistance(Positions.toPos(v.blockPosition())) <= radius)
			.sorted(Comparator.comparingInt(Villager::getId))
			.toList();
	}

	private static Citizen record(Villager villager, int id, NameGenerator names) {
		VillagerData data = villager.getVillagerData();
		boolean nitwit = data.profession().is(VillagerProfession.NITWIT);
		boolean employed = !nitwit && !data.profession().is(VillagerProfession.NONE);
		Citizen citizen = new Citizen(id, names.forCitizen(id), villager.isBaby(), nitwit);
		citizen.job = employed ? Job.TRADER : Job.IDLE;
		return citizen;
	}
}
