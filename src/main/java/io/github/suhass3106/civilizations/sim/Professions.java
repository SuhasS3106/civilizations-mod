package io.github.suhass3106.civilizations.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

public final class Professions {
	public static final List<String> GEAR = List.of("minecraft:toolsmith", "minecraft:weaponsmith", "minecraft:armorer");
	private static final List<String> OTHERS = List.of("minecraft:butcher", "minecraft:cartographer", "minecraft:cleric",
		"minecraft:farmer", "minecraft:fisherman", "minecraft:fletcher", "minecraft:leatherworker", "minecraft:librarian",
		"minecraft:mason", "minecraft:shepherd");
	public static final List<String> ALL = join(GEAR, OTHERS);

	private static final int VILLAGE_OTHERS = 3;

	private Professions() {
	}

	public static List<String> guaranteed(boolean capital, long seed) {
		if (capital) {
			return ALL;
		}
		List<String> left = new ArrayList<>(OTHERS);
		List<String> chosen = new ArrayList<>();
		SplittableRandom random = new SplittableRandom(seed);
		for (int i = 0; i < VILLAGE_OTHERS; i++) {
			chosen.add(left.remove(random.nextInt(left.size())));
		}
		return join(GEAR, chosen);
	}

	private static List<String> join(List<String> first, List<String> second) {
		List<String> all = new ArrayList<>(first);
		all.addAll(second);
		return List.copyOf(all);
	}

	static void restore(Village village, long day, int lostDays) {
		for (String profession : village.guaranteedProfessions) {
			if (village.citizens.stream().anyMatch(c -> !c.dead && profession.equals(c.profession))) {
				village.missingSince.remove(profession);
			} else if (day - village.missingSince.computeIfAbsent(profession, missing -> day - 1) >= lostDays) {
				learner(village).ifPresent(citizen -> {
					citizen.profession = profession;
					citizen.tradeData = null;
					village.missingSince.remove(profession);
				});
			}
		}
	}

	private static Optional<Citizen> learner(Village village) {
		return village.citizens.stream()
			.filter(c -> c.livingAdult() && !c.nitwit && c.profession == null)
			.max(Comparator.comparing((Citizen c) -> c.job == Job.IDLE).thenComparingInt(c -> c.id));
	}
}
