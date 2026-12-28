package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.HullBoxes;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class SolidCraftGameTest {
	private static final Vec3 PLACE = new Vec3(4.5, 1, 4.5);
	private static final double HIGH = 60;

	private static CraftBody craft(GameTestHelper h, String unit, Vec3 place) {
		CraftShape shape = CraftShape.of(CivilizationsMod.MILITARY.catalog().unit("civilizations:" + unit).orElseThrow());
		Vec3 at = h.absoluteVec(place);
		CraftBody body = CraftBody.spawn(h.getLevel(), shape, CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0)).orElseThrow();
		TestCleanup.onFinish(h, body::discard);
		CraftCollision.know(body);
		return body;
	}

	private static Player person(GameTestHelper h, Vec3 at) {
		Player player = h.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(at);
		return player;
	}

	private static Player onTheDeck(GameTestHelper h, CraftBody ship, double ahead) {
		Player player = person(h, ship.position().add(3, HullBoxes.top(ship.shape()) + 1, ahead));
		player.move(MoverType.SELF, new Vec3(0, -3, 0));
		return player;
	}

	@GameTest
	public void playerStandsOnTheDeckOfACarrier(GameTestHelper h) {
		CraftBody carrier = craft(h, "aircraft_carrier", PLACE.add(0, HIGH, 0));
		Player player = onTheDeck(h, carrier, 5);
		h.assertTrue(player.onGround(), "the player falls through the deck");
		h.assertTrue(Math.abs(player.getY() - carrier.getY() - HullBoxes.top(carrier.shape())) < 0.01,
			"the player is " + (player.getY() - carrier.getY()) + " above the water");
		h.assertTrue(CraftCollision.standsOnACraft(player), "the server thinks that the player flies");
		h.succeed();
	}

	private static Pig pig(GameTestHelper h, Vec3 at) {
		Pig pig = EntityTypes.PIG.create(h.getLevel(), EntitySpawnReason.COMMAND);
		pig.setNoAi(true);
		pig.setPos(at);
		h.getLevel().addFreshEntity(pig);
		TestCleanup.onFinish(h, pig::discard);
		return pig;
	}

	private static Pig pigOnTheDeck(GameTestHelper h, CraftBody ship) {
		return pig(h, ship.position().add(3, HullBoxes.top(ship.shape()), -6));
	}

	private static Vec3 onTheHull(CraftBody ship, Entity rider) {
		return rider.position().subtract(ship.position()).yRot((float) Math.toRadians(ship.getYRot()));
	}

	@GameTest
	public void riderMovesWithTheShip(GameTestHelper h) {
		CraftBody carrier = craft(h, "aircraft_carrier", PLACE.add(0, HIGH, 0));
		Pig rider = pigOnTheDeck(h, carrier);
		Vec3 before = onTheHull(carrier, rider);
		for (int i = 0; i < 40; i++) {
			CraftMotion now = carrier.motion();
			carrier.moveTo(CraftMotion.at(now.position().add(new Vec3d(0, 0, 0.3)), now.yaw() + 0.5));
			rider.move(MoverType.SELF, new Vec3(0, -0.08, 0));
		}
		double way = before.distanceTo(onTheHull(carrier, rider));
		h.assertTrue(way < 0.3, "the rider moved " + way + " blocks on the deck");
		h.succeed();
	}

	@GameTest
	public void riderStaysOnAShipThatSinksAndRises(GameTestHelper h) {
		CraftBody carrier = craft(h, "aircraft_carrier", PLACE.add(0, HIGH, 0));
		Pig rider = pigOnTheDeck(h, carrier);
		for (int i = 0; i < 20; i++) {
			carrier.moveTo(CraftMotion.at(carrier.motion().position().add(new Vec3d(0, i < 10 ? -0.3 : 0.3, 0)), 0));
			rider.move(MoverType.SELF, new Vec3(0, -0.08, 0));
			h.assertTrue(CraftCollision.standsOnACraft(rider), "the rider leaves the deck at step " + i);
		}
		h.succeed();
	}

	@GameTest
	public void playerDoesNotGoThroughATank(GameTestHelper h) {
		CraftBody tank = craft(h, "battle_tank", PLACE.add(0, HIGH, 0));
		Player player = person(h, tank.position().add(5, 0, 0));
		player.move(MoverType.SELF, new Vec3(-10, 0, 0));
		double side = player.getX() - tank.getX();
		h.assertTrue(side >= tank.shape().width() / 2, "the player is " + side + " from the middle");
		h.succeed();
	}

	@GameTest
	public void playerDoesNotGoThroughABridge(GameTestHelper h) {
		CraftBody cruiser = craft(h, "cruiser", PLACE.add(0, HIGH, 0));
		double deck = HullBoxes.top(cruiser.shape());
		Player player = person(h, cruiser.position().add(3.8, deck, 8));
		player.move(MoverType.SELF, new Vec3(-8, 0, 0));
		double side = player.getX() - cruiser.getX();
		h.assertTrue(side >= 2.375, "the player is " + side + " from the middle of the bridge");
		h.succeed();
	}

	@GameTest
	public void playerStandsOnTheRoofOfABridge(GameTestHelper h) {
		CraftBody cruiser = craft(h, "cruiser", PLACE.add(0, HIGH, 0));
		Player player = person(h, cruiser.position().add(2, 4, -2));
		player.move(MoverType.SELF, new Vec3(0, -4, 0));
		h.assertTrue(player.onGround(), "the player falls through the roof");
		h.assertTrue(Math.abs(player.getY() - cruiser.getY() - 2.5) < 0.01,
			"the player is " + (player.getY() - cruiser.getY()) + " above the water");
		h.assertTrue(CraftCollision.standsOnACraft(player), "the server thinks that the player flies");
		h.succeed();
	}

	@GameTest
	public void captainGetsOutBesideTheBridge(GameTestHelper h) {
		CraftBody cruiser = craft(h, "cruiser", PLACE.add(0, HIGH, 0));
		Player player = person(h, cruiser.position().add(0, 6.3, 7.8));
		Vec3 place = cruiser.getDismountLocationForPassenger(player);
		player.setPos(place);
		h.assertTrue(h.getLevel().noCollision(player), "the player stands in the ship at " + place);
		h.assertTrue(CraftCollision.standsOnACraft(player), "the player is not on the deck");
		h.succeed();
	}

	@GameTest
	public void movingTankPushesAnAnimalAway(GameTestHelper h) {
		CraftBody tank = craft(h, "battle_tank", PLACE.add(0, HIGH, 0));
		Pig pig = pig(h, tank.position().add(0.5, 0, 3.5));
		for (int i = 0; i < 5; i++) {
			tank.moveTo(CraftMotion.at(tank.motion().position().add(new Vec3d(0, 0, 0.3)), 0));
		}
		h.assertTrue(HullBoxes.pushedOut(tank.shape(), tank.motion(),
			new Vec3d(pig.getX(), pig.getY(), pig.getZ()), 0.44, 0.9).isEmpty(), "the pig is in the tank");
		h.succeed();
	}

	@GameTest
	public void driverDoesNotCollideWithTheVehicle(GameTestHelper h) {
		CraftBody tank = craft(h, "battle_tank", PLACE.add(0, HIGH, 0));
		ServerPlayer driver = MockPlayers.make(h);
		TestCleanup.onFinish(h, () -> MockPlayers.leave(h.getLevel().getServer(), driver));
		tank.interact(driver, InteractionHand.MAIN_HAND, Vec3.ZERO);
		h.assertTrue(driver.getVehicle() == tank, "the player is not in the tank");
		h.assertFalse(CraftCollision.isStopped(driver), "the driver collides");
		h.succeed();
	}

	@GameTest
	public void carsPushEachOtherApart(GameTestHelper h) {
		CraftBody tank = craft(h, "battle_tank", PLACE);
		CraftBody car = craft(h, "armoured_car", PLACE.add(2.2, 0, 0));
		CraftMotion slow = new CraftMotion(tank.motion().position(), 0, 0, 0, 0.1);
		CraftMotion tankNext = CraftCollision.apart(tank, tank.motion(), slow);
		tank.moveTo(slow);
		CraftMotion carNext = CraftCollision.apart(car, car.motion(), car.motion());
		double tankWay = slow.position().x() - tankNext.position().x();
		double carWay = carNext.position().x() - car.motion().position().x();
		h.assertTrue(tankWay > 0, "the tank does not move away");
		h.assertTrue(carWay > tankWay, "the car moved " + carWay + " and the tank " + tankWay);
		h.succeed();
	}

	private static boolean stays(GameTestHelper h, String unit, Block block) {
		CraftBody body = craft(h, unit, PLACE);
		ServerPlayer driver = MockPlayers.make(h);
		TestCleanup.onFinish(h, () -> MockPlayers.leave(h.getLevel().getServer(), driver));
		body.interact(driver, InteractionHand.MAIN_HAND, Vec3.ZERO);
		BlockPos place = BlockPos.containing(body.position().add(0, 0, 2));
		h.getLevel().setBlock(place, block.defaultBlockState(), Block.UPDATE_ALL);
		body.moveTo(new CraftMotion(body.motion().position(), 0, 0, 0, 0.1));
		body.tick();
		return h.getLevel().getBlockState(place).is(block);
	}

	@GameTest
	public void battleTankBreaksAFence(GameTestHelper h) {
		h.assertFalse(stays(h, "battle_tank", Blocks.OAK_FENCE), "the fence is still there");
		h.succeed();
	}

	private static boolean staysInATown(GameTestHelper h, int villageId, boolean isPeaceOpen) {
		CivWorldState state = CivServer.get(h.getLevel().getServer()).state();
		Village town = new Village(villageId, "Fences " + villageId,
			Positions.toPos(BlockPos.containing(h.absoluteVec(PLACE))), 1L);
		town.buildRadius = 10;
		TestKingdoms.npc(state, town);
		boolean before = CivilizationsMod.CONFIG.vehiclesBreakBlocksInPeace();
		CivilizationsMod.CONFIG.vehiclesBreakBlocksInPeace(isPeaceOpen);
		try {
			return stays(h, "battle_tank", Blocks.OAK_FENCE);
		} finally {
			CivilizationsMod.CONFIG.vehiclesBreakBlocksInPeace(before);
			TestKingdoms.remove(state, town);
		}
	}

	@GameTest
	public void battleTankBreaksAFenceOfATownInPeace(GameTestHelper h) {
		h.assertFalse(staysInATown(h, 19971, true), "the fence of the town is still there");
		h.succeed();
	}

	@GameTest
	public void peaceRuleProtectsTheFenceOfATown(GameTestHelper h) {
		h.assertTrue(staysInATown(h, 19973, false), "the fence of the town is broken");
		h.succeed();
	}

	@GameTest
	public void battleTankBreaksGlass(GameTestHelper h) {
		h.assertFalse(stays(h, "battle_tank", Blocks.GLASS), "the glass is still there");
		h.succeed();
	}

	@GameTest
	public void armouredCarDoesNotBreakAFence(GameTestHelper h) {
		h.assertTrue(stays(h, "armoured_car", Blocks.OAK_FENCE), "the fence is broken");
		h.succeed();
	}

	@GameTest
	public void tankDoesNotBreakStone(GameTestHelper h) {
		h.assertTrue(stays(h, "battle_tank", Blocks.STONE), "the stone is broken");
		h.succeed();
	}
}
