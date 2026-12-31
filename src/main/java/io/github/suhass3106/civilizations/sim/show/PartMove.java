package io.github.suhass3106.civilizations.sim.show;

import io.github.suhass3106.civilizations.sim.Time;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

public record PartMove(Cause cause, Predicate<BuildingShow> raises, int raiseTicks,
		Function<PartMoment, PartPlace> place) {
	public static final int TRIP_TICKS = 120;
	private static final int RAISE_TICKS = 40;
	private static final double DUSK = 12500;
	private static final double KNOCKS_IN_A_TRIP = 9;
	private static final double FULL_TURN = 360;
	private static final double SECOND = 20;
	private static final double HALF_DAY = 12000;
	private static final double SIX_HOURS = 6000;
	private static final double HOUR = 1000;
	private static final double RAIN_SWAY = 2.2;
	private static final double WIND_TURN_SECONDS = 97;
	private static final double WIND_GUST_SECONDS = 31;
	private static final double WIND_ARC = 50;
	private static final double CALM_DROOP = 55;
	private static final double RADAR_SWING = 25;

	public enum Cause {
		CONSTANT,
		WORLD,
		WORK
	}

	public enum Axis {
		X,
		Y,
		Z
	}

	public PartMove(Cause cause, Predicate<BuildingShow> raises, Function<PartMoment, PartPlace> place) {
		this(cause, raises, RAISE_TICKS, place);
	}

	public PartMove in(int ticks) {
		return new PartMove(cause, raises, ticks, place);
	}

	public PartMove shownInPose(IntPredicate poses) {
		return new PartMove(cause, raises, raiseTicks,
			now -> poses.test(now.pose()) ? place.apply(now) : PartPlace.HIDDEN);
	}

	private static PartMove of(Cause cause, Function<PartMoment, PartPlace> place) {
		return new PartMove(cause, show -> false, place);
	}

	private static PartPlace turned(Axis axis, double degrees) {
		return switch (axis) {
			case X -> PartPlace.turnedX(degrees);
			case Y -> PartPlace.turnedY(degrees);
			case Z -> PartPlace.turnedZ(degrees);
		};
	}

	public static PartMove still() {
		return of(Cause.WORLD, now -> PartPlace.REST);
	}

	public static PartMove turns(Axis axis, double secondsForOneTurn) {
		return of(Cause.CONSTANT, now -> turned(axis, turn(now.worldTicks(), secondsForOneTurn)));
	}

	public static PartMove turnsAtWork(Axis axis, double secondsForOneTurn) {
		return of(Cause.WORK, now -> turned(axis, turn(now.workTicks(), secondsForOneTurn)));
	}

	public static PartMove rocks(Axis axis, double degrees, double secondsForOneStroke) {
		return of(Cause.CONSTANT, now -> turned(axis, degrees * wave(now.worldTicks(), secondsForOneStroke)));
	}

	public static PartMove swingsAtWork(Axis axis, double degrees, double secondsForOneSwing) {
		return of(Cause.WORK, now -> turned(axis, degrees * wave(now.workTicks(), secondsForOneSwing)));
	}

	public static PartMove hourHand(Axis axis) {
		return of(Cause.WORLD, now -> turned(axis, FULL_TURN * ((now.dayTime() + SIX_HOURS) / HALF_DAY % 1)));
	}

	public static PartMove minuteHand(Axis axis) {
		return of(Cause.WORLD, now -> turned(axis, FULL_TURN * (now.dayTime() / HOUR % 1)));
	}

	public static PartMove flag(Axis axis, double degrees) {
		return of(Cause.WORLD, now -> turned(axis, degrees * (1 + now.rain() * RAIN_SWAY) * wave(now.worldTicks(), 4)));
	}

	public static PartMove windsock() {
		return of(Cause.WORLD, now -> {
			double strength = Math.clamp(0.5 + 0.5 * wave(now.worldTicks(), WIND_GUST_SECONDS) + now.rain(), 0, 1);
			double heading = WIND_ARC * wave(now.worldTicks(), WIND_TURN_SECONDS);
			return new PartPlace(0, heading, -CALM_DROOP * (1 - strength), 0, 0, 0, true);
		});
	}

	public static PartMove liftsAtWork(double height, double secondsForOneTrip) {
		return of(Cause.WORK, now -> PartPlace.moved(0, height * thereAndBack(now.workTicks(), secondsForOneTrip, 0), 0));
	}

	public static PartMove slidesAtWork(double x, double z, double secondsForOneTrip, double firstPart) {
		return of(Cause.WORK, now -> {
			double part = thereAndBack(now.workTicks(), secondsForOneTrip, firstPart)
				- thereAndBack(0, secondsForOneTrip, firstPart);
			return PartPlace.moved(x * part, 0, z * part);
		});
	}

	public static PartMove hoist(double height) {
		return of(Cause.WORK, now -> {
			if (now.tripTicks() >= TRIP_TICKS) {
				return PartPlace.REST;
			}
			double part = smooth(now.tripTicks() / TRIP_TICKS);
			return PartPlace.moved(0, -height * (now.tripUp() ? 1 - part : Math.sin(part * Math.PI)), 0);
		});
	}

	public static PartMove raised(Axis axis, double restDegrees, double raisedDegrees, Predicate<BuildingShow> raises) {
		return new PartMove(Cause.WORK, raises,
			now -> turned(axis, restDegrees + (raisedDegrees - restDegrees) * smooth(now.raised())));
	}

	public static PartMove slides(double x, double y, double z, Predicate<BuildingShow> raises) {
		return new PartMove(Cause.WORK, raises,
			now -> PartPlace.moved(x * smooth(now.raised()), y * smooth(now.raised()), z * smooth(now.raised())));
	}

	public static PartMove shownWhen(Predicate<BuildingShow> raises) {
		return new PartMove(Cause.WORK, raises, now -> now.raised() > 0 ? PartPlace.REST : PartPlace.HIDDEN);
	}

	public static PartMove points(double frontYaw) {
		return new PartMove(Cause.WORK, BuildingShow::works,
			now -> PartPlace.turnedY(-(now.bearing() - now.facing() - frontYaw) * smooth(now.raised())));
	}

	public static PartMove pointsAndShines(double frontYaw) {
		return new PartMove(Cause.WORK, BuildingShow::works, now -> now.raised() > 0
			? points(frontYaw).place().apply(now) : PartPlace.HIDDEN);
	}

	public static PartMove shakes(Axis axis, double degrees, double secondsForOneShake, Predicate<BuildingShow> raises) {
		return new PartMove(Cause.WORK, raises,
			now -> turned(axis, degrees * now.raised() * wave(now.worldTicks(), secondsForOneShake)));
	}

	public static PartMove flashes(double secondsForOneFlash, Predicate<BuildingShow> raises) {
		return new PartMove(Cause.WORK, raises, now -> now.raised() > 0 && wave(now.worldTicks(), secondsForOneFlash) > 0
			? PartPlace.REST : PartPlace.HIDDEN);
	}

	public static PartMove flashesAtNight(double secondsForOneFlash) {
		return of(Cause.CONSTANT, now -> isNight(now.dayTime()) && wave(now.worldTicks(), secondsForOneFlash) > 0
			? PartPlace.REST : PartPlace.HIDDEN);
	}

	private static boolean isNight(double dayTime) {
		return dayTime % Time.DAY > DUSK;
	}

	public static PartMove bobs(double height, double secondsForOneStroke) {
		return of(Cause.CONSTANT, now -> PartPlace.moved(0, height * wave(now.worldTicks(), secondsForOneStroke), 0));
	}

	public static PartMove connectingRod(double rise, double radius, double length, double secondsForOneStroke) {
		return of(Cause.CONSTANT, now -> {
			double angle = turn(now.worldTicks(), secondsForOneStroke);
			double lean = Math.toDegrees(Math.asin(radius * Math.cos(Math.toRadians(angle)) / length));
			return new PartPlace(-lean, 0, 0, 0, -rise * Math.sin(Math.toRadians(angle)), 0, true);
		});
	}

	public static PartMove opensAfterAnEvent(double x) {
		return of(Cause.WORK, now -> now.tripUp()
			? PartPlace.moved(x * smooth(2 * Math.sin(trip(now) * Math.PI)), 0, 0) : PartPlace.REST);
	}

	public static PartMove knocksAfterAnEvent(Axis axis, double degrees) {
		return of(Cause.WORK, now -> turned(axis, degrees * Math.abs(Math.sin(trip(now) * KNOCKS_IN_A_TRIP * Math.PI))));
	}

	private static double trip(PartMoment now) {
		return Math.clamp(now.tripTicks() / TRIP_TICKS, 0, 1);
	}

	public static PartMove radar(double secondsForOneTurn, double frontYaw) {
		return new PartMove(Cause.CONSTANT, BuildingShow::works, now -> {
			double free = -turn(now.worldTicks(), secondsForOneTurn);
			double swing = -(now.bearing() - now.facing() - frontYaw) + RADAR_SWING * wave(now.worldTicks(), secondsForOneTurn / 2);
			return PartPlace.turnedY(free + PartClock.shortestWay(free, swing) * smooth(now.raised()));
		});
	}

	public static PartMove quickAfterAnEvent(Axis axis, double secondsForOneTurn, double extraTurns) {
		return of(Cause.CONSTANT, now -> {
			return turned(axis, turn(now.worldTicks(), secondsForOneTurn) + FULL_TURN * extraTurns * smooth(trip(now)));
		});
	}

	private static double turn(double ticks, double secondsForOneTurn) {
		return ticks / (secondsForOneTurn * SECOND) % 1 * FULL_TURN;
	}

	private static double wave(double ticks, double seconds) {
		return Math.sin(ticks / (seconds * SECOND) % 1 * 2 * Math.PI);
	}

	private static double thereAndBack(double ticks, double seconds, double firstPart) {
		return (1 - Math.cos((ticks / (seconds * SECOND) + firstPart) % 1 * 2 * Math.PI)) / 2;
	}

	static double smooth(double part) {
		double inside = Math.clamp(part, 0, 1);
		return inside * inside * (3 - 2 * inside);
	}
}
