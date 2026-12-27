package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.List;
import java.util.Optional;

public final class Annexation {
	public static final long PER_SETTLEMENT = 200;
	public static final long PER_CITIZEN = 5;
	public static final int MIN_REPUTATION = 0;
	public static final int FIRST_EVENT = -15;

	private Annexation() {
	}

	public static long price(CivWorldState state, Kingdom target) {
		return price(villagesOf(state, target));
	}

	private static long price(List<Village> joined) {
		long citizens = joined.stream()
			.flatMap(v -> v.citizens.stream())
			.filter(c -> !c.dead)
			.count();
		return PER_SETTLEMENT * joined.size() + PER_CITIZEN * citizens;
	}

	private static List<Village> villagesOf(CivWorldState state, Kingdom target) {
		return target.villageIds.stream()
			.flatMap(id -> Villages.byId(state, id).stream())
			.toList();
	}

	public static AnnexResult annex(CivWorldState state, PlayerRef ruler, Kingdom target) {
		Optional<Kingdom> mine = Kingdoms.ruledBy(state, ruler);
		if (mine.isEmpty()) {
			return refused(AnnexRefusal.NO_KINGDOM);
		}
		Kingdom receiver = mine.get();
		if (target.playerRuled()) {
			return refused(AnnexRefusal.PLAYER_RULED);
		}
		if (Wars.atWar(state, receiver.id, target.id)) {
			return refused(AnnexRefusal.WAR);
		}
		if (Relations.state(receiver, target) == RelationState.HOSTILE) {
			return refused(AnnexRefusal.HOSTILE);
		}
		if (target.reputation.getOrDefault(ruler, 0) < MIN_REPUTATION) {
			return refused(AnnexRefusal.LOW_REPUTATION);
		}
		List<Village> joined = villagesOf(state, target);
		if (joined.isEmpty()) {
			return refused(AnnexRefusal.WRONG_PLACE);
		}
		Optional<Village> capital = Villages.byId(state, receiver.capitalId);
		long price = price(joined);
		if (capital.isEmpty() || !capital.get().treasury.withdraw(price)) {
			return refused(AnnexRefusal.TOO_POOR);
		}
		pay(joined, price);
		joined.forEach(v -> Kingdoms.addVillage(state, receiver, v));
		if (target.siteCell != null) {
			receiver.heldCells.add(target.siteCell);
		}
		receiver.heldCells.addAll(target.heldCells);
		state.kingdoms.stream()
			.filter(k -> k.id != receiver.id && k.id != target.id && k.lastContact.containsKey(ruler))
			.forEach(k -> Relations.event(k, receiver.id, "annexation", FIRST_EVENT * (receiver.annexations + 1)));
		receiver.annexations++;
		Kingdoms.remove(state, target);
		return new AnnexResult.Annexed(receiver);
	}

	private static void pay(List<Village> joined, long price) {
		long share = price / joined.size();
		long remainder = price % joined.size();
		for (int i = 0; i < joined.size(); i++) {
			joined.get(i).treasury.deposit(share + (i == 0 ? remainder : 0));
		}
	}

	private static AnnexResult refused(AnnexRefusal reason) {
		return new AnnexResult.Refused(reason);
	}
}
