package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;

public final class Volley {
	public static final int WINDOW_TICKS = 10;
	public static final int LONGEST_WAIT = 40;

	private static final long NEVER = Long.MIN_VALUE / 2;
	private long firedAt = NEVER;
	private long firstAsked = NEVER;
	private long lastAsked = NEVER;

	public boolean mayFire(Squad squad, long tick) {
		if (!squad.order.formation().equals(Formations.LINE) || tick - firedAt <= WINDOW_TICKS) {
			return true;
		}
		if (tick - lastAsked > WINDOW_TICKS) {
			firstAsked = tick;
		}
		lastAsked = tick;
		if (squad.members.stream().filter(Volley::fires).allMatch(soldier -> soldier.attackCooldown == 0)
				|| tick - firstAsked >= LONGEST_WAIT) {
			firedAt = tick;
			return true;
		}
		return false;
	}

	private static boolean fires(Soldier soldier) {
		return soldier.state == SoldierState.READY && soldier.combat.shoots() && soldier.ammunition > 0;
	}
}
