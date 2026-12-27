package io.github.suhass3106.civilizations.construction;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementQuery;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class BuildCommandsGameTest {
	private static final int DEMOLITION_TICKS = 100;

	private static CommandSourceStack gamemaster(ServerPlayer player) {
		return player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
	}

	private static int run(GameTestHelper context, ServerPlayer player, String command) throws CommandSyntaxException {
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command, gamemaster(player));
	}

	private static Building add(Fixture fixture, String definition, int level, BlockPos origin, int size, Effects effects) {
		Set<Pos> footprint = new HashSet<>();
		for (int x = 0; x < size; x++) {
			for (int z = 0; z < size; z++) {
				footprint.add(new Pos(origin.getX() + x, origin.getY(), origin.getZ() + z));
			}
		}
		Building building = new Building(fixture.village.newId(), definition, level,
			new Pos(origin.getX(), origin.getY(), origin.getZ()), 0, footprint, effects.beds(), effects.jobSlots());
		fixture.village.buildings.add(building);
		fixture.village.buildingEffects.put(building.id(), effects);
		return building;
	}

	private static Building townHall(Fixture fixture) {
		fixture.village.buildRadius = 48;
		return add(fixture, Building.TOWN_HALL, 1, fixture.at(9, 0, -10).atY(fixture.floorY), 7,
			new Effects(0, 0, 0, 48, true, 0));
	}

	private static Building house(Fixture fixture, int dx) {
		return add(fixture, Building.HOUSE, 1, fixture.at(dx, 0, 20).atY(fixture.floorY), 7, new Effects(3, 0, 0, 0, false, 0));
	}

	private static void roadToTheEntrance(Fixture fixture, Building hall) {
		String template = fixture.civ.definitions().get(hall.definitionId()).orElseThrow().levels().getFirst().template();
		Pos entrance = fixture.civ.templates().get(template, hall.rotation()).orElseThrow().at(hall.origin()).entrance();
		int entranceDx = entrance.x() - fixture.base.getX();
		int streetDz = entrance.z() - fixture.base.getZ() + 1;
		fixture.roadEast(1, 2, 0);
		fixture.roadSouth(2, 0, streetDz);
		fixture.roadEast(2, entranceDx, streetDz);
	}

	@GameTest(setupTicks = 0)
	public void upgradeTownHallKeepsItsEntranceAndRaisesTheRadius(GameTestHelper context) throws CommandSyntaxException {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9111, 500);
			Building hall = townHall(fixture);
			fixture.forceScanArea();
			house(fixture, 0);
			house(fixture, 10);
			roadToTheEntrance(fixture, hall);
			int result = run(context, player, "civ build upgrade " + hall.id());
			context.assertValueEqual(result, 1, "upgrade command result");
			context.assertValueEqual(fixture.village.constructionQueue.size(), 1, "queued jobs");
			context.assertValueEqual(fixture.village.constructionQueue.get(0).type, ConstructionJob.Type.UPGRADE, "job type");
			run(context, player, "civ build finish");
			context.assertValueEqual(fixture.village.buildRadius, 96, "build radius after the upgrade");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void upgradeWithoutHousesIsRefused(GameTestHelper context) throws CommandSyntaxException {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9112, 500);
			Building hall = townHall(fixture);
			fixture.forceScanArea();
			Village before = fixture.village.copy();
			context.assertValueEqual(run(context, player, "civ build upgrade " + hall.id()), 0, "upgrade command result");
			context.assertTrue(fixture.village.sameContent(before), "village after the refusal");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void demolishQueuesJobAndCostsCoins(GameTestHelper context) throws CommandSyntaxException {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9113, 200);
			Building house = house(fixture, 0);
			context.assertValueEqual(run(context, player, "civ build demolish " + house.id()), 1, "demolish command result");
			context.assertValueEqual(fixture.village.treasury.balance(), 190L, "treasury");
			context.assertValueEqual(fixture.village.constructionQueue.get(0).type, ConstructionJob.Type.DEMOLISH, "job type");
			context.assertValueEqual(run(context, player, "civ build list"), 1, "list command result");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	private static Building standingHouse(Fixture fixture, int id, String model, PlacedTemplate placed, Pos origin) {
		Building house = new Building(id, Building.HOUSE, 1, origin, 0, placed.footprint(), 3, 0, model);
		fixture.village.buildings.add(house);
		return house;
	}

	private static void putInWorld(Fixture fixture, PlacedTemplate placed) {
		placed.blocks().forEach((pos, block) -> fixture.level.setBlock(Positions.toBlockPos(pos),
			BlockStrings.parse(block).orElseThrow(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	private static void takeFromWorld(Fixture fixture, PlacedTemplate placed) {
		placed.blocks().keySet().forEach(pos -> fixture.level.setBlock(Positions.toBlockPos(pos),
			Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	private static List<String> houseModels(Fixture fixture) {
		return fixture.civ.definitions().get(Building.HOUSE).orElseThrow().levels().getFirst().templates();
	}

	@GameTest(setupTicks = 0)
	public void aHouseOfAnOldWorldIsKnownByItsBlocks(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9116, 200);
			Pos origin = Positions.toPos(fixture.at(0, 0, 20).atY(fixture.floorY));
			context.assertTrue(houseModels(fixture).size() > 1, "the house has more than one model");
			for (String model : houseModels(fixture)) {
				Template template = fixture.civ.templates().get(model, 0).orElseThrow();
				PlacedTemplate placed = template.at(origin);
				putInWorld(fixture, placed);
				Building house = standingHouse(fixture, fixture.village.newId(), Building.UNKNOWN_MODEL, placed, origin);
				context.assertTrue(BuildingModels.standing(fixture.level, house).orElseThrow().equals(template),
					"the blocks show " + model);
				takeFromWorld(fixture, placed);
			}
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void demolitionRemovesTheWholeModelAndLeavesFlatGround(GameTestHelper context) throws CommandSyntaxException {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9117, 200);
			Pos origin = Positions.toPos(fixture.at(0, 0, 20).atY(fixture.floorY));
			String model = houseModels(fixture).getLast();
			PlacedTemplate placed = fixture.civ.templates().get(model, 0).orElseThrow().at(origin);
			putInWorld(fixture, placed);
			Building house = standingHouse(fixture, fixture.village.newId(), model, placed, origin);
			context.assertValueEqual(run(context, player, "civ build demolish " + house.id()), 1, "demolish command result");
			run(context, player, "civ build finish");
			for (int tick = 0; tick < DEMOLITION_TICKS && !fixture.village.backlog.isEmpty(); tick++) {
				fixture.tickAlone();
			}
			context.assertTrue(fixture.village.backlog.isEmpty(), "the demolition is complete");
			for (Pos pos : placed.blocks().keySet()) {
				BlockState left = fixture.level.getBlockState(Positions.toBlockPos(pos));
				context.assertTrue(pos.y() == origin.y() ? left.is(Blocks.DIRT) : left.isAir(), left + " is left at " + pos);
			}
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void unknownBuildingIdGivesMessage(GameTestHelper context) throws CommandSyntaxException {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9114, 200);
			context.assertValueEqual(run(context, player, "civ build upgrade 999"), 0, "upgrade result");
			context.assertValueEqual(run(context, player, "civ build demolish 999"), 0, "demolish result");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void placementQueryAnswersVerdict(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9115, 200);
			BlockPos origin = fixture.at(5, 0, 5).atY(fixture.floorY);
			Optional<PlacementVerdict> verdict = PlacementPayloadHandler.answer(
				player, new PlacementQuery("civilizations:house", 1, origin, 0));
			context.assertTrue(verdict.isPresent(), "a verdict");
			context.assertTrue(verdict.get().problems().contains("NOT_ON_ROAD"), "problems: " + verdict.get().problems());
			context.assertValueEqual(verdict.get().origin(), origin, "origin");
			context.assertTrue(PlacementPayloadHandler.answer(
				player, new PlacementQuery("civilizations:house", 1, origin, 0)).isEmpty(), "second query is throttled");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}
}
