package io.github.suhass3106.civilizations.world;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.kingdom.LandChange;
import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.LandNews;
import io.github.suhass3106.civilizations.sim.kingdom.LandReport;
import io.github.suhass3106.civilizations.sim.kingdom.LandTaken;
import io.github.suhass3106.civilizations.sim.kingdom.Seats;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TerritoryService {
	private static final Logger LOGGER = LoggerFactory.getLogger(TerritoryService.class);
	private static final int MAX_NEIGHBOUR_SETS = 256;
	private static final int ROWS_PER_TASK = 8;
	private static final int REFRESH_TICKS = 20;

	private final Set<TileKey> pendingTiles = ConcurrentHashMap.newKeySet();
	private final Cache<Area, TerritoryRegion> regions = CacheBuilder.newBuilder().weakValues().build();
	private final Cache<Set<String>, Set<String>> neighbourCache = CacheBuilder.newBuilder()
		.maximumSize(MAX_NEIGHBOUR_SETS)
		.build();
	private final Set<Set<String>> pendingNeighbours = ConcurrentHashMap.newKeySet();
	private final Set<String> readyHolders = ConcurrentHashMap.newKeySet();
	private final Set<String> pendingHolders = ConcurrentHashMap.newKeySet();
	private volatile WorldPlanView planView;
	private final List<Consumer<LandChange>> listeners = new ArrayList<>();
	private volatile Territory territory;
	private Territory changing;
	private Seats failed;
	private volatile LandNews news = LandNews.NONE;
	private Optional<Long> reportDay = Optional.empty();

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
		Territory active = territory;
		return active != null && active.isReady(TileKey.of(chunkX, chunkZ));
	}

	public Optional<Territory> territory(CivServer civ, ServerLevel level) {
		if (level.dimension() != Level.OVERWORLD) {
			return Optional.empty();
		}
		return view(level).map(v -> ensureTerritory(civ.state(), v));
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
				.ifPresent(active -> submit(civ, "neighbours of " + key, () -> pendingNeighbours.remove(key), () -> {
					Set<String> found = Set.copyOf(active.neighboursOf(key));
					if (active == territory) {
						neighbourCache.put(key, found);
					}
					key.forEach(district -> resolveHolder(active, district));
					found.forEach(district -> resolveHolder(active, district));
				}));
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
			if (active == territory) {
				readyHolders.add(districtKey);
			}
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
						region.fill(column, row, active.at(area.minChunkX() + column, area.minChunkZ() + row));
					}
				}
			}
			fillRows(civ, active, region, endRow);
		});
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
		TileKey key = TileKey.of(chunkX, chunkZ);
		return territory(civ, level).flatMap(active -> {
			if (active.isReady(key)) {
				return active.at(chunkX, chunkZ);
			}
			if (pendingTiles.add(key)) {
				submit(civ, "tile " + key, () -> pendingTiles.remove(key), () -> active.tile(key));
			}
			return Optional.empty();
		});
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

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.BORDER_CHANGES.isDue(server.getTickCount(), REFRESH_TICKS)) {
				CivServer.find(server).ifPresent(civ -> civ.territory().follow(civ, server));
			}
		});
	}

	private void follow(CivServer civ, MinecraftServer server) {
		territory(civ, server.overworld()).ifPresent(active -> {
			refresh(civ.state(), civ.territoryExecutor(), server);
			writeReport(civ.state(), civ.territoryExecutor(), server);
		});
	}

	public LandNews news() {
		return news;
	}

	void writeReport(CivWorldState state, Executor worker, BlockableEventLoop<?> server) {
		Territory active = territory;
		long day = Time.day(state.lastTick);
		if (active == null || reportDay.equals(Optional.of(day))) {
			return;
		}
		reportDay = Optional.of(day);
		Supplier<LandReport> report = LandReport.of(state, active, day);
		Background.compute("The report of the land", worker, server, () -> Optional.of(report.get()), found -> {
			if (found.isPresent() && reportDay.equals(Optional.of(day))) {
				news = found.get();
			}
		}, Optional.<LandReport>empty());
	}

	public void onChange(Consumer<LandChange> listener) {
		listeners.add(listener);
	}

	void refresh(CivWorldState state, Executor worker, BlockableEventLoop<?> server) {
		Territory active = territory;
		if (active == null || active == changing) {
			return;
		}
		Seats seats = Seats.of(state);
		if (seats.equals(active.seats()) || seats.equals(failed)) {
			return;
		}
		changing = active;
		Set<String> holders = Set.copyOf(readyHolders);
		Background.compute("The new borders", worker, server, () -> {
			LandChange change = LandChange.of(active, seats);
			holders.forEach(change.after()::prepareHolder);
			return Optional.of(change);
		}, change -> {
			if (territory != active) {
				return;
			}
			changing = null;
			failed = change.isPresent() ? null : seats;
			change.ifPresent(found -> use(found, holders));
			refresh(state, worker, server);
		}, Optional.<LandChange>empty());
	}

	private void use(LandChange change, Set<String> holders) {
		territory = change.after();
		readyHolders.retainAll(holders);
		neighbourCache.invalidateAll();
		regions.asMap().keySet().removeIf(area -> change.now().keySet().stream().anyMatch(area::touches));
		listeners.forEach(listener -> listener.accept(change));
	}

	public void planFlag(CivServer civ, ServerLevel level, Seat seat, Consumer<Optional<LandTaken>> then) {
		territory(civ, level).ifPresent(active -> Background.compute("The land of a flag", civ.territoryExecutor(),
			level.getServer(), () -> Optional.of(LandTaken.planned(active, seat)), then, Optional.empty()));
	}

	Optional<Territory> current(CivWorldState state) {
		return Optional.ofNullable(planView).map(view -> ensureTerritory(state, view));
	}

	public void setTestPlan(WorldPlanView view) {
		this.planView = view;
		this.territory = null;
		this.changing = null;
		this.failed = null;
		this.news = LandNews.NONE;
		this.reportDay = Optional.empty();
		this.pendingTiles.clear();
		this.regions.invalidateAll();
		this.neighbourCache.invalidateAll();
		this.pendingNeighbours.clear();
		this.readyHolders.clear();
		this.pendingHolders.clear();
	}

	private Optional<WorldPlanView> view(ServerLevel level) {
		WorldPlanView existing = this.planView;
		if (existing != null) {
			return Optional.of(existing);
		}
		Optional<WorldPlanView> worldPlan = WorldPlan.of(level).map(WorldPlanView.class::cast);
		worldPlan.ifPresent(plan -> this.planView = plan);
		return worldPlan;
	}

	private Territory ensureTerritory(CivWorldState state, WorldPlanView view) {
		Territory existing = this.territory;
		if (existing != null) {
			return existing;
		}
		Territory created = new Territory(view, state);
		this.territory = created;
		return created;
	}
}
