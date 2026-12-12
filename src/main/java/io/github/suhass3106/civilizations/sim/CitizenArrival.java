package io.github.suhass3106.civilizations.sim;

public final class CitizenArrival {
	private CitizenArrival() {
	}

	public static void admit(Village village, Citizen citizen) {
		village.citizens.add(citizen);
		village.nextId = Math.max(village.nextId, citizen.id + 1);
		if (citizen.livingAdult() && citizen.job == Job.TRADER) {
			village.jobTargets.merge(Job.TRADER, 1, Integer::sum);
		}
		Homes.assign(village);
		JobAssigner.assign(village);
		village.log(citizen.name + " joined");
	}
}
