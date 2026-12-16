package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.rail.train.CarInterior;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.RiderMode;
import io.github.suhass3106.civilizations.sim.rail.train.RiderSpot;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.train.TrainAnchor;
import io.github.suhass3106.civilizations.train.TrainEntity;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

public final class TrainRidingGameTest {
	private static final List<CarKind> LC = List.of(CarKind.LOCOMOTIVE, CarKind.COACH);
	private static final List<CarKind> LCC = List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.COACH);
	private static final Input FORWARD = new Input(true, false, false, false, false, false, false);
	private static final Input SHIFT = new Input(false, false, false, false, false, true, false);

	private static TrainRiders riders(GameTestHelper h) {
		return TrainLine.civ(h).trainBodies().riders();
	}

	@SuppressWarnings("removal")
	private static ServerPlayer player(GameTestHelper h, TrainLine line) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		player.snapTo((line.chunkX << 4) + 2, line.y + 1, line.z + 2, 0, 0);
		TestCleanup.onFinish(h, () -> {
			player.stopRiding();
			riders(h).spots().remove(player.getUUID());
		});
		return player;
	}

	private static TrainEntity car(TrainLine line, int index) {
		return line.entities().stream().filter(e -> e.carIndex() == index).findFirst().orElseThrow();
	}

	private static RiderSpot spot(GameTestHelper h, ServerPlayer player) {
		return riders(h).spot(player.getUUID()).orElseThrow(() -> new AssertionError("no spot"));
	}

	private static void shown(GameTestHelper h, TrainLine line, int cars) {
		h.assertValueEqual(line.entities().size(), cars, "cars shown");
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void playerBoardsADockedCoach(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 10, LC, true);
		ServerPlayer[] player = new ServerPlayer[1];
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 2))
			.thenExecute(() -> {
				player[0] = player(h, line);
				h.assertValueEqual(car(line, 1).interact(player[0], InteractionHand.MAIN_HAND, Vec3.ZERO),
					InteractionResult.SUCCESS, "board");
				h.assertTrue(player[0].getVehicle() instanceof TrainAnchor, "rides an anchor");
				h.assertValueEqual(spot(h, player[0]).mode(), RiderMode.WALKING, "walking");
			})
			.thenIdle(2)
			.thenExecute(() -> h.assertTrue(Math.abs(player[0].getY() - (line.y + CarInterior.FLOOR)) < 0.05,
				"feet on the floor: " + (player[0].getY() - line.y)))
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void playerCannotBoardAMovingTrain(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 11, LC, true);
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 2))
			.thenExecute(() -> {
				ServerPlayer player = player(h, line);
				line.train.phase = TrainPhase.BRAKING;
				InteractionResult result = car(line, 1).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
				line.train.phase = TrainPhase.DOCKED;
				h.assertValueEqual(result, InteractionResult.FAIL, "refused");
				h.assertFalse(player.isPassenger(), "not riding");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void shiftDoesNothingWhileMoving(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 12, LC, true);
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 2))
			.thenExecute(() -> {
				ServerPlayer player = player(h, line);
				car(line, 1).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
				CivServer civ = TrainLine.civ(h);
				line.train.phase = TrainPhase.BRAKING;
				boolean moving = riders(h).mayDismount(player, civ);
				line.train.phase = TrainPhase.DOCKED;
				h.assertFalse(moving, "may not leave a moving train");
				h.assertTrue(riders(h).mayDismount(player, civ), "may leave a docked train");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void shiftAtTheStationLandsOnTheTrack(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 13, LC, true);
		ServerPlayer[] player = new ServerPlayer[1];
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 2))
			.thenExecute(() -> {
				player[0] = player(h, line);
				car(line, 1).interact(player[0], InteractionHand.MAIN_HAND, Vec3.ZERO);
			})
			.thenIdle(2)
			.thenExecute(() -> {
				player[0].setShiftKeyDown(true);
				player[0].rideTick();
				player[0].setShiftKeyDown(false);
				h.assertFalse(player[0].isPassenger(), "got off");
				h.assertTrue(Math.abs(player[0].getZ() - line.z) < 0.1, "on the centre line: " + (player[0].getZ() - line.z));
				h.assertTrue(Math.abs(player[0].getY() - line.y) < 0.2, "on the bed: " + (player[0].getY() - line.y));
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void stoppingDismountsRiders(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 14, LC, true);
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 2))
			.thenExecute(() -> {
				ServerPlayer player = player(h, line);
				car(line, 1).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
				riders(h).dismountOntoTrack(player, TrainLine.civ(h));
				h.assertFalse(player.isPassenger(), "not a passenger");
				h.assertTrue(riders(h).spot(player.getUUID()).isEmpty(), "spot removed");
				h.assertTrue(Math.abs(player.getZ() - line.z) < 0.1, "on the centre line");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void rightClickSitsAndShiftStandsUp(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 15, LC, true);
		ServerPlayer[] player = new ServerPlayer[1];
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 2))
			.thenExecute(() -> {
				player[0] = player(h, line);
				car(line, 1).interact(player[0], InteractionHand.MAIN_HAND, Vec3.ZERO);
				car(line, 1).interact(player[0], InteractionHand.MAIN_HAND, Vec3.ZERO);
				h.assertValueEqual(spot(h, player[0]).mode(), RiderMode.SEATED, "seated");
				player[0].setLastClientInput(SHIFT);
			})
			.thenIdle(2)
			.thenExecute(() -> {
				h.assertValueEqual(spot(h, player[0]).mode(), RiderMode.WALKING, "stood up");
				h.assertTrue(player[0].isPassenger(), "still riding");
				player[0].setLastClientInput(Input.EMPTY);
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void gangwayKeepsTheSameAnchor(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 16, LCC, true);
		ServerPlayer[] player = new ServerPlayer[1];
		UUID[] anchor = new UUID[1];
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 3))
			.thenExecute(() -> {
				player[0] = player(h, line);
				car(line, 2).interact(player[0], InteractionHand.MAIN_HAND, Vec3.ZERO);
				anchor[0] = player[0].getVehicle().getUUID();
				player[0].setYRot(car(line, 2).getYRot());
				player[0].setLastClientInput(FORWARD);
			})
			.thenWaitUntil(() -> h.assertValueEqual(spot(h, player[0]).carIndex(), 1, "crossed the gangway"))
			.thenExecute(() -> {
				player[0].setLastClientInput(Input.EMPTY);
				h.assertValueEqual(player[0].getVehicle().getUUID(), anchor[0], "same anchor");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void rulerDrivesAndOthersRide(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 17, LC, true);
		Kingdom kingdom = new Kingdom(-17);
		kingdom.villageIds.add(line.train.villageId);
		ServerPlayer[] driver = new ServerPlayer[1];
		h.startSequence()
			.thenWaitUntil(() -> shown(h, line, 2))
			.thenExecute(() -> {
				driver[0] = player(h, line);
				ServerPlayer other = player(h, line);
				kingdom.rulers.add(new PlayerRef(driver[0].getUUID()));
				TrainLine.civ(h).state().kingdoms.add(kingdom);
				TestCleanup.onFinish(h, () -> TrainLine.civ(h).state().kingdoms.remove(kingdom));
				car(line, 0).interact(other, InteractionHand.MAIN_HAND, Vec3.ZERO);
				h.assertValueEqual(spot(h, other).mode(), RiderMode.WALKING, "non ruler walks in the cab");
				car(line, 0).interact(driver[0], InteractionHand.MAIN_HAND, Vec3.ZERO);
				h.assertValueEqual(spot(h, driver[0]).mode(), RiderMode.DRIVING, "ruler drives");
				h.assertValueEqual(line.train.driverNotch, 0, "notch 0");
				driver[0].setLastClientInput(FORWARD);
			})
			.thenIdle(10)
			.thenExecute(() -> {
				h.assertValueEqual(line.train.driverNotch, 1, "one press, one notch");
				driver[0].setLastClientInput(Input.EMPTY);
				riders(h).dismountOntoTrack(driver[0], TrainLine.civ(h));
				h.assertValueEqual(line.train.driverNotch, TrainState.NONE, "automatic again");
			})
			.thenSucceed();
	}
}
