package io.github.suhass3106.civilizations.sim.show;

import java.util.Optional;

public final class PartClock {
	private static final double START_STEP = 1.0 / 50;
	private static final double BEARING_STEP = 0.1;
	private static final double HALF_TURN = 180;
	private static final double FULL_TURN = 360;
	private static final int PAUSE_TICKS = 600;
	private static final double LONG_AGO = 1_000_000;

	private Optional<BuildingShow> shown = Optional.empty();
	private double worldTicks;
	private double lastWorldTicks;
	private double workTicks;
	private double lastWorkTicks;
	private double speed;
	private double raised;
	private double lastRaised;
	private double bearing;
	private double lastBearing;
	private double tripTicks = LONG_AGO;
	private boolean tripUp;
	private int eventPose;

	public void tick(PartMove move, BuildingShow show, long gameTime) {
		if (shown.isEmpty()) {
			start(move, show, gameTime);
		}
		lastWorldTicks = worldTicks;
		lastWorkTicks = workTicks;
		lastRaised = raised;
		lastBearing = bearing;
		tripTicks++;
		if (!show.isStopped()) {
			worldTicks = gameTime;
			lastWorldTicks = shown.filter(BuildingShow::isStopped).isPresent() ? gameTime : gameTime - 1;
		}
		speed = near(speed, (double) show.pace() / BuildingShow.FULL_PACE, START_STEP);
		workTicks += speed;
		raised = near(raised, !show.isStopped() && move.raises().test(show) ? 1 : 0, 1.0 / move.raiseTicks());
		if (show.works()) {
			bearing += shortestWay(bearing, Bearing.degrees(show.pose())) * BEARING_STEP;
		}
		if (!show.isStopped()) {
			follow(show.pose());
		}
		shown = Optional.of(show);
	}

	private void start(PartMove move, BuildingShow show, long gameTime) {
		worldTicks = show.isStopped() ? 0 : gameTime;
		speed = (double) show.pace() / BuildingShow.FULL_PACE;
		raised = !show.isStopped() && move.raises().test(show) ? 1 : 0;
		bearing = Bearing.degrees(show.pose());
		eventPose = show.pose();
		workTicks = gameTime;
	}

	private void follow(int pose) {
		if (pose != eventPose && tripTicks >= PAUSE_TICKS) {
			tripUp = pose > eventPose;
			eventPose = pose;
			tripTicks = 0;
		}
	}

	public boolean rises() {
		return raised != lastRaised;
	}

	public boolean startsATrip() {
		return tripTicks == 0;
	}

	public boolean isOnATrip() {
		return tripTicks < PartMove.TRIP_TICKS;
	}

	public boolean cameDownInTheLast(int ticks) {
		return !tripUp && tripTicks < ticks;
	}

	public PartMoment at(double partial, long dayTime, double rain, double facing) {
		return new PartMoment(between(lastWorldTicks, worldTicks, partial), between(lastWorkTicks, workTicks, partial),
			between(lastRaised, raised, partial), between(lastBearing, bearing, partial), tripTicks + partial, tripUp,
			shown.map(BuildingShow::pose).orElse(0), dayTime + partial, rain, facing);
	}

	private static double between(double from, double to, double part) {
		return from + (to - from) * part;
	}

	private static double near(double value, double wanted, double step) {
		return value < wanted ? Math.min(wanted, value + step) : Math.max(wanted, value - step);
	}

	static double shortestWay(double from, double to) {
		double way = (to - from) % FULL_TURN;
		if (way > HALF_TURN) {
			return way - FULL_TURN;
		}
		return way < -HALF_TURN ? way + FULL_TURN : way;
	}
}
