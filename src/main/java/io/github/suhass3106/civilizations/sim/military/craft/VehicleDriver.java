package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

public final class VehicleDriver {
	public static final double ARRIVED = 3;
	private static final double NEW_GOAL = 4;
	private static final double AT_POINT = 1.5;
	private static final double WIDEST_TURN_WITH_POWER = 50;
	private static final double AHEAD = 60;
	private static final double ROOM_BETWEEN = 6;
	private static final double SAME_WAY = 90;
	private static final double SLOW_DOWN = 6;
	private static final double LEAST_POWER = 0.2;
	private static final double STILL = 0.01;
	private static final int TICKS_BETWEEN_SEARCHES = 20;
	private static final int STUCK_TICKS = 50;
	private static final int BACK_TICKS = 30;
	private static final int GIVE_WAY_TICKS = 80;

	public record Other(int id, Vec3d place, double yaw, double length) {
	}

	private final int id;
	private final double length;
	private final VehiclePath.Profile size;
	private final Deque<Vec3d> route = new ArrayDeque<>();
	private Vec3d goal;
	private boolean complete;
	private int sinceSearch = TICKS_BETWEEN_SEARCHES;
	private int stillTicks;
	private int backTicks;

	public VehicleDriver(int id, double width, double length, MovementProfile profile) {
		this.id = id;
		this.length = length;
		this.size = new VehiclePath.Profile(width, Math.max(1, profile.maxSlope()), profile.waterDepth());
	}

	public CraftControl steer(CraftMotion now, Vec3d wanted, Optional<Vec3d> danger, List<Other> others,
			MovementProfile profile, MotionGround ground) {
		sinceSearch++;
		if (distance(now, wanted) <= ARRIVED) {
			route.clear();
			goal = null;
			stillTicks = 0;
			backTicks = 0;
			return danger.map(place -> turnTo(now, place, profile)).orElseGet(() -> CraftControl.idle(now));
		}
		Optional<Other> inTheWay = others.stream().filter(other -> isAhead(now, other, profile)).findFirst();
		boolean isNewGoal = goal == null || goal.subtract(wanted).horizontalLength() > NEW_GOAL;
		if ((isNewGoal || inTheWay.isPresent() || route.isEmpty()) && sinceSearch >= TICKS_BETWEEN_SEARCHES) {
			search(now, wanted, inTheWay.map(Other::place).stream().toList(), ground);
		}
		if (backTicks > 0) {
			backTicks--;
			return new CraftControl(-1, 0, now.yaw(), 0, false);
		}
		if (inTheWay.isPresent() && !complete) {
			return giveWay(now, inTheWay.get());
		}
		while (!route.isEmpty() && distance(now, route.peekFirst()) < AT_POINT) {
			route.removeFirst();
		}
		if (route.isEmpty()) {
			return CraftControl.idle(now);
		}
		watchForAStop(now);
		return drive(now, profile);
	}

	private void search(CraftMotion now, Vec3d wanted, List<Vec3d> taken, MotionGround ground) {
		VehiclePath.Route found = VehiclePath.find(ground, now.position(), wanted, size, taken);
		goal = wanted;
		complete = found.complete();
		route.clear();
		route.addAll(found.points());
		sinceSearch = 0;
	}

	private CraftControl giveWay(CraftMotion now, Other other) {
		boolean goesTheSameWay = Math.abs(Heading.wrap(other.yaw() - now.yaw())) < SAME_WAY;
		if (id < other.id() || goesTheSameWay) {
			return new CraftControl(0, 0, now.yaw(), 0, true);
		}
		backTicks = GIVE_WAY_TICKS;
		return new CraftControl(-1, 0, now.yaw(), 0, false);
	}

	private void watchForAStop(CraftMotion now) {
		boolean turns = Math.abs(angle(now, route.peekFirst())) > WIDEST_TURN_WITH_POWER;
		stillTicks = !turns && Math.abs(now.speed()) < STILL ? stillTicks + 1 : 0;
		if (stillTicks >= STUCK_TICKS) {
			stillTicks = 0;
			backTicks = BACK_TICKS;
			route.clear();
		}
	}

	private CraftControl drive(CraftMotion now, MovementProfile profile) {
		if (route.isEmpty()) {
			return new CraftControl(-1, 0, now.yaw(), 0, false);
		}
		double angle = angle(now, route.peekFirst());
		double power = Math.abs(angle) > WIDEST_TURN_WITH_POWER ? 0
			: Math.clamp(distance(now, route.peekLast()) / SLOW_DOWN, LEAST_POWER, 1.0);
		boolean mustBrake = power == 0 || distance(now, route.peekLast()) <= profile.wayToStop(now.speed());
		return new CraftControl(power, angle / profile.turnDegrees(), now.yaw(), 0, mustBrake);
	}

	private static CraftControl turnTo(CraftMotion now, Vec3d place, MovementProfile profile) {
		return new CraftControl(0, angle(now, place) / profile.turnDegrees(), now.yaw(), 0, true);
	}

	private boolean isAhead(CraftMotion now, Other other, MovementProfile profile) {
		return distance(now, other.place()) < (length + other.length()) / 2 + ROOM_BETWEEN + profile.wayToStop(now.speed())
			&& Math.abs(angle(now, other.place())) < AHEAD;
	}

	private static double angle(CraftMotion now, Vec3d place) {
		return Heading.wrap(Formations.yaw(now.position(), place) - now.yaw());
	}

	private static double distance(CraftMotion now, Vec3d place) {
		return place.subtract(now.position()).horizontalLength();
	}
}
