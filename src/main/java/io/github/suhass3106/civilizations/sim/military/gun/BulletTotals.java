package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.HashMap;
import java.util.Map;

public final class BulletTotals {
	static final int PROTECTION_TICKS = 10;

	private final Map<Integer, Total> byTarget = new HashMap<>();

	private record Total(double damage, long since) {
		boolean over(long tick) {
			return tick - since >= PROTECTION_TICKS;
		}
	}

	public double add(int targetEntity, double damage, long tick) {
		byTarget.values().removeIf(total -> total.over(tick));
		return byTarget.merge(targetEntity, new Total(damage, tick),
			(old, hit) -> new Total(old.damage + hit.damage, old.since)).damage;
	}
}
