package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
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
		long citizens = target.villageIds.stream()
			.flatMap(id -> Villages.byId(state, id).stream())
			.mapToLong(v -> v.citizens.size())
			.sum();
		return PER_SETTLEMENT * target.villageIds.size() + PER_CITIZEN * citizens;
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
		if (Relations.state(receiver, target) == RelationState.WAR) {
			return refused(AnnexRefusal.WAR);
		}
		if (target.reputation.getOrDefault(ruler, 0) < MIN_REPUTATION) {
			return refused(AnnexRefusal.LOW_REPUTATION);
		}
		if (target.villageIds.isEmpty()) {
			return refused(AnnexRefusal.WRONG_PLACE);
		}
		Optional<Village> capital = Villages.byId(state, receiver.capitalId);
		long price = price(state, target);
		if (capital.isEmpty() || !capital.get().treasury.withdraw(price)) {
			return refused(AnnexRefusal.TOO_POOR);
		}
		List<Village> joined = target.villageIds.stream()
			.flatMap(id -> Villages.byId(state, id).stream())
			.toList();
		pay(joined, price);
		for (int id : List.copyOf(target.villageIds)) {
			Villages.byId(state, id).ifPresent(v -> Kingdoms.addVillage(state, receiver, v));
		}
		if (target.siteCell != null) {
			receiver.heldCells.add(target.siteCell);
		}
		receiver.heldCells.addAll(target.heldCells);
		state.kingdoms.stream()
			.filter(k -> k.id != receiver.id && k.id != target.id && k.lastContact.containsKey(ruler))
			.forEach(k -> Relations.event(k, receiver.id, "annexation", FIRST_EVENT * (receiver.annexations + 1)));
		receiver.annexations++;
		state.kingdoms.remove(target);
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
