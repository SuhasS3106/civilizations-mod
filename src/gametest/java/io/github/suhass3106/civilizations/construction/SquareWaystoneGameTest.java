package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.village.BellTickets;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class SquareWaystoneGameTest {
	private static final int LEVELS = 5;
	private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private static final class Site {
		private final Fixture fixture;
		private final Village village;
		private final Template current;
		private final SquareWaystone.Places places;
		private final Pos origin;

		private Site(GameTestHelper context, int offsetX) {
			fixture = new Fixture(context, offsetX);
			origin = Positions.toPos(fixture.at(0, -1, 0));
			current = template(1);
			places = SquareWaystone.places(current, 0).orElseThrow();
			village = new Village(9950, "Waystone test", centre(), 1L);
			village.buildings.add(new Building(village.newId(), Building.TOWN_SQUARE, 1, origin, 0,
				current.at(origin).footprint(), 0, 0, current.id()));
		}

		private Template template(int level) {
			return fixture.civ.templates().get(id(level), 0).orElseThrow();
		}

		private Pos centre() {
			return places.centre().offset(origin.x(), origin.y(), origin.z());
		}

		private Pos behind() {
			return places.behind().offset(origin.x(), origin.y(), origin.z());
		}

		private Pos wantedBell() {
			return SquareWaystone.isAvailable() ? behind() : centre();
		}

		private Pos otherBell() {
			return SquareWaystone.isAvailable() ? centre() : behind();
		}

		private void place(Map<Pos, String> blocks) {
			blocks.forEach((pos, block) -> fixture.level.setBlock(Positions.toBlockPos(pos),
				BlockStrings.parse(block).orElseThrow(), PLACE_FLAGS));
		}

		private void placeAsInTheOtherSetOfMods() {
			Template original = TemplateLoader.load(fixture.level.getServer().getStructureManager(), id(1), 0).orElseThrow();
			if (SquareWaystone.isAvailable()) {
				place(original.at(origin).blocks());
				return;
			}
			Map<Pos, String> withoutUnknownBlocks = new HashMap<>(SquareWaystone.inCentre(original, 0).at(origin).blocks());
			withoutUnknownBlocks.values().removeIf(SquareWaystone::isWaystone);
			place(withoutUnknownBlocks);
		}

		private boolean isBell(Pos pos) {
			return TownBell.isBell(fixture.level, pos);
		}

		private boolean isWaystone(Pos pos) {
			return SquareWaystone.isWaystone(BlockStrings.of(fixture.level.getBlockState(Positions.toBlockPos(pos))));
		}

		private void assertFinished(GameTestHelper context, String when) {
			context.assertTrue(isBell(wantedBell()), "the bell is at its place " + when);
			context.assertTrue(!isBell(otherBell()), "there is no second bell " + when);
			boolean expected = SquareWaystone.isAvailable();
			context.assertValueEqual(isWaystone(centre()), expected, "top half of the waystone " + when);
			context.assertValueEqual(isWaystone(SquareWaystone.below(centre())), expected,
				"bottom half of the waystone " + when);
			context.assertValueEqual(TownBell.at(fixture.level, village), wantedBell(), "position of the bell " + when);
			context.assertValueEqual(SeatLocator.seat(fixture.level, village), wantedBell(), "seat " + when);
		}
	}

	private static String id(int level) {
		return "civilizations:town_square/level_" + level;
	}

	@GameTest(setupTicks = 0)
	public void anExistingSquareFollowsTheInstalledMods(GameTestHelper context) {
		Site site = new Site(context, 10100);
		site.placeAsInTheOtherSetOfMods();
		context.assertTrue(site.isBell(site.otherBell()), "the bell starts at the other place");
		context.assertTrue(SquareConversion.convert(site.fixture.level, site.village), "the square changes");
		site.assertFinished(context, "after the change");
		context.assertTrue(!SquareConversion.convert(site.fixture.level, site.village), "the square changes one time only");
		context.assertTrue(BellTickets.occupy(site.fixture.level, site.village), "the meeting point is at the bell");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aSquareThatAPlayerChangedStaysAsItIs(GameTestHelper context) {
		Site site = new Site(context, 10200);
		site.placeAsInTheOtherSetOfMods();
		BlockPos wanted = Positions.toBlockPos(site.wantedBell());
		site.fixture.level.setBlock(wanted, Blocks.GOLD_BLOCK.defaultBlockState(), PLACE_FLAGS);
		context.assertTrue(!SquareConversion.convert(site.fixture.level, site.village), "the square does not change");
		context.assertTrue(site.fixture.level.getBlockState(wanted).is(Blocks.GOLD_BLOCK), "the block of the player stays");
		context.assertTrue(site.isBell(site.otherBell()), "the bell stays");
		if (SquareWaystone.isAvailable()) {
			context.assertValueEqual(SeatLocator.seat(site.fixture.level, site.village), site.otherBell(),
				"the seat is the bell that stands");
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void buildersPutTheSquareUpAndUpgradesKeepItsCentre(GameTestHelper context) {
		Site site = new Site(context, 10300);
		build(site, new PlacedTemplate(Map.of(), Set.of(), site.origin, Optional.empty()), site.current.at(site.origin));
		site.assertFinished(context, "after the construction");
		List<BlockPos> halves = List.of(Positions.toBlockPos(site.centre()),
			Positions.toBlockPos(SquareWaystone.below(site.centre())));
		List<Optional<BlockEntity>> before = halves.stream()
			.map(pos -> Optional.ofNullable(site.fixture.level.getBlockEntity(pos))).toList();
		PlacedTemplate standing = site.current.at(site.origin);
		for (int level = 2; level <= LEVELS; level++) {
			Template next = site.template(level);
			Pos centre = SquareWaystone.places(next, 0).orElseThrow().centre();
			Pos corner = site.centre().offset(-centre.x(), -centre.y(), -centre.z());
			PlacedTemplate grown = next.at(corner);
			build(site, standing, grown);
			standing = grown;
			String when = "after the upgrade to level " + level;
			context.assertTrue(site.isBell(site.wantedBell()), "the bell is at its place " + when);
			if (SquareWaystone.isAvailable()) {
				for (int half = 0; half < halves.size(); half++) {
					context.assertTrue(site.isWaystone(Positions.toPos(halves.get(half))), "the waystone stands " + when);
					context.assertTrue(site.fixture.level.getBlockEntity(halves.get(half)) == before.get(half).orElseThrow(),
						"it is the same waystone " + when);
				}
			}
		}
		context.succeed();
	}

	private static void build(Site site, PlacedTemplate from, PlacedTemplate to) {
		ConstructionPlanner.planUpgrade(from.blocks(), to.blocks(), columns(to), columns(from), 0, site.origin.y(),
			Set.of(), new WorldTerrain(site.fixture.level))
			.forEach(item -> BlockApplier.apply(site.fixture.level, Optional.empty(), item, false));
	}

	private static Set<Pos> columns(PlacedTemplate placed) {
		return placed.footprint().stream().collect(Collectors.toSet());
	}
}
