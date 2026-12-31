package io.github.suhass3106.civilizations.world;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.github.suhass3106.civilizations.sim.kingdom.Seats;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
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
	private static final int MAX_NEIGHBOUR_SETS = 256;
	private static final int ROWS_PER_TASK = 8;

	private final Cache<Long, Optional<District>> chunkCache = CacheBuilder.newBuilder()
		.maximumSize(MAX_CHUNKS)
		.build();
	private final Set<Long> pending = ConcurrentHashMap.newKeySet();
	private final Cache<Area, TerritoryRegion> regions = CacheBuilder.newBuilder().weakValues().build();
	private final Cache<Set<String>, Set<String>> neighbourCache = CacheBuilder.newBuilder()
		.maximumSize(MAX_NEIGHBOUR_SETS)
		.build();
	private final Set<Set<String>> pendingNeighbours = ConcurrentHashMap.newKeySet();
	private final Set<String> readyHolders = ConcurrentHashMap.newKeySet();
	private final Set<String> pendingHolders = ConcurrentHashMap.newKeySet();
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

	public Optional<Territory> territory(CivServer civ, ServerLevel level) {
		if (level.dimension() != Level.OVERWORLD) {
			return Optional.empty();
		}
		return view(civ, level).map(v -> ensureTerritory(civ, v));
	}

	public TerritoryRegion region(CivServer civ, ServerLevel level, Area area) {
		TerritoryRegion existing = regions.getIfPresent(area);
		if (existing != null) {
			return existing;
		}
		TerritoryRegion created = new TerritoryRegion(area);
		territory(civ, level).ifPresent(active -> {
			regions.put(area, created);
			fillRows(civ, active, created, 0);
		});
		return created;
	}

	public Optional<Set<String>> neighbours(CivServer civ, ServerLevel level, Set<String> owned) {
		if (owned.isEmpty()) {
			return Optional.of(Set.of());
		}
		Set<String> key = Set.copyOf(owned);
		Set<String> known = neighbourCache.getIfPresent(key);
		if (known == null) {
			territory(civ, level)
				.filter(active -> pendingNeighbours.add(key))
				.ifPresent(active -> {
					Seats seats = Seats.of(civ.state());
					submit(civ, "neighbours of " + key, () -> pendingNeighbours.remove(key), () -> {
						Set<String> found = Set.copyOf(active.neighboursOf(key, seats));
						neighbourCache.put(key, found);
						key.forEach(district -> resolveHolder(active, district));
						found.forEach(district -> resolveHolder(active, district));
					});
				});
		}
		return Optional.ofNullable(known);
	}

	public boolean holderReady(CivServer civ, ServerLevel level, String districtKey) {
		if (readyHolders.contains(districtKey)) {
			return true;
		}
		territory(civ, level)
			.filter(active -> pendingHolders.add(districtKey))
			.ifPresent(active -> submit(civ, "holder of " + districtKey, () -> pendingHolders.remove(districtKey),
				() -> resolveHolder(active, districtKey)));
		return false;
	}

	private void resolveHolder(Territory active, String districtKey) {
		if (!readyHolders.contains(districtKey)) {
			active.prepareHolder(districtKey);
			readyHolders.add(districtKey);
		}
	}

	private void fillRows(CivServer civ, Territory active, TerritoryRegion region, int firstRow) {
		Area area = region.area();
		if (firstRow >= area.size()) {
			return;
		}
		int endRow = Math.min(area.size(), firstRow + ROWS_PER_TASK);
		submit(civ, "region " + area, () -> { }, () -> {
			for (int row = firstRow; row < endRow; row++) {
				for (int column = 0; column < area.size(); column++) {
					if (!region.isFilled(column, row)) {
						region.fill(column, row, compute(active, area.minChunkX() + column, area.minChunkZ() + row));
					}
				}
			}
			fillRows(civ, active, region, endRow);
		});
	}

	private Optional<District> compute(Territory active, int chunkX, int chunkZ) {
		long key = new ChunkKey(chunkX, chunkZ).packed();
		Optional<District> cached = chunkCache.getIfPresent(key);
		if (cached != null) {
			return cached;
		}
		Optional<District> computed = active.at(chunkX, chunkZ);
		chunkCache.put(key, computed);
		return computed;
	}

	private static void submit(CivServer civ, String subject, Runnable finished, Runnable work) {
		try {
			civ.territoryExecutor().execute(() -> {
				try {
					work.run();
				} catch (RuntimeException broken) {
					LOGGER.error("Territory work failed for {}", subject, broken);
				} finally {
					finished.run();
				}
			});
		} catch (RejectedExecutionException stopped) {
			finished.run();
		}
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
		if (!holderReady(civ, level, districtKey)) {
			return Optional.empty();
		}
		return territory(civ, level).flatMap(active -> active.holder(districtKey));
	}

	public void setTestPlan(WorldPlanView view) {
		this.planView = view;
		this.territory = null;
		this.chunkCache.invalidateAll();
		this.pending.clear();
		this.regions.invalidateAll();
		this.neighbourCache.invalidateAll();
		this.pendingNeighbours.clear();
		this.readyHolders.clear();
		this.pendingHolders.clear();
	}

	private void schedule(CivServer civ, WorldPlanView view, long key, int chunkX, int chunkZ) {
		Territory active = ensureTerritory(civ, view);
		submit(civ, "chunk " + chunkX + ", " + chunkZ, () -> pending.remove(key),
			() -> compute(active, chunkX, chunkZ));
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
			public Deposits deposits() {
				return plan.deposits();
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
