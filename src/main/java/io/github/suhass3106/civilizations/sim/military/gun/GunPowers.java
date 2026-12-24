package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.Map;

public record GunPowers(Map<GunPower, Double> values) {
	public static final GunPowers NONE = new GunPowers(Map.of());
	private static final double SHORTEST_RELOAD = 0.1;

	public GunPowers {
		values = Map.copyOf(values);
	}

	public double of(GunPower power) {
		return values.getOrDefault(power, 0.0);
	}

	public int whole(GunPower power) {
		return (int) Math.round(of(power));
	}

	public int reloadTicks(GunStats gun) {
		return (int) Math.round(gun.reloadTicks() * Math.max(SHORTEST_RELOAD, 1 - of(GunPower.FASTER_RELOAD)));
	}
}
