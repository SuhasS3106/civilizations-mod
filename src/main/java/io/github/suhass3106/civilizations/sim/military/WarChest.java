package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;

public record WarChest(long balance, double share) {
	public static final double FIRST_SHARE = 0.1;
	public static final WarChest EMPTY = new WarChest(0, FIRST_SHARE);

	public static WarChest of(CivWorldState state, int kingdomId) {
		return state.military.chests.getOrDefault(kingdomId, EMPTY);
	}

	public static long balance(CivWorldState state, int kingdomId) {
		return of(state, kingdomId).balance();
	}

	public static void deposit(CivWorldState state, int kingdomId, long coins) {
		if (coins < 0) {
			throw new IllegalArgumentException("negative deposit: " + coins);
		}
		if (coins > 0) {
			WarChest chest = of(state, kingdomId);
			state.military.chests.put(kingdomId, new WarChest(chest.balance + coins, chest.share));
		}
	}

	public static boolean withdraw(CivWorldState state, int kingdomId, long coins) {
		WarChest chest = of(state, kingdomId);
		if (coins < 0 || coins > chest.balance) {
			return false;
		}
		if (coins > 0) {
			state.military.chests.put(kingdomId, new WarChest(chest.balance - coins, chest.share));
		}
		return true;
	}

	public static void setShare(CivWorldState state, int kingdomId, double part) {
		state.military.chests.put(kingdomId, new WarChest(balance(state, kingdomId), Math.clamp(part, 0, 1)));
	}

	public static void collect(CivWorldState state, Village village, Village payer) {
		if (village.ledger.isEmpty()) {
			return;
		}
		Kingdoms.of(state, village.id).ifPresent(kingdom -> {
			long wanted = (long) (village.ledger.getLast().taxes() * of(state, kingdom.id).share);
			deposit(state, kingdom.id, payer.treasury.withdrawUpTo(wanted));
		});
	}
}
