package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Job;
import java.util.Optional;

public final class CitizenLooks {
	public static final String NONE = "minecraft:none";

	private CitizenLooks() {
	}

	public static String profession(Job job, boolean child, boolean nitwit, Optional<String> tradeProfession) {
		if (child) {
			return NONE;
		}
		return switch (job) {
			case TRADER -> tradeProfession.orElse(NONE);
			case BUILDER -> "minecraft:mason";
			case FARMER -> "minecraft:farmer";
			case STAFF -> "minecraft:librarian";
			case GUNSMITH -> "minecraft:weaponsmith";
			case GUARD, SOLDIER -> "minecraft:armorer";
			case CAMP_WORKER -> "minecraft:farmer";
			case IDLE -> nitwit ? "minecraft:nitwit" : NONE;
		};
	}
}
