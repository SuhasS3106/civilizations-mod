package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.List;

public record GunPlan(String weaponId, String topic, List<String> parts) {
	public static final int MOST_PARTS = 4;

	public GunPlan {
		parts = List.copyOf(parts);
	}
}
