package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import io.github.suhass3106.civilizations.ui.view.Outlines;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.stream.Stream;

public final class WorldForecast {
	private static final int MAX_TILES = 2048;
	private static final int MAX_PENDING_TILES = 16;
	private static final int MAX_CELLS = 256;
	private static final int MAX_PENDING_CELLS = 16;

	private record Cell(int x, int z) {
	}

	public record PlannedSettlement(SettlementSite site, long capitalSeed, List<ViewPart.Rect> streets,
			List<ViewPart.Outline> buildings) {
	}

	private final BackgroundCache<TileKey, ForecastTile> tiles;
	private final BackgroundCache<Cell, List<PlannedSettlement>> cells;

	public WorldForecast(Executor executor) {
		this.tiles = new BackgroundCache<>(executor, MAX_TILES, MAX_PENDING_TILES);
		this.cells = new BackgroundCache<>(executor, MAX_CELLS, MAX_PENDING_CELLS);
	}

	public Optional<ForecastTile> tile(WorldPlan plan, TileKey key) {
		return tiles.get(key, () -> new TerrainForecast(plan.sampler()).tile(key, pads(plan, key)));
	}

	private static List<GroundPad> pads(WorldPlan plan, TileKey key) {
		int half = ForecastTile.BLOCKS / 2;
		return plan.sites().near(key.x() * ForecastTile.BLOCKS + half, key.z() * ForecastTile.BLOCKS + half,
			2 * (half + SettlementPlanner.HALF_CAPITAL)).stream().map(SettlementSite::pad).toList();
	}

	public List<PlannedSettlement> readySettlements(WorldPlan plan, MapWindow window) {
		List<PlannedSettlement> found = new ArrayList<>();
		for (int x = cellAt(window.minX()); x <= cellAt(window.minX() + window.blocks()); x++) {
			for (int z = cellAt(window.minZ()); z <= cellAt(window.minZ() + window.blocks()); z++) {
				Cell cell = new Cell(x, z);
				cells.get(cell, () -> plan(plan, cell)).ifPresent(found::addAll);
			}
		}
		return found;
	}

	private static int cellAt(int block) {
		return Math.floorDiv(block, SettlementSites.CELL);
	}

	private static List<PlannedSettlement> plan(WorldPlan world, Cell cell) {
		List<SettlementSite> sites = world.sites().inCell(cell.x(), cell.z());
		return sites.stream().map(site -> planned(world, world.settlement(site.key()), sites.getFirst().seed())).toList();
	}

	private static PlannedSettlement planned(WorldPlan world, SettlementPlan plan, long capitalSeed) {
		List<ViewPart.Rect> streets = Stream.concat(plan.streets().stream(), Stream.of(plan.square()))
			.map(WorldForecast::rect).toList();
		List<ViewPart.Outline> buildings = new ArrayList<>();
		for (Plot plot : plan.plots()) {
			buildings.add(Outlines.of(buildings.size(), plot.definitionId(), plot.origin(),
				world.shapes().get(plot.templateId(), plot.rotation()).at(plot.origin()).footprint(), false));
		}
		return new PlannedSettlement(plan.site(), capitalSeed, streets, List.copyOf(buildings));
	}

	private static ViewPart.Rect rect(Street street) {
		return new ViewPart.Rect(street.minX(), street.minZ(), street.maxX(), street.maxZ());
	}
}
