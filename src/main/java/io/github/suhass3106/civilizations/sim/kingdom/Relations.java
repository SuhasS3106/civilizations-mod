package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class Relations {
	public static final int LIMIT = 100;
	public static final int HOSTILE_AT = -30;
	public static final int TRADE_AT = 30;
	public static final int ALLIANCE_AT = 60;
	public static final int STEP = 2;
	public static final int EVENT_DECAY = 1;
	public static final int COINS_PER_TEN_CITIZENS = 2;
	public static final String LAND_TAKEN = "land_taken";
	public static final String BASE = "base";
	public static final int LAND_TAKEN_POINTS = -40;
	private static final int COMMON_BORDER_CHUNKS = 8;
	private static final int COMMON_BORDER_CAP = 20;
	private static final int CONTESTED_PENALTY = 10;
	private static final int CONTESTED_CAP = 30;

	public record Borders(Map<Long, Integer> commonChunks, Map<Long, Integer> contestedLands) {
		public static Borders none() {
			return new Borders(Map.of(), Map.of());
		}

		private int common(Kingdom a, Kingdom b) {
			return commonChunks.getOrDefault(key(a.id, b.id), 0);
		}

		private int contested(Kingdom a, Kingdom b) {
			return contestedLands.getOrDefault(key(a.id, b.id), 0);
		}
	}

	private Relations() {
	}

	public static long key(int a, int b) {
		return ((long) Math.min(a, b) << 32) | (Math.max(a, b) & 0xffffffffL);
	}

	public static int base(Kingdom a, Kingdom b, Borders borders) {
		int commonPenalty = Math.min(COMMON_BORDER_CAP, borders.common(a, b) / COMMON_BORDER_CHUNKS);
		int contestedPenalty = Math.min(CONTESTED_CAP, borders.contested(a, b) * CONTESTED_PENALTY);
		return 10 + (personalityValue(a) + personalityValue(b)) / 2 - commonPenalty - contestedPenalty;
	}

	private static int personalityValue(Kingdom k) {
		return switch (k.personality) {
			case AGGRESSIVE -> -20;
			case TRADER -> 20;
			case DEFENSIVE -> 0;
		};
	}

	public static void event(Kingdom a, int otherId, String cause, int amount) {
		if (a.id == otherId) {
			return;
		}
		a.relationEvents.computeIfAbsent(otherId, id -> new TreeMap<>()).merge(cause, amount, Integer::sum);
	}

	public static void forgive(Kingdom a, int otherId, String cause) {
		a.relationEvents.getOrDefault(otherId, new TreeMap<>()).remove(cause);
	}

	public static int eventsTotal(Kingdom a, int otherId) {
		return a.relationEvents.getOrDefault(otherId, Map.of()).values().stream().mapToInt(Integer::intValue).sum();
	}

	static int lower(Kingdom a, Kingdom b) {
		return Math.min(a.relations.getOrDefault(b.id, 0), b.relations.getOrDefault(a.id, 0));
	}

	public static RelationState state(Kingdom a, Kingdom b) {
		if (a.id == b.id) {
			return RelationState.NEUTRAL;
		}
		int low = lower(a, b);
		if (low <= HOSTILE_AT) {
			return RelationState.HOSTILE;
		}
		boolean bothAggressive = a.personality == Personality.AGGRESSIVE && b.personality == Personality.AGGRESSIVE;
		if (low >= ALLIANCE_AT && !bothAggressive) {
			return RelationState.ALLIANCE;
		}
		if (low >= TRADE_AT) {
			return RelationState.TRADE;
		}
		return RelationState.NEUTRAL;
	}

	public static void daily(CivWorldState state, Borders borders) {
		Set<Integer> ids = state.kingdoms.stream().map(k -> k.id).collect(Collectors.toSet());
		for (Kingdom a : state.kingdoms) {
			a.relations.keySet().retainAll(ids);
			a.relationEvents.keySet().retainAll(ids);
			for (Kingdom b : state.kingdoms) {
				if (a.id != b.id) {
					moveRelation(state, a, b, borders);
				}
			}
			a.relations.keySet().retainAll(ids);
			decayEvents(a);
		}
		state.kingdoms.forEach(k -> payTrade(state, k));
	}

	private static void moveRelation(CivWorldState state, Kingdom a, Kingdom b, Borders borders) {
		int target = clamp(base(a, b, borders) + eventsTotal(a, b.id) + GrowthFear.change(state, a, b));
		int current = a.relations.getOrDefault(b.id, 0);
		int next = Math.abs(target - current) <= STEP ? target : current + Integer.signum(target - current) * STEP;
		a.relations.put(b.id, clamp(next));
	}

	private static void decayEvents(Kingdom a) {
		a.relationEvents.values().forEach(events -> events.replaceAll((cause, value) -> towardZero(value)));
		a.relationEvents.values().removeIf(events -> {
			events.values().removeIf(value -> value == 0);
			return events.isEmpty();
		});
	}

	private static int towardZero(int value) {
		return value > 0 ? value - EVENT_DECAY : value < 0 ? value + EVENT_DECAY : 0;
	}

	private static void payTrade(CivWorldState state, Kingdom a) {
		int citizens = citizens(state, a);
		state.kingdoms.stream()
			.filter(b -> b.id != a.id)
			.filter(b -> {
				RelationState s = state(a, b);
				return s == RelationState.TRADE || s == RelationState.ALLIANCE;
			})
			.forEach(b -> {
				int smaller = Math.min(citizens, citizens(state, b));
				long coins = (long) smaller / 10 * COINS_PER_TEN_CITIZENS;
				Villages.byId(state, a.capitalId).ifPresent(v -> v.treasury.deposit(coins));
			});
	}

	private static int citizens(CivWorldState state, Kingdom k) {
		return k.villageIds.stream()
			.map(id -> Villages.byId(state, id))
			.flatMap(Optional::stream)
			.map(v -> v.citizens)
			.flatMap(List::stream)
			.filter(c -> !c.dead)
			.mapToInt(c -> 1)
			.sum();
	}

	private static int clamp(int value) {
		return Math.max(-LIMIT, Math.min(LIMIT, value));
	}
}
