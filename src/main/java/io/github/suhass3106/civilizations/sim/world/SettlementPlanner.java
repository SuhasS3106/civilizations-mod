package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Exit;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plant;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.WallPart;
import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.Stream;

public final class SettlementPlanner {
	public static final int HALF_VILLAGE = 64;
	public static final int HALF_CAPITAL = 96;

	static final int BEDS_PER_HOUSE = 3;

	private static final int FOOD_PER_BED = 2;
	private static final int FOOD_PER_FIELD = 40;
	private static final int ATTEMPTS = 8;

	private SettlementPlanner() {
	}

	static int fields(int houses) {
		return Math.ceilDiv(houses * BEDS_PER_HOUSE * FOOD_PER_BED, FOOD_PER_FIELD);
	}

	public static SettlementPlan plan(SettlementSite site, TemplateShapes shapes) {
		return plan(site, shapes, GreenerySettings.DEFAULT);
	}

	public static SettlementPlan plan(SettlementSite site, TemplateShapes shapes, GreenerySettings greenery) {
		SplittableRandom random = new SplittableRandom(site.seed());
		int fewest = site.capital() ? 30 : 10;
		int most = site.capital() ? 40 : 15;
		int wanted = random.nextInt(fewest, most + 1);
		ShapeBook book = new ShapeBook(shapes);
		SettlementLayout best = null;
		long bestSeed = 0;
		for (int i = 0; i < ATTEMPTS && (best == null || houses(best) < wanted); i++) {
			long seed = random.nextLong();
			SettlementLayout layout = layout(site, book, wanted, seed);
			if (best == null || houses(layout) > houses(best)) {
				best = layout;
				bestSeed = seed;
			}
		}
		if (houses(best) < fewest) {
			throw book.doesNotFit(Building.HOUSE, 1);
		}
		if (houses(best) < wanted) {
			best = layout(site, book, houses(best), bestSeed);
		}
		return assemble(site, best, random.split(), greenery);
	}

	private static SettlementLayout layout(SettlementSite site, ShapeBook book, int houses, long seed) {
		return new SettlementLayout(book, site.capital(), site.capital() ? HALF_CAPITAL : HALF_VILLAGE, houses, seed);
	}

	private static int houses(SettlementLayout layout) {
		return layout.count(Building.HOUSE);
	}

	private static SettlementPlan assemble(SettlementSite site, SettlementLayout layout, SplittableRandom random,
			GreenerySettings greenery) {
		List<Street> streets = layout.lines().stream()
			.map(line -> street(site, line.area(), line.kind() == StreetGrid.Kind.MAIN)).toList();
		List<Plot> plots = layout.placed().stream().filter(p -> !p.park())
			.map(p -> new Plot(p.definitionId(), p.level(), p.shape().templateId(),
				inWorld(site, p.shape().originFor(p.area())), p.shape().rotation())).toList();
		List<WallPart> wall = layout.wall().stream()
			.map(p -> new WallPart(p.shape().templateId(), inWorld(site, p.shape().originFor(p.area())),
				p.shape().rotation())).toList();
		List<Plant> plants = Greenery.plants(layout, random, greenery).entrySet().stream()
			.map(e -> new Plant(inWorld(site, e.getKey()), e.getValue())).toList();
		List<Pos> lamps = layout.lamps().stream().map(lamp -> inWorld(site, lamp)).toList();
		int half = layout.whole().maxX();
		List<Exit> exits = Stream.of(CardinalDir.values())
			.map(out -> new Exit(site.x() + out.dx() * half, site.z() + out.dz() * half, out.dx(), out.dz())).toList();
		return new SettlementPlan(site, inWorld(site, new Pos(0, 2, 0)), street(site, layout.square(), true),
			streets, plots, wall, plants, exits, lamps);
	}

	private static Street street(SettlementSite site, Area local, boolean main) {
		Area area = local.shifted(site.x(), site.z());
		return new Street(area.minX(), area.minZ(), area.maxX(), area.maxZ(), main);
	}

	private static Pos inWorld(SettlementSite site, Pos local) {
		return local.offset(site.x(), site.surfaceY(), site.z());
	}
}
