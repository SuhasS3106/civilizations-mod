package io.github.suhass3106.civilizations.sim.show;

import io.github.suhass3106.civilizations.sim.military.siege.Stage;

public record BuildingShow(Activity activity, int pace, int pose) {
	public static final int FULL_PACE = 4;
	private static final int BROKEN_POSE = -1;

	public static final BuildingShow IDLE = new BuildingShow(Activity.IDLE, 0, 0);
	public static final BuildingShow DAMAGED = new BuildingShow(Activity.STOPPED, 0, 0);
	public static final BuildingShow BROKEN = new BuildingShow(Activity.STOPPED, 0, BROKEN_POSE);

	public BuildingShow {
		pace = Math.clamp(pace, 0, FULL_PACE);
	}

	public static BuildingShow damaged(Stage stage) {
		return stage == Stage.DAMAGED ? DAMAGED : BROKEN;
	}

	public static BuildingShow of(boolean alarm, int pace, int pose) {
		if (alarm) {
			return new BuildingShow(Activity.ALARM, 0, pose);
		}
		return new BuildingShow(pace > 0 ? Activity.WORKING : Activity.IDLE, pace, pose);
	}

	public static int pace(double ratio) {
		return ratio <= 0 ? 0 : Math.max(1, (int) Math.round(Math.min(1, ratio) * FULL_PACE));
	}

	public boolean works() {
		return activity == Activity.WORKING;
	}

	public boolean isStopped() {
		return activity == Activity.STOPPED;
	}

	public boolean isGone() {
		return isStopped() && pose == BROKEN_POSE;
	}
}
