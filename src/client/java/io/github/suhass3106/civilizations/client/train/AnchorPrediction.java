package io.github.suhass3106.civilizations.client.train;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarInterior;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.CarPose;
import io.github.suhass3106.civilizations.sim.rail.train.RiderMode;
import io.github.suhass3106.civilizations.sim.rail.train.RiderSpot;
import io.github.suhass3106.civilizations.train.TrainAnchor;
import io.github.suhass3106.civilizations.train.TrainEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

public final class AnchorPrediction {
	private static final double RESET_DISTANCE = 0.5;
	private static final double SEARCH = 48;

	private static RiderSpot predicted;

	private AnchorPrediction() {
	}

	public static void register() {
		TrainAnchor.clientTick = AnchorPrediction::tick;
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> predicted = null);
	}

	private static void tick(TrainAnchor anchor) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || anchor.getFirstPassenger() != player) {
			return;
		}
		RiderSpot synced = anchor.spot();
		List<TrainEntity> cars = anchor.level().getEntitiesOfClass(TrainEntity.class,
			anchor.getBoundingBox().inflate(SEARCH), e -> e.trainId() == synced.trainId());
		if (predicted == null || predicted.trainId() != synced.trainId() || predicted.mode() != synced.mode()
				|| predicted.carIndex() != synced.carIndex() && synced.mode() != RiderMode.WALKING
				|| distance(predicted, synced, cars) > RESET_DISTANCE) {
			predicted = synced;
		}
		if (predicted.mode() == RiderMode.WALKING) {
			Optional<TrainEntity> car = car(cars, predicted.carIndex());
			if (car.isPresent()) {
				Input keys = player.input.keyPresses;
				double[] step = CarInterior.walkStep(player.getYRot(), car.get().getYRot(), keys.forward(),
					keys.backward(), keys.left(), keys.right());
				predicted = CarInterior.move(kinds(cars), predicted, step[0], step[1]);
			}
		}
		car(cars, predicted.carIndex()).ifPresent(car -> {
			Vec3d at = CarInterior.world(pose(car), predicted);
			anchor.setPos(at.x(), at.y(), at.z());
		});
	}

	private static double distance(RiderSpot a, RiderSpot b, List<TrainEntity> cars) {
		Optional<TrainEntity> carA = car(cars, a.carIndex());
		Optional<TrainEntity> carB = car(cars, b.carIndex());
		if (carA.isEmpty() || carB.isEmpty()) {
			return Double.POSITIVE_INFINITY;
		}
		Vec3d pa = CarInterior.world(pose(carA.get()), a);
		Vec3d pb = CarInterior.world(pose(carB.get()), b);
		return pa.subtract(pb).length();
	}

	private static CarPose pose(TrainEntity car) {
		return new CarPose(new Vec3d(car.getX(), car.getY(), car.getZ()), car.getYRot(), car.getXRot());
	}

	private static Optional<TrainEntity> car(List<TrainEntity> cars, int index) {
		return cars.stream().filter(c -> c.carIndex() == index).findFirst();
	}

	private static List<CarKind> kinds(List<TrainEntity> cars) {
		List<CarKind> kinds = new ArrayList<>();
		cars.stream().sorted(Comparator.comparingInt(TrainEntity::carIndex)).forEach(c -> {
			while (kinds.size() < c.carIndex()) {
				kinds.add(CarKind.WAGON);
			}
			kinds.add(c.kind());
		});
		return kinds;
	}
}
