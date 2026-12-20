package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GolemSpawns {
	public static final int RESPAWN_DAYS = 3;

	private static final int TICK_INTERVAL = 100;
	private static final int NEAR_MARGIN = 48;
	private static final String TAG_PREFIX = "civ_village_";

	private GolemSpawns() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(GolemSpawns::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof IronGolem golem && entity.level() instanceof ServerLevel level
					&& level.dimension() == Level.OVERWORLD) {
				onDeath(level.getServer(), golem);
			}
		});
	}

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % TICK_INTERVAL != 0) {
			return;
		}
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		for (Village village : civ.state().villages) {
			if (playerNear(level, village) && loaded(level, village)) {
				maintain(civ, level, village, day);
			}
		}
	}

	public static void maintain(CivServer civ, ServerLevel level, Village village, long day) {
		if (village.golemDeathDays.removeIf(deathDay -> day - deathDay >= RESPAWN_DAYS)) {
			civ.markDirty();
		}
		int wanted = Kingdoms.of(civ.state(), village.id)
			.filter(k -> k.capitalId == village.id)
			.isPresent() ? 2 : 1;
		int live = countGolems(level, village);
		int blocked = village.golemDeathDays.size();
		int missing = Math.max(0, wanted - live - blocked);
		for (int i = 0; i < missing; i++) {
			BlockPos spot = SpawnSpots.near(level, Positions.toBlockPos(village.centre), EntityTypes.IRON_GOLEM);
			IronGolem golem = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.EVENT);
			if (golem != null) {
				golem.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
				golem.setPlayerCreated(false);
				golem.setPersistenceRequired();
				golem.addTag(TAG_PREFIX + village.id);
				level.addFreshEntity(golem);
			}
		}
	}

	private static void onDeath(MinecraftServer server, IronGolem golem) {
		Optional<Integer> villageId = villageIdOf(golem);
		if (villageId.isEmpty()) {
			return;
		}
		CivServer civ = CivServer.get(server);
		Villages.byId(civ.state(), villageId.get()).ifPresent(village -> {
			long day = civ.state().lastTick / Simulation.DAY_TICKS;
			village.golemDeathDays.add(day);
			civ.markDirty();
		});
	}

	private static Optional<Integer> villageIdOf(IronGolem golem) {
		for (String tag : golem.entityTags()) {
			if (tag.startsWith(TAG_PREFIX)) {
				try {
					return Optional.of(Integer.parseInt(tag.substring(TAG_PREFIX.length())));
				} catch (NumberFormatException ignored) {
				}
			}
		}
		return Optional.empty();
	}

	private static int countGolems(ServerLevel level, Village village) {
		String tag = TAG_PREFIX + village.id;
		double reach = village.buildRadius + NEAR_MARGIN;
		BlockPos centre = Positions.toBlockPos(village.centre);
		AABB box = AABB.ofSize(Vec3.atCenterOf(centre), 2 * reach, 64, 2 * reach);
		List<IronGolem> all = level.getEntitiesOfClass(IronGolem.class, box,
			g -> g.isAlive() && g.entityTags().contains(tag));
		return all.size();
	}

	private static boolean playerNear(ServerLevel level, Village village) {
		double reach = village.buildRadius + NEAR_MARGIN;
		double reachSq = reach * reach;
		return level.players().stream().anyMatch(p -> {
			double dx = p.getX() - village.centre.x();
			double dz = p.getZ() - village.centre.z();
			return dx * dx + dz * dz <= reachSq;
		});
	}

	private static boolean loaded(ServerLevel level, Village village) {
		return level.areEntitiesLoaded(ChunkPos.pack(Positions.toBlockPos(village.centre)));
	}
}
