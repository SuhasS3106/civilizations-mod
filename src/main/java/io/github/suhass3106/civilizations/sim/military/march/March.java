package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public record March(Vec3d start, List<Leg> legs, double done) {
	public record Leg(Vec3d to, double speed) {
	}

	public March {
		legs = List.copyOf(legs);
	}

	public static March straight(Vec3d from, Vec3d to, double speed) {
		return new March(from, List.of(new Leg(to, speed)), 0);
	}

	public March at(double newDone) {
		return new March(start, legs, Math.clamp(newDone, 0, length()));
	}

	public double length() {
		double length = 0;
		Vec3d from = start;
		for (Leg leg : legs) {
			length += leg.to.subtract(from).horizontalLength();
			from = leg.to;
		}
		return length;
	}

	public boolean arrived() {
		return done >= length();
	}

	public Vec3d end() {
		return legs.isEmpty() ? start : legs.getLast().to;
	}

	public Vec3d place(double distance) {
		double left = Math.max(0, distance);
		Vec3d from = start;
		for (Leg leg : legs) {
			double length = leg.to.subtract(from).horizontalLength();
			if (left < length) {
				return from.lerp(leg.to, left / length);
			}
			left -= length;
			from = leg.to;
		}
		return from;
	}

	public March walk(double blocks) {
		double position = done;
		double strength = blocks;
		double legStart = 0;
		Vec3d from = start;
		for (Leg leg : legs) {
			double legEnd = legStart + leg.to.subtract(from).horizontalLength();
			if (position < legEnd && strength > 0) {
				double walked = Math.min(legEnd - position, strength * leg.speed);
				strength -= walked / leg.speed;
				position += walked;
			}
			legStart = legEnd;
			from = leg.to;
		}
		return new March(start, legs, strength > 0 ? length() : position);
	}
}
