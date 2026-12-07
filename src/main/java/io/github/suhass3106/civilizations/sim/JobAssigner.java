package io.github.suhass3106.civilizations.sim;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;

public final class JobAssigner {
	private static final List<Job> FILL_ORDER = List.of(Job.BUILDER, Job.FARMER, Job.TRADER);

	private JobAssigner() {
	}

	public static void assign(Village village) {
		EnumMap<Job, Integer> filled = new EnumMap<>(Job.class);
		List<Citizen> free = village.citizens.stream()
			.sorted(Comparator.comparingInt(c -> c.id))
			.toList();

		for (Citizen c : free) {
			if (!c.livingAdult()) {
				c.job = Job.IDLE;
			} else if (c.jobOverride != null) {
				c.job = c.jobOverride;
				filled.merge(c.job, 1, Integer::sum);
			} else {
				c.job = Job.IDLE;
			}
		}

		for (Job job : FILL_ORDER) {
			int open = village.jobTargets.getOrDefault(job, 0) - filled.getOrDefault(job, 0);
			for (Citizen c : free) {
				if (open <= 0) {
					break;
				}
				if (c.livingAdult() && c.jobOverride == null && c.job == Job.IDLE && canTake(c, job)) {
					c.job = job;
					open--;
				}
			}
		}
	}

	private static boolean canTake(Citizen citizen, Job job) {
		return !(job == Job.TRADER && citizen.nitwit);
	}
}
