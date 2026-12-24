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
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

public final class BuildCommandsGameTest {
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
		return add(fixture, Building.TOWN_HALL, 1, fixture.at(5, 0, -10).atY(fixture.floorY), 7,
			new Effects(0, 0, 0, 48, true, 0));
	}

	private static Building house(Fixture fixture, int dx) {
		return add(fixture, Building.HOUSE, 1, fixture.at(dx, 0, 20).atY(fixture.floorY), 7, new Effects(3, 0, 0, 0, false, 0));
	}

	private static void roadToSecondLevelEntrance(Fixture fixture, Building hall) {
		String template = fixture.civ.definitions().get(hall.definitionId()).orElseThrow().levels().get(1).template();
		Pos entrance = fixture.civ.templates().get(template, hall.rotation()).orElseThrow().at(hall.origin()).entrance();
		int entranceDx = entrance.x() - fixture.base.getX();
		int streetDz = entrance.z() - fixture.base.getZ() + 1;
		fixture.roadEast(1, 4, 0);
		fixture.roadSouth(4, 0, streetDz);
		fixture.roadEast(4, entranceDx, streetDz);
	}

	@GameTest(setupTicks = 0)
	public void upgradeTownHallRaisesRadiusAfterFinish(GameTestHelper context) throws CommandSyntaxException {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9111, 500);
			Building hall = townHall(fixture);
			fixture.forceScanArea();
			house(fixture, 0);
			house(fixture, 10);
			roadToSecondLevelEntrance(fixture, hall);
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
			context.assertValueEqual(fixture.village, before, "village after the refusal");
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
