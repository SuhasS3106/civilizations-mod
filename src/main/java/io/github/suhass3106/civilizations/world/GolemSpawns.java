package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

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
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof IronGolem golem && level.dimension() == Level.OVERWORLD) {
				onUnload(level.getServer(), golem);
			}
		});
		ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) ->
			CivServer.find(server).ifPresent(civ ->
				civ.state().villages.forEach(village -> followLoaded(civ, server.overworld(), village))));
	}

	public static void tick(MinecraftServer server) {
		if (!TickSlot.GOLEMS.isDue(server.getTickCount(), TICK_INTERVAL)) {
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
		adoptLoaded(civ, level, village);
		followLoaded(civ, level, village);
		forgetLost(civ, level, village);
		int blocked = village.golemDeathDays.size();
		int missing = Math.max(0, wanted - village.golems.size() - blocked);
		for (int i = 0; i < missing; i++) {
			BlockPos spot = SpawnSpots.onGround(level, Positions.toBlockPos(village.centre), EntityTypes.IRON_GOLEM);
			IronGolem golem = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.EVENT);
			if (golem != null) {
				golem.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
				golem.setPlayerCreated(false);
				golem.setPersistenceRequired();
				golem.addTag(TAG_PREFIX + village.id);
				if (level.addFreshEntity(golem)) {
					village.golems.put(golem.getUUID(), Positions.toPos(golem.blockPosition()));
					civ.markDirty();
				}
			}
		}
	}

	private static void adoptLoaded(CivServer civ, ServerLevel level, Village village) {
		String tag = TAG_PREFIX + village.id;
		for (IronGolem golem : level.getEntities(EntityTypes.IRON_GOLEM,
				g -> g.isAlive() && g.entityTags().contains(tag))) {
			if (village.golems.putIfAbsent(golem.getUUID(), Positions.toPos(golem.blockPosition())) == null) {
				civ.markDirty();
			}
		}
	}

	private static void followLoaded(CivServer civ, ServerLevel level, Village village) {
		village.golems.replaceAll((id, lastSeen) -> {
			Entity golem = level.getEntity(id);
			Pos now = golem == null ? lastSeen : Positions.toPos(golem.blockPosition());
			if (!now.equals(lastSeen)) {
				civ.markDirty();
			}
			return now;
		});
	}

	private static void forgetLost(CivServer civ, ServerLevel level, Village village) {
		if (village.golems.entrySet().removeIf(entry -> level.getEntity(entry.getKey()) == null
				&& isActive(level, Positions.toBlockPos(entry.getValue())))) {
			civ.markDirty();
		}
	}

	private static boolean isActive(ServerLevel level, BlockPos pos) {
		return level.areEntitiesLoaded(ChunkPos.pack(pos)) && level.isPositionEntityTicking(pos);
	}

	private static void onUnload(MinecraftServer server, IronGolem golem) {
		CivServer.find(server).ifPresent(civ -> villageIdOf(golem)
			.flatMap(id -> Villages.byId(civ.state(), id))
			.filter(village -> village.golems.containsKey(golem.getUUID()))
			.ifPresent(village -> {
				Entity.RemovalReason reason = golem.getRemovalReason();
				if (reason != null && !reason.shouldSave()) {
					village.golems.remove(golem.getUUID());
				} else {
					village.golems.put(golem.getUUID(), Positions.toPos(golem.blockPosition()));
				}
				civ.markDirty();
			}));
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
			village.golems.remove(golem.getUUID());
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
