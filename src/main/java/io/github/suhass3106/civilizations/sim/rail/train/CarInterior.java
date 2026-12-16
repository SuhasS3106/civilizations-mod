package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

public final class CarInterior {
	public static final double WALK_SPEED = 0.215;
	public static final double AISLE = 0.6 * CarKind.SCALE;
	public static final double END_GAP = 0.5 * CarKind.SCALE;
	public static final double CAB_FRONT = -0.8 * CarKind.SCALE;
	public static final double CAB_BACK = -1.9 * CarKind.SCALE;
	public static final double CAB_SIDE = 0.55 * CarKind.SCALE;
	public static final double SEAT_REACH = 1.5 * CarKind.SCALE;
	public static final double ROW_PITCH = 1.0 * CarKind.SCALE;
	public static final double FLOOR = 1.0 * CarKind.SCALE;
	public static final double SEAT_HEIGHT = 0.5 * CarKind.SCALE;
	public static final double SITTING_DEPTH = 1.0;

	private CarInterior() {
	}

	public static boolean walkable(CarKind kind) {
		return kind == CarKind.COACH || kind == CarKind.LOCOMOTIVE;
	}

	public static double cabCentre() {
		return (CAB_FRONT + CAB_BACK) / 2;
	}

	public static Vec3d world(CarPose car, RiderSpot spot) {
		double up = spot.mode() == RiderMode.SEATED ? FLOOR + SEAT_HEIGHT - SITTING_DEPTH : FLOOR;
		return car.toWorld(spot.localX(), up, spot.localZ());
	}

	public static double[] walkStep(float playerYaw, float carYaw, boolean forward, boolean backward, boolean left,
			boolean right) {
		double strafe = (left ? 1 : 0) - (right ? 1 : 0);
		double ahead = (forward ? 1 : 0) - (backward ? 1 : 0);
		double norm = Math.hypot(strafe, ahead);
		if (norm == 0) {
			return new double[] {0, 0};
		}
		double p = Math.toRadians(playerYaw);
		double c = Math.toRadians(carYaw);
		double worldX = (strafe * Math.cos(p) - ahead * Math.sin(p)) / norm * WALK_SPEED;
		double worldZ = (ahead * Math.cos(p) + strafe * Math.sin(p)) / norm * WALK_SPEED;
		return new double[] {
			-worldX * Math.sin(c) + worldZ * Math.cos(c),
			-worldX * Math.cos(c) - worldZ * Math.sin(c)
		};
	}

	public static RiderSpot move(List<CarKind> cars, RiderSpot spot, double dx, double dz) {
		if (spot.mode() != RiderMode.WALKING) {
			return spot;
		}
		CarKind kind = cars.get(spot.carIndex());
		double x = spot.localX() + dx;
		double z = spot.localZ() + dz;
		return switch (kind) {
			case LOCOMOTIVE -> spot.at(spot.carIndex(), clamp(x, CAB_BACK, CAB_FRONT), clamp(z, -CAB_SIDE, CAB_SIDE));
			case WAGON -> spot;
			case COACH -> coach(cars, spot, x, clamp(z, -AISLE, AISLE));
		};
	}

	private static RiderSpot coach(List<CarKind> cars, RiderSpot spot, double x, double z) {
		double half = halfWalk(CarKind.COACH);
		int car = spot.carIndex();
		if (x > half && car > 0 && cars.get(car - 1) == CarKind.COACH) {
			return spot.at(car - 1, -halfWalk(cars.get(car - 1)), z);
		}
		if (x < -half && car + 1 < cars.size() && cars.get(car + 1) == CarKind.COACH) {
			return spot.at(car + 1, halfWalk(cars.get(car + 1)), z);
		}
		return spot.at(car, clamp(x, -half, half), z);
	}

	private static double halfWalk(CarKind kind) {
		return kind.length() / 2 - END_GAP;
	}

	public static List<double[]> seats(CarKind kind, int coachSeats) {
		List<double[]> seats = new ArrayList<>();
		if (kind != CarKind.COACH) {
			return seats;
		}
		int perSide = (coachSeats + 1) / 2;
		for (int i = 0; i < coachSeats; i++) {
			int row = i % perSide;
			double side = i < perSide ? -AISLE : AISLE;
			seats.add(new double[] {(row - (perSide - 1) / 2.0) * ROW_PITCH, side});
		}
		return seats;
	}

	public static OptionalInt nearestFreeSeat(RiderSpot spot, CarKind kind, int coachSeats, Set<Integer> taken) {
		List<double[]> seats = seats(kind, coachSeats);
		int best = -1;
		double bestDistance = SEAT_REACH;
		for (int i = 0; i < seats.size(); i++) {
			double distance = Math.hypot(seats.get(i)[0] - spot.localX(), seats.get(i)[1] - spot.localZ());
			if (!taken.contains(i) && distance <= bestDistance) {
				best = i;
				bestDistance = distance;
			}
		}
		return best < 0 ? OptionalInt.empty() : OptionalInt.of(best);
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}
}
