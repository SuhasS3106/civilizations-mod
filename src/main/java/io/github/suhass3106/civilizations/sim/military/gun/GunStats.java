package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.List;
import java.util.Map;

public record GunStats(String id, double damage, int pellets, int shots, int reloadTicks, int fireIntervalTicks,
		double goodRange, double speed, double gravity, double spreadAimed, double spreadHip, double recoil, double push,
		String ammunition, List<String> slots, Handling handling) {
	public record Handling(int aimTicks, double aimedWalk, double aimedView, double closeDamage, int standTicks,
			boolean scope) {
		public static final Handling USUAL = new Handling(4, 0.4, 0.7, 1, 0, false);

		public boolean needsAStand() {
			return standTicks > 0;
		}
	}

	public GunStats {
		slots = List.copyOf(slots);
	}

	public GunStats times(Map<GunNumber, Double> factors) {
		Handling changed = new Handling(whole(factors, GunNumber.AIM_TICKS), part(factors, GunNumber.AIMED_WALK),
			part(factors, GunNumber.AIMED_VIEW), part(factors, GunNumber.CLOSE_DAMAGE), handling.standTicks(),
			handling.scope());
		return new GunStats(id, part(factors, GunNumber.DAMAGE), pellets, whole(factors, GunNumber.SHOTS),
			whole(factors, GunNumber.RELOAD_TICKS), fireIntervalTicks, part(factors, GunNumber.GOOD_RANGE), speed, gravity,
			part(factors, GunNumber.SPREAD_AIMED), part(factors, GunNumber.SPREAD_HIP), part(factors, GunNumber.RECOIL),
			part(factors, GunNumber.PUSH), ammunition, slots, changed);
	}

	private double part(Map<GunNumber, Double> factors, GunNumber number) {
		return number.of(this) * factors.getOrDefault(number, 1.0);
	}

	private int whole(Map<GunNumber, Double> factors, GunNumber number) {
		return Math.max(1, (int) Math.round(part(factors, number)));
	}
}
