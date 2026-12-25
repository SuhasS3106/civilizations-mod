package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public enum WarReason {
	REVENGE("revenge"),
	ALLIANCE("alliance"),
	SHORTAGE("shortage"),
	WEAKNESS("weakness");

	public static final int REVENGE_AT = -20;
	public static final double EASY_VICTORY = 0.8;
	public static final long LITTLE = 20;
	public static final long MUCH = 200;
	private static final List<String> NEEDED_GOODS = List.of(Goods.WOOD, Goods.METAL);

	public final String key;

	WarReason(String key) {
		this.key = key;
	}

	public static Optional<WarReason> of(CivWorldState state, Kingdom king, Kingdom enemy, double chance) {
		if (Relations.state(king, enemy) == RelationState.ALLIANCE) {
			return Optional.empty();
		}
		if (Relations.eventsTotal(king, enemy.id) <= REVENGE_AT) {
			return Optional.of(REVENGE);
		}
		if (attacksAnAlly(state, king, enemy)) {
			return Optional.of(ALLIANCE);
		}
		if (Relations.state(king, enemy) == RelationState.TRADE) {
			return Optional.empty();
		}
		if (hasWhatWeNeed(state, king, enemy)) {
			return Optional.of(SHORTAGE);
		}
		return king.personality == Personality.AGGRESSIVE && chance >= EASY_VICTORY
			? Optional.of(WEAKNESS)
			: Optional.empty();
	}

	boolean startsWithADemand() {
		return this == SHORTAGE || this == WEAKNESS;
	}

	static String wantedGood(CivWorldState state, Kingdom king, Kingdom enemy) {
		return Villages.byId(state, enemy.capitalId).stream()
			.flatMap(town -> NEEDED_GOODS.stream()
				.sorted(Comparator.comparingLong((String good) -> -town.stockpile.count(good))))
			.filter(good -> Villages.byId(state, king.capitalId)
				.filter(own -> own.stockpile.count(good) < LITTLE).isPresent())
			.findFirst().orElse(NEEDED_GOODS.getFirst());
	}

	private static boolean attacksAnAlly(CivWorldState state, Kingdom king, Kingdom enemy) {
		return state.military.wars.stream()
			.filter(war -> war.attackers.contains(enemy.id))
			.flatMap(war -> war.defenders.stream())
			.flatMap(id -> Kingdoms.byId(state, id).stream())
			.anyMatch(ally -> Relations.state(king, ally) == RelationState.ALLIANCE);
	}

	private static boolean hasWhatWeNeed(CivWorldState state, Kingdom king, Kingdom enemy) {
		Optional<Village> own = Villages.byId(state, king.capitalId);
		Optional<Village> other = Villages.byId(state, enemy.capitalId);
		return own.isPresent() && other.isPresent() && NEEDED_GOODS.stream().anyMatch(good ->
			own.get().stockpile.count(good) < LITTLE && other.get().stockpile.count(good) >= MUCH);
	}
}
