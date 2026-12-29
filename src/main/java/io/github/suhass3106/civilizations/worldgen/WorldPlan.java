package io.github.suhass3106.civilizations.worldgen;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.util.concurrent.UncheckedExecutionException;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.config.ConfigMapping;
import io.github.suhass3106.civilizations.construction.Templates;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.NpcResourceLand;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.GreenerySettings;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.RoadPlan;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import io.github.suhass3106.civilizations.sim.world.RoadPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Exit;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.world.SlowWork;
import io.github.suhass3106.civilizations.sim.world.TemplateShapes;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WorldPlan implements GroundPlan, WorldPlanView {
	public static final int SEARCH_CELLS = 6;

	private static final int START_DISTANCE = 27;
	private static final int NEAR_DISTANCE = 256;
	private static final Logger LOGGER = LoggerFactory.getLogger(WorldPlan.class);
	private static final int MAX_CHUNKS = 16384;
	private static final int MAX_SETTLEMENTS = 256;
	private static final int CHUNK = 16;
	private static final int PREPARE_DISTANCE = 512;

	private static final int CHUNK_BITS = 4;
	private static final int MAX_ROAD_CELLS = 64;

	private record Near(ChunkPos chunk, int reach) {
	}

	private record Cell(int x, int z) {
	}

	private record CellRoads(List<RoadPlan> plans, Map<ChunkPos, List<RoadColumn>> columns) {
	}

	private static final CellRoads NO_ROADS = new CellRoads(List.of(), Map.of());

	private final long seed;
	private final WorldSampler sampler;
	private final TemplateShapes shapes;
	private final SettlementSites sites;
	private final ResourceLands lands;
	private final Deposits deposits;
	private final FirstOwners firstOwners;
	private final GreenerySettings greenery;
	private final boolean settlementRoads;
	private final Cache<Near, List<SettlementSite>> near = CacheBuilder.newBuilder().maximumSize(MAX_CHUNKS).build();
	private final Cache<SiteKey, SettlementPlan> baseSettlements =
		CacheBuilder.newBuilder().maximumSize(MAX_SETTLEMENTS).build();
	private final Cache<SiteKey, SettlementPlan> settlements =
		CacheBuilder.newBuilder().maximumSize(MAX_SETTLEMENTS).build();
	private final Cache<Cell, CellRoads> roads = CacheBuilder.newBuilder().maximumSize(MAX_ROAD_CELLS).build();
	private final Cache<SiteKey, TakenGround> taken = CacheBuilder.newBuilder().maximumSize(MAX_SETTLEMENTS).build();

	public WorldPlan(long seed, WorldSampler sampler, TemplateShapes shapes, boolean npcOwnsResourceLand,
			KingdomSettings settings, GreenerySettings greenery, boolean settlementRoads) {
		this.seed = seed;
		this.sampler = sampler;
		this.shapes = shapes;
		this.sites = new SettlementSites(seed, sampler);
		this.lands = new ResourceLands(seed, sampler, sites);
		this.deposits = new Deposits(seed, sampler, sites);
		this.firstOwners = new FirstOwners(seed, sites, lands, npcOwnsResourceLand, settings);
		this.greenery = greenery;
		this.settlementRoads = settlementRoads;
	}

	public Optional<BlockPos> startNear(BlockPos natural) {
		return sites.nearest(natural.getX(), natural.getZ(), SEARCH_CELLS, site -> !site.capital())
			.flatMap(site -> settlement(site.key()).exits().stream()
				.map(exit -> new BlockPos(exit.x() + exit.dx() * START_DISTANCE, 0, exit.z() + exit.dz() * START_DISTANCE))
				.min(Comparator.comparingDouble(natural::distSqr)));
	}

	public boolean isNearASettlement(BlockPos place) {
		return sites.nearest(place.getX(), place.getZ(), 1, site -> true)
			.filter(site -> Math.hypot(site.x() - place.getX(), site.z() - place.getZ()) <= NEAR_DISTANCE)
			.isPresent();
	}

	public static GroundPlan create(ServerLevel level, WorldSampler sampler) {
		TemplateShapes shapes = new GeneratorTemplates(new Templates(level.getServer()), CivilizationsMod.DEFINITIONS.all());
		GreenerySettings greenery = ConfigMapping.greenerySettings(CivilizationsMod.CONFIG);
		try {
			SettlementPlanner.plan(sample(false), shapes, greenery);
			SettlementPlanner.plan(sample(true), shapes, greenery);
		} catch (IllegalStateException e) {
			LOGGER.error("This world gets no settlements: {}", e.getMessage());
			return GroundPlan.NONE;
		}
		KingdomSettings settings = ConfigMapping.kingdomSettings(CivilizationsMod.CONFIG);
		boolean npcOwns = settings.npcOwnsResourceLand() == NpcResourceLand.ON
			|| (settings.npcOwnsResourceLand() == NpcResourceLand.AUTO && !level.getServer().isDedicatedServer());
		return new WorldPlan(level.getSeed(), sampler, shapes, npcOwns, settings, greenery,
			CivilizationsMod.CONFIG.settlementRoads());
	}

	private static SettlementSite sample(boolean capital) {
		return new SettlementSite(new SiteKey(0, 0, 0), capital, 0, 0, 0, "", 0);
	}

	public static Optional<WorldPlan> of(ServerLevel level) {
		return PlannedLevel.of(level.getChunkSource().randomState())
			.map(PlannedLevel::ground)
			.filter(WorldPlan.class::isInstance)
			.map(WorldPlan.class::cast);
	}

	@Override
	public List<GroundPad> padsNear(ChunkPos chunk, int reach) {
		return sitesNear(chunk, reach).stream().map(SettlementSite::pad).toList();
	}

	@Override
	public boolean hasRoomForPlant(int x, int z, int radius) {
		return sitesNear(ChunkPos.containing(new BlockPos(x, 0, z)), TakenGround.EDGE + radius).stream().noneMatch(site ->
			cached(taken, site.key(), () -> new TakenGround(settlement(site.key()), shapes)).near(x, z, radius));
	}

	@Override
	public SettlementSites sites() {
		return sites;
	}

	@Override
	public ResourceLands lands() {
		return lands;
	}

	@Override
	public FirstOwners firstOwners() {
		return firstOwners;
	}

	@Override
	public WorldSampler sampler() {
		return sampler;
	}

	@Override
	public Deposits deposits() {
		return deposits;
	}

	public long seed() {
		return seed;
	}

	public TemplateShapes shapes() {
		return shapes;
	}

	private SettlementPlan baseSettlement(SiteKey key) {
		return cached(baseSettlements, key, () -> SettlementPlanner.plan(sites.inCell(key.cellX(), key.cellZ()).stream()
			.filter(site -> site.key().equals(key)).findFirst().orElseThrow(), shapes, greenery));
	}

	public SettlementPlan settlement(SiteKey key) {
		return cached(settlements, key, () -> {
			SettlementPlan base = baseSettlement(key);
			return base.withConnectedExits(connectedExits(base, roads(key.cellX(), key.cellZ())));
		});
	}

	private static Set<CardinalDir> connectedExits(SettlementPlan plan, List<RoadPlan> cellRoads) {
		Set<CardinalDir> connected = EnumSet.noneOf(CardinalDir.class);
		SiteKey key = plan.site().key();
		for (RoadPlan road : cellRoads) {
			if (road.line().isEmpty()) {
				continue;
			}
			if (road.from().equals(key)) {
				addMatchingExit(plan, road.line().getFirst().x(), road.line().getFirst().z(), connected);
			}
			if (road.to().equals(key)) {
				addMatchingExit(plan, road.line().getLast().x(), road.line().getLast().z(), connected);
			}
		}
		return connected;
	}

	private static void addMatchingExit(SettlementPlan plan, int x, int z, Set<CardinalDir> connected) {
		for (Exit exit : plan.exits()) {
			if (exit.x() == x && exit.z() == z) {
				for (CardinalDir dir : CardinalDir.values()) {
					if (dir.dx() == exit.dx() && dir.dz() == exit.dz()) {
						connected.add(dir);
					}
				}
			}
		}
	}

	public List<SettlementPlan> touching(ChunkPos chunk) {
		return sitesNear(chunk, 0).stream().map(site -> settlement(site.key())).toList();
	}

	public List<RoadPlan> roads(int cellX, int cellZ) {
		return cellRoads(cellX, cellZ).plans();
	}

	@Override
	public List<RoadColumn> roadColumns(int minX, int minZ, int maxX, int maxZ) {
		List<RoadColumn> found = new ArrayList<>();
		for (int cellX = firstCell(minX); cellX <= lastCell(maxX); cellX++) {
			for (int cellZ = firstCell(minZ); cellZ <= lastCell(maxZ); cellZ++) {
				Map<ChunkPos, List<RoadColumn>> columns = cellRoads(cellX, cellZ).columns();
				for (int x = minX >> CHUNK_BITS; x <= maxX >> CHUNK_BITS; x++) {
					for (int z = minZ >> CHUNK_BITS; z <= maxZ >> CHUNK_BITS; z++) {
						for (RoadColumn column : columns.getOrDefault(new ChunkPos(x, z), List.of())) {
							if (column.x() >= minX && column.x() <= maxX && column.z() >= minZ && column.z() <= maxZ) {
								found.add(column);
							}
						}
					}
				}
			}
		}
		return found;
	}

	private static int firstCell(int min) {
		return Math.floorDiv(min + RoadPlanner.FREE_BORDER, SettlementSites.CELL);
	}

	private static int lastCell(int max) {
		return Math.floorDiv(max - RoadPlanner.FREE_BORDER, SettlementSites.CELL);
	}

	public boolean settlementRoads() {
		return settlementRoads;
	}

	private CellRoads cellRoads(int cellX, int cellZ) {
		if (!settlementRoads) {
			return NO_ROADS;
		}
		return cached(roads, new Cell(cellX, cellZ), () -> {
			List<RoadPlan> plans = RoadPlanner.plan(
				sites.inCell(cellX, cellZ).stream().map(site -> baseSettlement(site.key())).toList(), sampler);
			return new CellRoads(plans, plans.stream().flatMap(plan -> plan.columns().stream())
				.collect(Collectors.groupingBy(column -> new ChunkPos(column.x() >> CHUNK_BITS, column.z() >> CHUNK_BITS))));
		});
	}

	private List<SettlementSite> sitesNear(ChunkPos chunk, int reach) {
		return cached(near, new Near(chunk, reach), () -> {
			int x = chunk.getMiddleBlockX();
			int z = chunk.getMiddleBlockZ();
			sites.prepareNear(x, z, PREPARE_DISTANCE, Util.backgroundExecutor());
			return sites.near(x, z, 2 * (SettlementPlanner.HALF_CAPITAL + CHUNK) + reach)
				.stream().filter(site -> GroundPlan.distance(site.pad(), chunk) <= reach).toList();
		});
	}

	private static <K, V> V cached(Cache<K, V> cache, K key, Callable<V> loader) {
		try {
			V ready = cache.getIfPresent(key);
			return ready != null ? ready
				: SlowWork.onTheServerThread("world plan " + key, () -> cache.get(key, loader));
		} catch (ExecutionException | UncheckedExecutionException e) {
			throw new IllegalStateException("The world plan failed for " + key, e.getCause());
		}
	}
}
