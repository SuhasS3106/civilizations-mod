package io.github.suhass3106.civilizations.sim;

import java.util.List;

public final class JobTargets {
	private static final List<Job> CHOSEN = List.of(Job.BUILDER, Job.FARMER, Job.GUARD, Job.STAFF, Job.GUNSMITH);

	private JobTargets() {
	}

	public static int clamp(Village village, Job job, int requested) {
		int others = CHOSEN.stream()
			.filter(other -> other != job)
			.mapToInt(other -> village.jobTargets.getOrDefault(other, 0))
			.sum();
		return Math.clamp(requested, 0, Math.max(0, free(village) - others));
	}

	public static void fit(Village village) {
		int left = free(village);
		for (Job job : CHOSEN) {
			Integer target = village.jobTargets.get(job);
			if (target != null) {
				int fitted = Math.clamp(target, 0, left);
				village.jobTargets.put(job, fitted);
				left -= fitted;
			}
		}
	}

	public static int free(Village village) {
		long adults = village.citizens.stream().filter(Citizen::civilianAdult).count();
		long canTrade = village.citizens.stream()
			.filter(c -> c.civilianAdult() && JobAssigner.allowed(c, Job.TRADER))
			.count();
		long traders = Math.min(canTrade, village.jobTargets.getOrDefault(Job.TRADER, 0));
		return (int) (adults - traders);
	}
}
