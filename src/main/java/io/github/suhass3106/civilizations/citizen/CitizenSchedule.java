package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Time;

public final class CitizenSchedule {
	public enum Activity {
		SLEEP,
		WORK,
		IDLE
	}

	private static final long NIGHT_START = 12000;
	private static final long WORK_START = 2000;
	private static final long WORK_END = 9000;

	private CitizenSchedule() {
	}

	public static Activity activity(long dayTime, Job job, boolean child, boolean striking, boolean hasTask) {
		return activity(dayTime, job, child, striking, hasTask, 0);
	}

	public static Activity activity(long dayTime, Job job, boolean child, boolean striking, boolean hasTask,
			int citizenId) {
		return activity(dayTime, job, child, striking, hasTask, citizenId, false);
	}

	public static Activity activity(long dayTime, Job job, boolean child, boolean striking, boolean hasTask,
			int citizenId, boolean alarm) {
		if (hasTask || alarm && job == Job.GUARD && !striking) {
			return Activity.WORK;
		}
		long t = Math.floorMod(dayTime, Time.DAY);
		if (job == Job.GUARD) {
			if (striking) {
				return Activity.IDLE;
			}
			boolean nightShift = Math.floorMod(citizenId, 2) != 0;
			boolean isNight = t >= NIGHT_START;
			return nightShift == isNight ? Activity.WORK : Activity.SLEEP;
		}
		if (t >= NIGHT_START) {
			return Activity.SLEEP;
		}
		if (child || striking || job == Job.IDLE) {
			return Activity.IDLE;
		}
		long end = job == Job.STAFF || job == Job.GUNSMITH ? NIGHT_START : WORK_END;
		return t >= WORK_START && t < end ? Activity.WORK : Activity.IDLE;
	}
}
