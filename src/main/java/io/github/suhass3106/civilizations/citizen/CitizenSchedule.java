package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Job;

public final class CitizenSchedule {
	public enum Activity {
		SLEEP,
		WORK,
		IDLE
	}

	private static final long DAY = 24000;
	private static final long NIGHT_START = 12000;
	private static final long WORK_START = 2000;
	private static final long WORK_END = 9000;

	private CitizenSchedule() {
	}

	public static Activity activity(long dayTime, Job job, boolean child, boolean striking, boolean hasTask) {
		if (hasTask) {
			return Activity.WORK;
		}
		long t = Math.floorMod(dayTime, DAY);
		if (t >= NIGHT_START) {
			return Activity.SLEEP;
		}
		if (child || striking || job == Job.IDLE) {
			return Activity.IDLE;
		}
		long end = job == Job.STAFF ? NIGHT_START : WORK_END;
		return t >= WORK_START && t < end ? Activity.WORK : Activity.IDLE;
	}
}
