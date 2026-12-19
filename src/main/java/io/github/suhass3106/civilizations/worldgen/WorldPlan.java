package io.github.suhass3106.civilizations.worldgen;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.util.concurrent.UncheckedExecutionException;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.Templates;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.TemplateShapes;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WorldPlan implements GroundPlan {
	private static final Logger LOGGER = LoggerFactory.getLogger(WorldPlan.class);
	private static final int MAX_CHUNKS = 16384;
	private static final int MAX_SETTLEMENTS = 256;
	private static final int CHUNK = 16;

	private record Near(ChunkPos chunk, int reach) {
	}

	private final WorldSampler sampler;
	private final TemplateShapes shapes;
	private final SettlementSites sites;
	private final Cache<Near, List<SettlementSite>> near = CacheBuilder.newBuilder().maximumSize(MAX_CHUNKS).build();
	private final Cache<SiteKey, SettlementPlan> settlements =
		CacheBuilder.newBuilder().maximumSize(MAX_SETTLEMENTS).build();

	private final Cache<SiteKey, TakenGround> taken = CacheBuilder.newBuilder().maximumSize(MAX_SETTLEMENTS).build();

	public WorldPlan(long seed, WorldSampler sampler, TemplateShapes shapes) {
		this.sampler = sampler;
		this.shapes = shapes;
		this.sites = new SettlementSites(seed, sampler);
	}

	public static GroundPlan create(ServerLevel level, WorldSampler sampler) {
		TemplateShapes shapes = new GeneratorTemplates(new Templates(level.getServer()), CivilizationsMod.DEFINITIONS.all());
		try {
			SettlementPlanner.plan(sample(false), shapes);
			SettlementPlanner.plan(sample(true), shapes);
		} catch (IllegalStateException e) {
			LOGGER.error("This world gets no settlements: {}", e.getMessage());
			return GroundPlan.NONE;
		}
		return new WorldPlan(level.getSeed(), sampler, shapes);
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
		return sitesNear(chunk, reach).stream().map(WorldPlan::pad).toList();
	}

	@Override
	public boolean hasRoomForPlant(int x, int z, int radius) {
		return sitesNear(ChunkPos.containing(new BlockPos(x, 0, z)), TakenGround.EDGE + radius).stream().noneMatch(site ->
			cached(taken, site.key(), () -> new TakenGround(settlement(site.key()), shapes)).near(x, z, radius));
	}

	public SettlementSites sites() {
		return sites;
	}

	public WorldSampler sampler() {
		return sampler;
	}

	public TemplateShapes shapes() {
		return shapes;
	}

	public SettlementPlan settlement(SiteKey key) {
		return cached(settlements, key, () -> SettlementPlanner.plan(sites.inCell(key.cellX(), key.cellZ()).stream()
			.filter(site -> site.key().equals(key)).findFirst().orElseThrow(), shapes));
	}

	public List<SettlementPlan> touching(ChunkPos chunk) {
		return sitesNear(chunk, 0).stream().map(site -> settlement(site.key())).toList();
	}

	public static GroundPad pad(SettlementSite site) {
		int half = site.capital() ? SettlementPlanner.HALF_CAPITAL : SettlementPlanner.HALF_VILLAGE;
		return new GroundPad(site.x(), site.z(), half, half, site.surfaceY());
	}

	private List<SettlementSite> sitesNear(ChunkPos chunk, int reach) {
		return cached(near, new Near(chunk, reach), () -> sites
			.near(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), 2 * (SettlementPlanner.HALF_CAPITAL + CHUNK) + reach)
			.stream().filter(site -> GroundPlan.distance(pad(site), chunk) <= reach).toList());
	}

	private static <K, V> V cached(Cache<K, V> cache, K key, Callable<V> loader) {
		try {
			return cache.get(key, loader);
		} catch (ExecutionException | UncheckedExecutionException e) {
			throw new IllegalStateException("The world plan failed for " + key, e.getCause());
		}
	}
}
