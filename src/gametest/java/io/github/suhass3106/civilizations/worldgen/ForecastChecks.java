package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.realm.WorldForecast;
import io.github.suhass3106.civilizations.realm.WorldForecast.PlannedSettlement;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

final class ForecastChecks {
	private static final int TILES = 8;
	private static final int TILE_STEP = 11;
	private static final int FIRST_TILE = 40;
	private static final int RADIUS = 40;
	private static final double MIN_AGREEMENT = 0.92;
	private static final long WINDOW_LIMIT_MS = 20_000;
	private static final int WINDOW_CHUNK = 3000;

	private ForecastChecks() {
	}

	static void register() {
		WorldgenCheck.register("mapForecastFillsAWindowFast", ForecastChecks::window);
		WorldgenCheck.register("mapForecastMatchesTheWorld", ForecastChecks::matches);
	}

	private static void window(CheckContext context) {
		WorldPlan plan = WorldPlan.of(context.level()).orElseThrow();
		WorldForecast forecast = new WorldForecast(Runnable::run);
		MapWindow window = MapWindow.around(WINDOW_CHUNK, WINDOW_CHUNK);
		long start = System.nanoTime();
		List<TileKey> keys = window.tilesFromTheMiddle();
		keys.forEach(key -> forecast.tile(plan, key));
		long terrain = millisSince(start);
		start = System.nanoTime();
		forecast.readySettlements(plan, window);
		long settlements = millisSince(start);
		List<PlannedSettlement> planned = forecast.readySettlements(plan, window);
		context.note(keys.size() + " tiles took " + terrain + " ms, " + planned.size() + " settlements took "
			+ settlements + " ms");
		if (terrain + settlements > WINDOW_LIMIT_MS) {
			context.fail("the map window took " + (terrain + settlements) + " ms (limit " + WINDOW_LIMIT_MS + " ms)");
		}
		if (planned.isEmpty() || planned.stream().anyMatch(settlement -> settlement.buildings().isEmpty())) {
			context.fail("the map window has no settlement, or a settlement with no building");
		}
	}

	private static void matches(CheckContext context) {
		WorldPlan plan = WorldPlan.of(context.level()).orElseThrow();
		WorldForecast forecast = new WorldForecast(Runnable::run);
		List<TileKey> keys = new ArrayList<>();
		for (int i = 0; i < TILES; i++) {
			keys.add(new TileKey(FIRST_TILE + i * TILE_STEP, FIRST_TILE - i * TILE_STEP));
		}
		int same = 0;
		int seen = 0;
		for (TileKey key : keys) {
			int half = ForecastTile.BLOCKS / 2;
			int middleX = key.x() * ForecastTile.BLOCKS + half;
			int middleZ = key.z() * ForecastTile.BLOCKS + half;
			context.generate(middleX, middleZ, RADIUS);
			forecast.tile(plan, key);
			ForecastTile tile = forecast.tile(plan, key).orElseThrow();
			int tileSame = 0;
			int tileSeen = 0;
			for (int x = middleX - RADIUS; x < middleX + RADIUS; x += ForecastTile.BLOCKS_PER_CELL) {
				for (int z = middleZ - RADIUS; z < middleZ + RADIUS; z += ForecastTile.BLOCKS_PER_CELL) {
					Optional<Boolean> forecastWet = forecastWet(tile, x, z);
					if (forecastWet.isPresent()) {
						tileSeen++;
						tileSame += forecastWet.get() == wet(context, x + 2, z + 2) ? 1 : 0;
					}
				}
			}
			context.note("tile " + key.x() + ", " + key.z() + " (" + plan.sampler().biome(middleX, middleZ) + "): "
				+ tileSame + " of " + tileSeen + " cells agree");
			same += tileSame;
			seen += tileSeen;
		}
		double agreement = same / (double) seen;
		if (agreement < MIN_AGREEMENT) {
			context.fail("only " + agreement + " of the forecast agrees with the world on water and land");
		}
		SettlementSite site = SettlementChecks.site(context, true, 0, 0);
		if (plan.sites().near(site.x(), site.z(), 1).isEmpty()) {
			context.fail("the forecast does not know the settlement that the world has");
		}
	}

	private static Optional<Boolean> forecastWet(ForecastTile tile, int x, int z) {
		MapTerrain.Kind kind = MapTerrain.kind(tile.cell((x - tile.minX()) / ForecastTile.BLOCKS_PER_CELL,
			(z - tile.minZ()) / ForecastTile.BLOCKS_PER_CELL));
		if (kind == MapTerrain.Kind.SNOW) {
			return Optional.empty();
		}
		return Optional.of(kind == MapTerrain.Kind.WATER || kind == MapTerrain.Kind.DEEP_WATER);
	}

	private static boolean wet(CheckContext context, int x, int z) {
		int top = context.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		BlockState state = context.level().getBlockState(new BlockPos(x, top, z));
		return state.getFluidState().is(FluidTags.WATER) || state.is(Blocks.ICE);
	}

	private static long millisSince(long start) {
		return (System.nanoTime() - start) / 1_000_000;
	}
}
