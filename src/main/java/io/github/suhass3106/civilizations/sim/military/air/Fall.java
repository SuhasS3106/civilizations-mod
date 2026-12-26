package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public record Fall(List<Vec3d> places, Vec3d meeting, long sinceTick, boolean landed) {
	public static final double SPEED = 0.25;
	public static final double HEIGHT = Flight.CRUISE_HEIGHT;
	private static final long NOT_YET = -1;

	public Fall {
		places = List.copyOf(places);
	}

	static Fall begin(List<Vec3d> places, Vec3d meeting) {
		return new Fall(places, meeting, NOT_YET, false);
	}

	Fall from(long tick) {
		return sinceTick == NOT_YET ? new Fall(places, meeting, tick, landed) : this;
	}

	double heightAt(long tick) {
		return sinceTick == NOT_YET ? HEIGHT : Math.max(0, HEIGHT - (tick - sinceTick) * SPEED);
	}

	Vec3d placeAt(int soldier, long tick) {
		Vec3d place = places.isEmpty() ? meeting : places.get(soldier % places.size());
		return place.add(new Vec3d(0, heightAt(tick), 0));
	}

	Fall down() {
		return new Fall(places, meeting, sinceTick, true);
	}
}
