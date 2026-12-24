package io.github.suhass3106.civilizations.military.bench;

import java.util.ArrayList;
import java.util.List;

public record BenchPlace(double x, double z, int target, boolean archer, boolean armoured, boolean shield) {
	private static final double CLOSE_COMBAT_SHARE = 140.0 / 240.0;
	private static final double FRIEND_DISTANCE = 0.6;
	private static final double ENEMY_DISTANCE = 1.0;
	private static final double ARCHER_LINE = 12.0;
	private static final double ARCHER_DISTANCE = 0.85;

	public static List<BenchPlace> battle(int size) {
		int pairs = size / 2;
		int closePairs = (int) Math.round(pairs * CLOSE_COMBAT_SHARE);
		List<BenchPlace> places = new ArrayList<>();
		for (int pair = 0; pair < pairs; pair++) {
			boolean archer = pair >= closePairs;
			double x = archer ? ARCHER_LINE : ENEMY_DISTANCE / 2;
			double z = archer
				? inLine(pair - closePairs, pairs - closePairs, ARCHER_DISTANCE)
				: inLine(pair, closePairs, FRIEND_DISTANCE);
			boolean armoured = pair % 2 == 0;
			boolean shield = pair % 4 == 0;
			places.add(new BenchPlace(-x, z, 2 * pair + 1, archer, armoured, shield));
			places.add(new BenchPlace(x, z, 2 * pair, archer, armoured, shield));
		}
		return places;
	}

	private static double inLine(int index, int count, double distance) {
		return (index - (count - 1) / 2.0) * distance;
	}
}
