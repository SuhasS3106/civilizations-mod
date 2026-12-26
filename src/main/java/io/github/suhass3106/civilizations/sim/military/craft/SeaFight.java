package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.stream.DoubleStream;

public final class SeaFight {
	private static final double ACROSS = 90;
	private static final double SAFE = 1.15;
	private static final double FAR = 1.4;
	private static final double MOST_CORRECTION = 40;
	private static final double FULL_RUDDER = 15;
	private static final double POWER_IN_A_FIGHT = 0.6;

	public record Course(double yaw, double power) {
	}

	private SeaFight() {
	}

	public static Course course(CraftView own, CraftView enemy, double bestRange) {
		Vec3d way = enemy.position().subtract(own.position());
		double toTheEnemy = Formations.yaw(own.position(), enemy.position());
		double distance = way.horizontalLength();
		if (!own.isLoaded() && distance < bestRange * SAFE) {
			return new Course(Heading.wrap(toTheEnemy + 180), 1);
		}
		if (distance > bestRange * FAR) {
			return new Course(toTheEnemy, 1);
		}
		double away = Math.clamp((bestRange - distance) / bestRange * ACROSS, -MOST_CORRECTION, MOST_CORRECTION);
		DoubleStream.Builder courses = DoubleStream.builder();
		if (own.leftLoaded() || !own.isLoaded()) {
			courses.add(Heading.wrap(toTheEnemy + ACROSS + away));
		}
		if (own.rightLoaded() || !own.isLoaded()) {
			courses.add(Heading.wrap(toTheEnemy - ACROSS - away));
		}
		double yaw = courses.build().boxed()
			.min((a, b) -> Double.compare(turn(own.yaw(), a), turn(own.yaw(), b))).orElseThrow();
		return new Course(yaw, POWER_IN_A_FIGHT);
	}

	public static CraftControl steer(CraftMotion now, Course course) {
		double turn = Heading.wrap(course.yaw() - now.yaw()) / FULL_RUDDER;
		return new CraftControl(course.power(), turn, course.yaw(), 0, false);
	}

	private static double turn(double from, double to) {
		return Math.abs(Heading.wrap(to - from));
	}
}
