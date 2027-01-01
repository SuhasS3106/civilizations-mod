package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public enum WarReason {
	BASE("base"),
	REVENGE("revenge"),
	ALLIANCE("alliance"),
	SHORTAGE("shortage"),
	LAND("land"),
	WEAKNESS("weakness"),
	PASSAGE("passage");

	public static final double LAND_DISTANCE = 1500;
	public static final int REVENGE_AT = -20;
	public static final double EASY_VICTORY = 0.75;
	public static final double LOW_APPROVAL = 40;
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
		if (Removals.between(state, king.id, enemy.id).isPresent()) {
			return Optional.of(BASE);
		}
		if (Relations.eventsTotal(king, enemy.id) <= REVENGE_AT) {
			return Optional.of(REVENGE);
		}
		if (attacksAnAlly(state, king, enemy)) {
			return Optional.of(ALLIANCE);
		}
		if (RailDeals.gavePassageAgainst(state, king.id, enemy.id)) {
			return Optional.of(PASSAGE);
		}
		if (Relations.state(king, enemy) == RelationState.TRADE) {
			return Optional.empty();
		}
		if (hasWhatWeNeed(state, king, enemy)) {
			return Optional.of(SHORTAGE);
		}
		if (king.personality != Personality.AGGRESSIVE) {
			return Optional.empty();
		}
		if (hasLandThatWeWant(state, king, enemy)) {
			return Optional.of(LAND);
		}
		return chance >= EASY_VICTORY || hasAnArmyAway(state, enemy) || isUnpopular(state, enemy)
			? Optional.of(WEAKNESS) : Optional.empty();
	}

	private static boolean hasAnArmyAway(CivWorldState state, Kingdom enemy) {
		return state.military.armies.stream()
			.anyMatch(army -> army.kingdomId == enemy.id && !army.garrison && army.march != null);
	}

	private static boolean isUnpopular(CivWorldState state, Kingdom enemy) {
		return Villages.byId(state, enemy.capitalId)
			.filter(capital -> capital.approval.value() < LOW_APPROVAL).isPresent();
	}

	private static boolean hasLandThatWeWant(CivWorldState state, Kingdom king, Kingdom enemy) {
		Set<ResourceLands.Resource> own = outposts(state, king).map(outpost -> outpost.resource)
			.collect(Collectors.toSet());
		return Villages.byId(state, king.capitalId).stream().anyMatch(capital -> outposts(state, enemy)
			.filter(outpost -> outpost.centre.horizontalDistance(capital.centre) <= LAND_DISTANCE)
			.anyMatch(outpost -> !own.contains(outpost.resource)));
	}

	private static Stream<Village> outposts(CivWorldState state, Kingdom kingdom) {
		return kingdom.villageIds.stream().flatMap(id -> Villages.byId(state, id).stream())
			.filter(village -> village.kind == VillageKind.OUTPOST && village.resource != null);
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
