package io.github.suhass3106.civilizations.military.battle;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

public final class BodyPlaces {
	static final double SPACE = 1.5;
	static final int ROW = 20;
	private static final double STEP = 4;
	private static final int STEPS = 40;

	private BodyPlaces() {
	}

	public static List<Vec3d> rows(Vec3d centre, Vec3d outwards, double distance, int count) {
		Vec3d along = new Vec3d(-outwards.z(), 0, outwards.x());
		List<Vec3d> places = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			int row = i / ROW;
			int inThisRow = Math.min(ROW, count - row * ROW);
			double side = (i % ROW - (inThisRow - 1) / 2.0) * SPACE;
			places.add(centre.add(outwards.scale(distance + row * SPACE)).add(along.scale(side)));
		}
		return List.copyOf(places);
	}

	public static Vec3d entrance(Vec3d behind, Vec3d outwards, Predicate<Vec3d> hidden, Predicate<Vec3d> active) {
		Vec3d last = behind;
		for (int i = 0; i <= STEPS; i++) {
			Vec3d place = behind.add(outwards.scale(i * STEP));
			if (!active.test(place)) {
				return last;
			}
			if (hidden.test(place)) {
				return place;
			}
			last = place;
		}
		return last;
	}

	public static Vec3d awayFrom(Vec3d place, Vec3d outwards, Collection<Vec3d> players, double distance,
			Predicate<Vec3d> active) {
		return entrance(place, outwards, candidate -> players.stream()
			.allMatch(player -> player.subtract(candidate).horizontalLength() >= distance), active);
	}
}
