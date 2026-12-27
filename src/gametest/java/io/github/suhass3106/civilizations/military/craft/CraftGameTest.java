package io.github.suhass3106.civilizations.military.craft;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.craft.RotorMovement;
import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CraftGameTest {
	private static final Input SHIFT = new Input(false, false, false, false, false, true, false);
	private static final Input FORWARD = new Input(true, false, false, false, false, false, false);
	private static final Vec3 PLACE = new Vec3(4.5, 1, 4.5);
	private static final double HIGH = 60;

	private static CraftBody craft(GameTestHelper h, SampleCraft sample, int length, double height, double speed) {
		Vec3 at = h.absoluteVec(PLACE.add(0, height, 0));
		CraftMotion start = new CraftMotion(new Vec3d(at.x, at.y, at.z), 0, 0, 0, speed);
		CraftBody body = CraftBody.spawn(h.getLevel(), sample.shape(length), start).orElseThrow();
		TestCleanup.onFinish(h, body::discard);
		return body;
	}

	private static CraftBody tank(GameTestHelper h) {
		return craft(h, SampleCraft.TANK, SampleCraft.TANK.length(), 0, 0);
	}

	private static CraftBody flying(GameTestHelper h) {
		return craft(h, SampleCraft.AIRCRAFT, SampleCraft.AIRCRAFT.length(), HIGH, 0.9);
	}

	@GameTest
	public void onlySolidBlocksAtTheSurfaceStopAShip(GameTestHelper h) {
		BlockPos place = h.absolutePos(BlockPos.ZERO).atY(h.getLevel().getSeaLevel() - 1);
		BlockState before = h.getLevel().getBlockState(place);
		TestCleanup.onFinish(h, () -> h.getLevel().setBlock(place, before, Block.UPDATE_CLIENTS));
		Map<Block, Boolean> walls = Map.of(Blocks.STONE_BRICKS, true, Blocks.WATER, false, Blocks.AIR, false,
			Blocks.ICE, false, Blocks.PACKED_ICE, false);
		walls.forEach((block, isWall) -> {
			h.getLevel().setBlock(place, block.defaultBlockState(), Block.UPDATE_CLIENTS);
			h.assertValueEqual(SeaWatch.isWall(h.getLevel(), new Pos(place.getX(), 0, place.getZ())), isWall, block.toString());
		});
		h.succeed();
	}

	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(h.absoluteVec(PLACE));
		TestCleanup.onFinish(h, player::stopRiding);
		return player;
	}

	private static InteractionResult rightClick(ServerPlayer player, CraftBody body) {
		return body.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static CraftMotion next(CraftBody body, CraftControl control) {
		return body.movement().step(body.motion(), control, body.profile(), body.ground());
	}

	@GameTest
	public void rightClickGivesTheDriverSeat(GameTestHelper h) {
		CraftBody body = tank(h);
		ServerPlayer player = player(h);
		h.assertValueEqual(rightClick(player, body), InteractionResult.SUCCESS, "right click");
		h.assertTrue(body.driver().filter(player::equals).isPresent(), "the player drives");
		h.succeed();
	}

	@GameTest
	public void secondPlayerGetsNoDriverSeat(GameTestHelper h) {
		CraftBody body = tank(h);
		ServerPlayer first = player(h);
		ServerPlayer second = player(h);
		rightClick(first, body);
		h.assertValueEqual(rightClick(second, body), InteractionResult.FAIL, "right click of the second player");
		h.assertTrue(body.driver().filter(first::equals).isPresent(), "the first player drives");
		h.assertFalse(second.isPassenger(), "the second player stands");
		h.succeed();
	}

	@GameTest
	public void sneakLeavesTheTank(GameTestHelper h) {
		CraftBody body = tank(h);
		ServerPlayer player = player(h);
		rightClick(player, body);
		player.setLastClientInput(SHIFT);
		player.setShiftKeyDown(true);
		player.rideTick();
		h.assertFalse(player.isPassenger(), "the player is out of the tank");
		h.succeed();
	}

	@GameTest(maxTicks = 60)
	public void pilotLeavesWithTheExitKeyAndNotWithShift(GameTestHelper h) {
		CraftBody body = flying(h);
		ServerPlayer player = player(h);
		rightClick(player, body);
		player.setLastClientInput(SHIFT);
		player.setShiftKeyDown(true);
		for (int i = 1; i <= 40; i++) {
			body.tick();
			player.rideTick();
			h.assertTrue(player.isPassenger(), "the pilot is inside after " + i + " ticks");
		}
		h.assertFalse(CraftDriving.leave(player, body.getId() + 1), "the id of another craft");
		h.assertTrue(CraftDriving.leave(player, body.getId()), "the exit key works");
		h.assertFalse(player.isPassenger(), "the pilot is out");
		h.succeed();
	}

	@GameTest
	public void helicopterGoesDownWithShiftAndKeepsItsPilot(GameTestHelper h) {
		CraftShape shape = CraftShape.of(CivilizationsMod.MILITARY.catalog().unit("civilizations:helicopter").orElseThrow());
		Vec3 at = h.absoluteVec(PLACE.add(0, HIGH, 0));
		CraftBody body = CraftBody.spawn(h.getLevel(), shape, CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0)).orElseThrow();
		TestCleanup.onFinish(h, body::discard);
		ServerPlayer player = player(h);
		rightClick(player, body);
		player.setLastClientInput(SHIFT);
		player.setShiftKeyDown(true);
		Flight flight = Flight.of(body.motion());
		for (int i = 1; i <= 20; i++) {
			flight = RotorMovement.step(flight, Attitude.of(0, 10, 5), -1, body.pilotLimits(), body.ground());
			h.assertTrue(body.accept(flight.motion(), false), "the server refuses tick " + i);
			body.tick();
			player.rideTick();
			h.assertTrue(player.isPassenger(), "the pilot is out after " + i + " ticks");
		}
		h.assertTrue(body.getY() < at.y - 3, "the helicopter did not go down");
		h.assertTrue(CraftDriving.leave(player, body.getId()), "the exit key does not work");
		h.succeed();
	}

	@GameTest
	public void onlyAJetGetsTheSpeedOfTheBooster(GameTestHelper h) {
		CraftBody body = flying(h);
		ServerPlayer player = player(h);
		rightClick(player, body);
		CraftMotion before = body.motion();
		CraftMotion boosted = new CraftMotion(before.position().add(new Vec3d(0, 0, 3)), 0, 0, 0, 3.2);
		h.assertFalse(CraftDriving.move(player, body.getId(), boosted, true), "a propeller aircraft has no booster");
		h.succeed();
	}

	@GameTest
	public void serverAcceptsTheRealMovement(GameTestHelper h) {
		CraftBody body = flying(h);
		ServerPlayer player = player(h);
		rightClick(player, body);
		CraftMotion next = next(body, new CraftControl(1, 0, 30, -10, false));
		h.assertTrue(CraftDriving.move(player, body.getId(), next), "the server accepts the step");
		h.assertValueEqual(body.motion(), next, "motion");
		h.succeed();
	}

	@GameTest
	public void serverPutsACheatingCraftBack(GameTestHelper h) {
		CraftBody body = flying(h);
		ServerPlayer player = player(h);
		rightClick(player, body);
		CraftMotion before = body.motion();
		CraftMotion far = new CraftMotion(before.position().add(new Vec3d(50, 0, 0)), 0, 0, 0, before.speed());
		h.assertFalse(CraftDriving.move(player, body.getId(), far), "the server refuses 50 blocks");
		h.assertValueEqual(body.motion(), before, "motion");
		h.assertTrue(Math.abs(body.getX() - before.position().x()) < 1.0E-6, "the craft did not move");
		h.succeed();
	}

	@GameTest
	public void onlyTheDriverMovesTheCraft(GameTestHelper h) {
		CraftBody body = tank(h);
		ServerPlayer driver = player(h);
		ServerPlayer other = player(h);
		rightClick(driver, body);
		CraftMotion next = next(body, new CraftControl(1, 1, 0, 0, false));
		h.assertFalse(CraftDriving.move(other, body.getId(), next), "the other player moves the tank");
		h.assertTrue(CraftDriving.move(driver, body.getId(), next), "the driver moves the tank");
		h.succeed();
	}

	@GameTest
	public void disconnectPutsThePlayerOnSafeGround(GameTestHelper h) {
		CraftBody body = flying(h);
		ServerPlayer player = player(h);
		rightClick(player, body);
		h.assertTrue(player.getY() > h.absoluteVec(PLACE).y + HIGH / 2, "the player is in the air");
		CraftDriving.leaveSafely(player);
		h.assertFalse(player.isPassenger(), "the player is out");
		double ground = body.ground().height(player.getX(), player.getZ());
		h.assertTrue(Math.abs(player.getY() - ground) < 0.01, "the player is " + (player.getY() - ground) + " above ground");
		h.succeed();
	}

	@GameTest
	public void emptyAircraftInTheAirCrashes(GameTestHelper h) {
		CraftBody body = flying(h);
		body.setYRot(0);
		double pitch = 0;
		int ticks = 0;
		while (!body.isRemoved() && ticks < 1200) {
			body.tick();
			ticks++;
			h.assertTrue(ticks > 40 || !body.isRemoved(), "the aircraft goes away at once");
			pitch = body.motion().pitch();
		}
		h.assertTrue(body.isRemoved(), "the aircraft does not crash");
		h.assertTrue(pitch > 10, "the nose did not fall: " + pitch);
		h.succeed();
	}

	@GameTest
	public void softLandingWithoutAPilotDoesNoDamage(GameTestHelper h) {
		CraftBody body = craft(h, SampleCraft.AIRCRAFT, SampleCraft.AIRCRAFT.length(), 0, 0.3);
		for (int i = 0; i < 100; i++) {
			body.tick();
			h.assertFalse(body.isRemoved(), "the aircraft is gone in tick " + i);
		}
		h.assertValueEqual(body.motion().speed(), 0.0, "speed");
		h.succeed();
	}

	@GameTest
	public void shipPartsFollowTheTurn(GameTestHelper h) {
		CraftBody ship = craft(h, SampleCraft.SHIP, 64, HIGH, 0.3);
		List<CraftPart> parts = ship.parts();
		h.assertValueEqual(parts.size(), 9, "parts");
		CraftMotion motion = ship.motion();
		for (int yaw = 0; yaw <= 90; yaw++) {
			ship.moveTo(new CraftMotion(motion.position(), yaw, 0, 0, 0.3));
			double radians = Math.toRadians(yaw);
			for (int i = 0; i < parts.size(); i++) {
				double along = SampleCraft.SHIP.partOffset(64, i);
				Vec3 line = ship.position().add(-Math.sin(radians) * along, 0, Math.cos(radians) * along);
				h.assertTrue(parts.get(i).position().distanceTo(line) < 0.1, "part " + i + " at " + yaw + " degrees");
			}
		}
		h.succeed();
	}

	@GameTest
	public void shipPartsGoAwayWithTheShip(GameTestHelper h) {
		CraftBody ship = craft(h, SampleCraft.SHIP, 28, HIGH, 0);
		List<CraftPart> parts = ship.parts();
		ship.discard();
		h.assertTrue(parts.stream().allMatch(CraftPart::isRemoved), "all parts are gone");
		h.succeed();
	}

	@GameTest
	public void deckCarriesAPlayer(GameTestHelper h) {
		CraftBody ship = craft(h, SampleCraft.SHIP, 64, HIGH, 0);
		ServerPlayer driver = player(h);
		ServerPlayer walker = player(h);
		rightClick(driver, ship);
		h.assertValueEqual(ship.parts().getLast().interact(walker, InteractionHand.MAIN_HAND, Vec3.ZERO),
			InteractionResult.SUCCESS, "right click on the bow");
		h.assertTrue(walker.getVehicle() instanceof DeckAnchor, "the player rides an anchor");
		DeckAnchor anchor = (DeckAnchor) walker.getVehicle();
		walker.setYRot(0);
		walker.setLastClientInput(FORWARD);
		for (int i = 0; i < 400; i++) {
			CraftMotion now = ship.motion();
			ship.moveTo(new CraftMotion(now.position().add(new Vec3d(0.01, 0, 0)), Math.min(90, i), 0, 0, 0.1));
			anchor.setOldPosAndRot();
			anchor.tick();
			walker.rideTick();
			h.assertTrue(walker.isPassenger(), "the player stays on the deck in tick " + i);
			double height = walker.getY() - ship.getY() - SampleCraft.SHIP.seatHeight();
			h.assertTrue(Math.abs(height) < 0.01, "height above the deck " + height);
			h.assertTrue(walker.position().distanceTo(ship.position()) < 33, "the player is on the ship");
		}
		h.assertTrue(Math.abs(anchor.spot().along()) > 10 || Math.abs(anchor.spot().across()) > 2, "the player walked");
		h.succeed();
	}

	private static int command(GameTestHelper h, String command) throws CommandSyntaxException {
		CommandSourceStack source = h.getLevel().getServer().createCommandSourceStack()
			.withLevel(h.getLevel())
			.withPosition(h.absoluteVec(PLACE))
			.withPermission(LevelBasedPermissionSet.GAMEMASTER);
		return h.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	@GameTest
	public void commandPlacesATankButNoShipOnLand(GameTestHelper h) throws CommandSyntaxException {
		h.assertValueEqual(command(h, "civ debug craft tank"), 1, "tank command");
		List<CraftBody> found = h.getLevel().getEntitiesOfClass(CraftBody.class,
			AABB.ofSize(h.absoluteVec(PLACE), 24, 24, 24),
			body -> body.shape().equals(SampleCraft.TANK.shape()) && body.driver().isEmpty());
		h.assertFalse(found.isEmpty(), "a tank is there");
		found.forEach(CraftBody::discard);
		h.assertValueEqual(command(h, "civ debug craft ship 64"), 0, "ship command on land");
		h.succeed();
	}
}
