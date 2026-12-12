package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.citizen.CitizenBodies;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.citizen.TradeData;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CitizenArrival;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.AABB;

public final class VillagerConversion {
	private static final int ARRIVAL_INTERVAL = 20;

	private VillagerConversion() {
	}

	public record Pending(Villager villager, Citizen record) {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(VillagerConversion::admitArrivals);
		ServerLivingEntityEvents.MOB_CONVERSION.register((previous, converted, params) -> {
			if (previous instanceof CitizenEntity body && previous.level() instanceof ServerLevel level) {
				markTurned(CivServer.get(level.getServer()), body);
			}
		});
	}

	private static void markTurned(CivServer civ, CitizenEntity body) {
		civ.state().villages.stream().filter(v -> v.id == body.villageId()).findFirst().ifPresent(village ->
			village.citizens.stream().filter(c -> c.id == body.citizenId()).findFirst().ifPresent(citizen -> {
				citizen.dead = true;
				village.log(citizen.name + " was turned");
				civ.markDirty();
			}));
	}

	public static List<Pending> prepare(ServerLevel level, Village village, SimConfig config, int radius) {
		List<Villager> villagers = nearbyVillagers(level, village, radius);
		NameGenerator names = new NameGenerator(village.seed);
		List<Pending> pending = new ArrayList<>();
		for (int i = 0; i < villagers.size(); i++) {
			pending.add(new Pending(villagers.get(i), record(level, villagers.get(i), village.nextId + i, names, config)));
		}
		return pending;
	}

	public static void replace(ServerLevel level, Village village, List<Pending> pending) {
		CitizenBodies bodies = CivServer.get(level.getServer()).bodies();
		for (Pending p : pending) {
			if (!p.villager().isAlive()) {
				continue;
			}
			CitizenEntity body = p.villager().convertTo(CivEntities.CITIZEN,
				ConversionParams.single(p.villager(), true, true), converted -> {
					converted.bind(village.id, p.record().id);
					converted.setPersistenceRequired();
				});
			if (body != null) {
				bodies.registerBody(body);
				body.show(p.record());
			}
		}
	}

	public static void admitArrivals(MinecraftServer server) {
		if (server.getTickCount() % ARRIVAL_INTERVAL != 0) {
			return;
		}
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		for (Village village : civ.state().villages.stream()
				.filter(v -> v.status == Village.Status.RULED)
				.sorted(Comparator.comparingInt(v -> v.id)).toList()) {
			List<Villager> arrivals = nearbyVillagers(level, village, village.buildRadius);
			NameGenerator names = new NameGenerator(village.seed);
			for (Villager villager : arrivals) {
				Citizen record = record(level, villager, village.nextId, names, civ.config());
				CitizenArrival.admit(village, record);
				replace(level, village, List.of(new Pending(villager, record)));
				civ.markDirty();
			}
		}
	}

	private static List<Villager> nearbyVillagers(ServerLevel level, Village village, int radius) {
		AABB box = new AABB(
			village.centre.x() - radius, level.getMinY(), village.centre.z() - radius,
			village.centre.x() + radius + 1, level.getMaxY(), village.centre.z() + radius + 1);
		return level.getEntitiesOfClass(Villager.class, box, v -> v.isAlive() && v.getType() == EntityTypes.VILLAGER)
			.stream()
			.filter(v -> village.centre.horizontalDistance(Positions.toPos(v.blockPosition())) <= radius)
			.sorted(Comparator.comparingInt(Villager::getId))
			.toList();
	}

	private static Citizen record(ServerLevel level, Villager villager, int id, NameGenerator names, SimConfig config) {
		VillagerData data = villager.getVillagerData();
		boolean nitwit = data.profession().is(VillagerProfession.NITWIT);
		boolean employed = !nitwit && !data.profession().is(VillagerProfession.NONE);
		String name = villager.hasCustomName() ? villager.getCustomName().getString() : names.forCitizen(id);
		Citizen citizen = new Citizen(id, name, villager.isBaby(), nitwit);
		citizen.job = employed && !villager.isBaby() ? Job.TRADER : Job.IDLE;
		citizen.variant = data.type().unwrapKey().map(key -> key.identifier().toString())
			.orElse("minecraft:plains");
		if (employed) {
			citizen.tradeData = TradeData.of(villager).encode(level.registryAccess());
		}
		if (villager.isBaby()) {
			citizen.childDaysLeft = config.childGrowthDays();
		}
		return citizen;
	}
}
