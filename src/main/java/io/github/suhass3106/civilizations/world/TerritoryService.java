package io.github.suhass3106.civilizations.world;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TerritoryService {
	private static final Logger LOGGER = LoggerFactory.getLogger(TerritoryService.class);
	private static final int MAX_CHUNKS = 32768;

	private final Cache<Long, Optional<District>> chunkCache = CacheBuilder.newBuilder()
		.maximumSize(MAX_CHUNKS)
		.build();
	private final Set<Long> pending = ConcurrentHashMap.newKeySet();
	private volatile WorldPlanView planView;
	private volatile Territory territory;

	public static Optional<District> at(ServerLevel level, BlockPos pos) {
		return CivServer.find(level.getServer())
			.flatMap(civ -> civ.territory().at(civ, level, pos.getX() >> 4, pos.getZ() >> 4));
	}

	public static Optional<Holder> holderAt(ServerLevel level, BlockPos pos) {
		return CivServer.find(level.getServer())
			.flatMap(civ -> civ.territory().holderAt(civ, level, pos.getX() >> 4, pos.getZ() >> 4));
	}

	public static Optional<Holder> holder(ServerLevel level, String districtKey) {
		return CivServer.find(level.getServer())
			.flatMap(civ -> civ.territory().holder(civ, level, districtKey));
	}

	public boolean isCached(int chunkX, int chunkZ) {
		return chunkCache.getIfPresent(new ChunkKey(chunkX, chunkZ).packed()) != null;
	}

	public Optional<District> at(CivServer civ, ServerLevel level, int chunkX, int chunkZ) {
		if (level.dimension() != Level.OVERWORLD) {
			return Optional.empty();
		}
		long key = new ChunkKey(chunkX, chunkZ).packed();
		Optional<District> cached = chunkCache.getIfPresent(key);
		if (cached != null) {
			return cached;
		}
		Optional<WorldPlanView> view = view(civ, level);
		if (view.isEmpty()) {
			return Optional.empty();
		}
		if (pending.add(key)) {
			schedule(civ, view.get(), key, chunkX, chunkZ);
		}
		return Optional.empty();
	}

	public Optional<Holder> holderAt(CivServer civ, ServerLevel level, int chunkX, int chunkZ) {
		return at(civ, level, chunkX, chunkZ).flatMap(d -> holder(civ, level, d.key()));
	}

	public Optional<Holder> holder(CivServer civ, ServerLevel level, String districtKey) {
		if (level.dimension() != Level.OVERWORLD) {
			return Optional.empty();
		}
		return view(civ, level).flatMap(v -> ensureTerritory(civ, v).holder(districtKey));
	}

	public void setTestPlan(WorldPlanView view) {
		this.planView = view;
		this.territory = null;
		this.chunkCache.invalidateAll();
		this.pending.clear();
	}

	private void schedule(CivServer civ, WorldPlanView view, long key, int chunkX, int chunkZ) {
		Territory active = ensureTerritory(civ, view);
		try {
			civ.planningExecutor().execute(() -> {
				try {
					chunkCache.put(key, active.at(chunkX, chunkZ));
				} catch (RuntimeException broken) {
					LOGGER.error("Territory lookup failed for chunk {}, {}", chunkX, chunkZ, broken);
				} finally {
					pending.remove(key);
				}
			});
		} catch (RejectedExecutionException stopped) {
			pending.remove(key);
		}
	}

	private Optional<WorldPlanView> view(CivServer civ, ServerLevel level) {
		WorldPlanView existing = this.planView;
		if (existing != null) {
			return Optional.of(existing);
		}
		Optional<WorldPlan> worldPlan = WorldPlan.of(level);
		if (worldPlan.isEmpty()) {
			return Optional.empty();
		}
		WorldPlan plan = worldPlan.get();
		FirstOwners owners = new FirstOwners(plan.seed(), plan.sites(), plan.lands(),
			civ.state().npcOwnsResourceLand, civ.kingdomSettings());
		WorldPlanView bound = new WorldPlanView() {
			@Override
			public SettlementSites sites() {
				return plan.sites();
			}

			@Override
			public ResourceLands lands() {
				return plan.lands();
			}

			@Override
			public FirstOwners firstOwners() {
				return owners;
			}

			@Override
			public WorldSampler sampler() {
				return plan.sampler();
			}
		};
		this.planView = bound;
		return Optional.of(bound);
	}

	private Territory ensureTerritory(CivServer civ, WorldPlanView view) {
		Territory existing = this.territory;
		if (existing != null) {
			return existing;
		}
		Territory created = new Territory(view, civ.state());
		this.territory = created;
		return created;
	}
}
