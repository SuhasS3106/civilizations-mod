package io.github.suhass3106.civilizations.sim;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;

public final class JobAssigner {
	private static final List<Job> FILL_ORDER =
		List.of(Job.BUILDER, Job.FARMER, Job.GUARD, Job.STAFF, Job.GUNSMITH, Job.TRADER);

	private JobAssigner() {
	}

	public static void assign(Village village) {
		EnumMap<Job, Integer> filled = new EnumMap<>(Job.class);
		List<Citizen> free = village.citizens.stream()
			.sorted(Comparator.comparing((Citizen c) -> c.profession != null).thenComparingInt(c -> c.id))
			.toList();

		for (Citizen c : free) {
			if (!c.livingAdult()) {
				c.job = Job.IDLE;
			} else if (c.soldier()) {
				continue;
			} else if (c.jobOverride != null && allowed(c, c.jobOverride)) {
				c.job = c.jobOverride;
				filled.merge(c.job, 1, Integer::sum);
			} else {
				c.job = Job.IDLE;
			}
		}

		JobTargets.fit(village);
		for (Job job : FILL_ORDER) {
			int open = village.jobTargets.getOrDefault(job, 0) - filled.getOrDefault(job, 0);
			for (Citizen c : free) {
				if (open <= 0) {
					break;
				}
				if (c.livingAdult() && c.job == Job.IDLE && (c.jobOverride == null || !allowed(c, c.jobOverride)) && allowed(c, job)) {
					c.job = job;
					open--;
				}
			}
		}
		Staffing.assign(village);
	}

	public static boolean allowed(Citizen citizen, Job job) {
		if (!job.canBeChosen()) {
			return false;
		}
		if (job == Job.TRADER) {
			return citizen.profession != null;
		}
		return job != Job.GUARD || !citizen.nitwit;
	}
}
