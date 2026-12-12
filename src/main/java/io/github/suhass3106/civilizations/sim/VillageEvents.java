package io.github.suhass3106.civilizations.sim;

public final class VillageEvents {
	private VillageEvents() {
	}

	public static void raidDefended(Village village, SimConfig config) {
		if (village.status != Village.Status.RULED) {
			return;
		}
		village.approval.addEvent("raid_defended", config.raidDefendedApproval(), config);
		village.log("raid defended");
	}
}
