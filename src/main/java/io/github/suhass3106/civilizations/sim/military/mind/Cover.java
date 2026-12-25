package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Cover {
	public static final int RADIUS = 7;
	public static final int WAIT_TICKS = 20;
	static final double LEGS = 0.6;
	static final double EYES = 1.6;
	private static final int MOST_PLACES = 12;

	private Cover() {
	}

	public static List<Vec3d> search(SquadGround ground, Vec3d middle, Vec3d danger, int radius) {
		List<Vec3d> around = new ArrayList<>();
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				around.add(new Vec3d(Math.floor(middle.x()) + x + 0.5, middle.y(), Math.floor(middle.z()) + z + 0.5));
			}
		}
		around.sort(Comparator.comparingDouble(place -> place.subtract(middle).length()));
		List<Vec3d> low = new ArrayList<>();
		List<Vec3d> full = new ArrayList<>();
		for (Vec3d flat : around) {
			Vec3d place = new Vec3d(flat.x(), ground.height(flat), flat.z());
			if (!ground.canStand(place) || !ground.hides(place, danger, LEGS)) {
				continue;
			}
			(ground.hides(place, danger, EYES) ? full : low).add(place);
			if (low.size() == MOST_PLACES) {
				break;
			}
		}
		low.addAll(full.subList(0, Math.min(full.size(), MOST_PLACES - low.size())));
		return low;
	}
}
