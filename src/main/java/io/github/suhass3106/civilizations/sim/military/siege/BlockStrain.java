package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashMap;
import java.util.Map;

public final class BlockStrain {
	public static final long FORGETS_AFTER = 6000;
	public static final double FORCE_OF_ONE_POWER = 3.5;
	private static final double SMALLEST_SHARE = 0.02;

	private record Strain(String block, double lost, long tick) {
	}

	private final Map<Pos, Strain> strains = new HashMap<>();

	public static double force(double power, double radius, double distance) {
		return distance > radius ? 0 : power * FORCE_OF_ONE_POWER * (2 - distance / Math.max(1, radius));
	}

	public boolean hit(Pos pos, String block, double strength, double force, long tick) {
		Strain before = strains.get(pos);
		boolean isRemembered = before != null && before.block().equals(block) && tick - before.tick() <= FORGETS_AFTER;
		double lost = (isRemembered ? before.lost() : 0) + force;
		if (lost >= strength) {
			strains.remove(pos);
			return true;
		}
		if (force >= strength * SMALLEST_SHARE) {
			strains.put(pos, new Strain(block, lost, tick));
		}
		return false;
	}

	public void clear(Pos pos) {
		strains.remove(pos);
	}

	public void forget(long tick) {
		strains.values().removeIf(strain -> tick - strain.tick() > FORGETS_AFTER);
	}

	public int size() {
		return strains.size();
	}
}
