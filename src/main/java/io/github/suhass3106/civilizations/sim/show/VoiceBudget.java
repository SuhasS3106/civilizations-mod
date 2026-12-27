package io.github.suhass3106.civilizations.sim.show;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class VoiceBudget {
	public static final int MAX_VOICES = 6;
	public static final int MAX_CRAFT_VOICES = 12;
	public static final double SAME_PLACE = 12;

	public record Speaker<T>(T part, String sound, double x, double y, double z, double distance, double reach) {
		private boolean isNear(Speaker<T> other) {
			double dx = x - other.x;
			double dy = y - other.y;
			double dz = z - other.z;
			return Math.sqrt(dx * dx + dy * dy + dz * dz) <= SAME_PLACE;
		}
	}

	private VoiceBudget() {
	}

	public static <T> List<T> nearest(List<Speaker<T>> speakers) {
		return nearest(speakers, MAX_VOICES);
	}

	public static <T> List<T> nearest(List<Speaker<T>> speakers, int most) {
		List<Speaker<T>> heard = new ArrayList<>();
		for (Speaker<T> speaker : speakers.stream().filter(one -> one.distance() <= one.reach())
				.sorted(Comparator.comparingDouble(Speaker::distance)).toList()) {
			boolean isDouble = heard.stream().anyMatch(one -> one.sound().equals(speaker.sound()) && one.isNear(speaker));
			if (!isDouble && heard.size() < most) {
				heard.add(speaker);
			}
		}
		return heard.stream().map(Speaker::part).toList();
	}
}
