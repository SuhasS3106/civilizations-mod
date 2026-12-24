package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.Map;

public record Attachment(String id, String slot, String era, Map<GunNumber, Double> factors) {
	public static final String METAL = "metal";

	public Attachment {
		factors = Map.copyOf(factors);
	}
}
