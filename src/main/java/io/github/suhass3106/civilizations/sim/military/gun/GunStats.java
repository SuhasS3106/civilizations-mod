package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.List;

public record GunStats(String id, double damage, int pellets, int shots, int reloadTicks, int fireIntervalTicks,
		double goodRange, double speed, double gravity, double spreadAimed, double spreadHip, double recoil, double push,
		String ammunition, List<String> slots) {
	public GunStats {
		slots = List.copyOf(slots);
	}
}
