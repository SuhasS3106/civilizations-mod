package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.Locale;
import java.util.function.ToDoubleFunction;

public enum GunNumber {
	DAMAGE(GunStats::damage, true),
	SHOTS(GunStats::shots, true),
	RELOAD_TICKS(GunStats::reloadTicks, false),
	GOOD_RANGE(GunStats::goodRange, true),
	SPREAD_AIMED(GunStats::spreadAimed, false),
	SPREAD_HIP(GunStats::spreadHip, false),
	RECOIL(GunStats::recoil, false),
	PUSH(GunStats::push, true),
	AIM_TICKS(gun -> gun.handling().aimTicks(), false),
	AIMED_WALK(gun -> gun.handling().aimedWalk(), true),
	AIMED_VIEW(gun -> gun.handling().aimedView(), true),
	CLOSE_DAMAGE(gun -> gun.handling().closeDamage(), true);

	private final ToDoubleFunction<GunStats> value;
	private final boolean moreIsBetter;

	GunNumber(ToDoubleFunction<GunStats> value, boolean moreIsBetter) {
		this.value = value;
		this.moreIsBetter = moreIsBetter;
	}

	public double of(GunStats gun) {
		return value.applyAsDouble(gun);
	}

	public boolean isBetter(double before, double after) {
		return moreIsBetter ? after > before : after < before;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
