package io.github.suhass3106.civilizations.sim.research;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.research.ResearchEvent.Kind;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Research {
	public static final int QUEUE_LIMIT = 5;
	private static final int HALF = 2;

	public enum Result {
		STARTED, QUEUED, SPEEDED_UP, CANCELLED, UNKNOWN, FINISHED_BEFORE, IN_THE_LIST, QUEUE_FULL, NOT_POSSIBLE,
		NO_ALLIANCE, ALLY_WITHOUT_TOPIC, HELPED_BEFORE, TOO_POOR;

		public boolean accepted() {
			return this == STARTED || this == QUEUED || this == SPEEDED_UP || this == CANCELLED;
		}
	}

	private Research() {
	}

	public static Optional<ResearchState> of(CivWorldState state, int kingdomId) {
		return Optional.ofNullable(state.military.research.get(kingdomId));
	}

	public static Set<String> finished(CivWorldState state, int kingdomId) {
		return of(state, kingdomId).map(r -> r.finished).orElse(Set.of());
	}

	public static Set<String> finishedFor(CivWorldState state, Village village) {
		return Kingdoms.of(state, village.id).map(k -> finished(state, k.id)).orElse(Set.of());
	}

	public static boolean has(CivWorldState state, Kingdom kingdom, String topicId) {
		return finished(state, kingdom.id).contains(topicId);
	}

	public static void finishAll(CivWorldState state, TopicTree topics, Kingdom kingdom) {
		ResearchState research = open(state, kingdom.id);
		List<ResearchEvent> events = new ArrayList<>();
		research.queue.clear();
		research.halfDone.clear();
		research.waitingFor = "";
		topics.all().forEach(topic -> finish(kingdom, research, topic, events));
	}

	public static Result start(CivWorldState state, TopicTree topics, int kingdomId, String topicId) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		Optional<Topic> topic = topics.topic(topicId);
		if (kingdom.isEmpty() || topic.isEmpty()) {
			return Result.UNKNOWN;
		}
		ResearchState research = open(state, kingdomId);
		if (research.finished.contains(topicId)) {
			return Result.FINISHED_BEFORE;
		}
		if (research.active.equals(topicId) || research.queue.contains(topicId)) {
			return Result.IN_THE_LIST;
		}
		if (!research.active.isEmpty() || !research.queue.isEmpty()) {
			return enqueue(research, topicId);
		}
		return begin(state, topics, kingdom.get(), research, topic.get()) ? Result.STARTED : Result.NOT_POSSIBLE;
	}

	private static Result enqueue(ResearchState research, String topicId) {
		if (research.queue.size() >= QUEUE_LIMIT) {
			return Result.QUEUE_FULL;
		}
		research.queue.add(topicId);
		return Result.QUEUED;
	}

	private static ResearchState open(CivWorldState state, int kingdomId) {
		return state.military.research.computeIfAbsent(kingdomId, id -> new ResearchState());
	}

	private static boolean begin(CivWorldState state, TopicTree topics, Kingdom kingdom, ResearchState research, Topic topic) {
		Optional<Village> capital = Villages.byId(state, kingdom.capitalId);
		if (capital.isEmpty() || !topics.missing(topic, state, kingdom).isEmpty()
				|| !Cost.payAll(topic.cost(), capital.get())) {
			return false;
		}
		research.active = topic.id();
		research.remainingTicks = research.halfDone.remove(topic.id()) ? topic.ticks() / HALF : topic.ticks();
		research.speededBy.clear();
		research.waitingFor = "";
		return true;
	}

	public static Result cancel(CivWorldState state, TopicTree topics, int kingdomId, String topicId) {
		Optional<ResearchState> found = of(state, kingdomId);
		if (found.isEmpty()) {
			return Result.UNKNOWN;
		}
		ResearchState research = found.get();
		if (research.queue.remove(topicId)) {
			research.waitingFor = "";
			return Result.CANCELLED;
		}
		if (topicId.isEmpty() || !research.active.equals(topicId)) {
			return Result.UNKNOWN;
		}
		Kingdoms.byId(state, kingdomId).flatMap(k -> Villages.byId(state, k.capitalId)).ifPresent(capital ->
			topics.topic(topicId).ifPresent(topic -> topic.cost().forEach(cost -> giveBackHalf(cost, capital))));
		clear(research);
		return Result.CANCELLED;
	}

	private static void giveBackHalf(Cost cost, Village capital) {
		switch (cost) {
			case CoinsCost coins -> capital.treasury.deposit(coins.amount() / HALF);
			case GoodsCost goods -> capital.stockpile.giveBack(goods.good(), goods.amount() / HALF);
		}
	}

	private static List<Cost> half(List<Cost> costs) {
		return costs.stream().map(Research::half).toList();
	}

	private static Cost half(Cost cost) {
		return switch (cost) {
			case CoinsCost coins -> new CoinsCost(Math.ceilDiv(coins.amount(), HALF));
			case GoodsCost goods -> new GoodsCost(goods.good(), Math.ceilDiv(goods.amount(), HALF));
		};
	}

	private static void clear(ResearchState research) {
		research.active = "";
		research.remainingTicks = 0;
		research.speededBy.clear();
	}

	public static List<ResearchEvent> advance(CivWorldState state, TopicTree topics, long ticks) {
		List<ResearchEvent> events = new ArrayList<>();
		for (Kingdom kingdom : state.kingdoms) {
			ResearchState research = state.military.research.get(kingdom.id);
			if (research != null && (!research.active.isEmpty() || !research.queue.isEmpty())) {
				advance(state, topics, kingdom, research, ticks, events);
			}
		}
		return events;
	}

	private static void advance(CivWorldState state, TopicTree topics, Kingdom kingdom, ResearchState research, long ticks,
			List<ResearchEvent> events) {
		long left = ticks;
		while (!research.active.isEmpty()) {
			Optional<Topic> topic = topics.topic(research.active);
			if (topic.isEmpty() || Knowledge.libraryLevel(state, kingdom) < topic.get().libraryLevel()) {
				return;
			}
			long used = Math.min(left, research.remainingTicks);
			research.remainingTicks -= used;
			left -= used;
			if (research.remainingTicks > 0) {
				return;
			}
			finish(kingdom, research, topic.get(), events);
			startNext(state, topics, kingdom, research, events);
		}
		startNext(state, topics, kingdom, research, events);
	}

	private static void finish(Kingdom kingdom, ResearchState research, Topic topic, List<ResearchEvent> events) {
		research.finished.add(topic.id());
		clear(research);
		events.add(new ResearchEvent(kingdom.id, Kind.FINISHED, topic.id()));
		if (topic.last()) {
			kingdom.era = topic.startsEra();
			events.add(new ResearchEvent(kingdom.id, Kind.NEW_ERA, topic.startsEra()));
		}
	}

	private static void startNext(CivWorldState state, TopicTree topics, Kingdom kingdom, ResearchState research,
			List<ResearchEvent> events) {
		if (research.queue.isEmpty() || !research.active.isEmpty()) {
			return;
		}
		String next = research.queue.getFirst();
		Optional<Topic> topic = topics.topic(next);
		if (topic.isPresent() && begin(state, topics, kingdom, research, topic.get())) {
			research.queue.removeFirst();
			events.add(new ResearchEvent(kingdom.id, Kind.STARTED, next));
		} else if (!research.waitingFor.equals(next)) {
			research.waitingFor = next;
			events.add(new ResearchEvent(kingdom.id, Kind.WAITING, next));
		}
	}

	public static Result speedUp(CivWorldState state, TopicTree topics, int allyId, int kingdomId) {
		Optional<Kingdom> ally = Kingdoms.byId(state, allyId);
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		Optional<ResearchState> research = of(state, kingdomId).filter(r -> !r.active.isEmpty());
		Optional<Topic> topic = research.flatMap(r -> topics.topic(r.active));
		if (ally.isEmpty() || kingdom.isEmpty() || topic.isEmpty()) {
			return Result.UNKNOWN;
		}
		if (allyId == kingdomId || Relations.state(ally.get(), kingdom.get()) != RelationState.ALLIANCE) {
			return Result.NO_ALLIANCE;
		}
		if (!has(state, ally.get(), topic.get().id())) {
			return Result.ALLY_WITHOUT_TOPIC;
		}
		if (!research.get().speededBy.isEmpty()) {
			return Result.HELPED_BEFORE;
		}
		Optional<Village> payer = Villages.byId(state, ally.get().capitalId);
		if (payer.isEmpty() || !Cost.payAll(half(topic.get().cost()), payer.get())) {
			return Result.TOO_POOR;
		}
		research.get().speededBy.add(allyId);
		research.get().remainingTicks /= HALF;
		return Result.SPEEDED_UP;
	}

	public static Optional<String> capture(CivWorldState state, TopicTree topics, int winnerId, int loserId,
			String buildingId) {
		Optional<Kingdom> winner = Kingdoms.byId(state, winnerId);
		if (winner.isEmpty() || Knowledge.libraryLevel(buildingId, 1) == 0) {
			return Optional.empty();
		}
		Set<String> own = finished(state, winnerId);
		Set<String> old = finished(state, loserId);
		Optional<Topic> gift = topics.all().stream()
			.filter(t -> old.contains(t.id()) && !own.contains(t.id()) && topics.hasEra(winner.get(), t))
			.filter(t -> !open(state, winnerId).halfDone.contains(t.id()))
			.findFirst();
		gift.ifPresent(topic -> giveHalf(open(state, winnerId), topic));
		return gift.map(Topic::id);
	}

	private static void giveHalf(ResearchState research, Topic topic) {
		if (research.active.equals(topic.id())) {
			research.remainingTicks = Math.max(1, research.remainingTicks - topic.ticks() / HALF);
		} else {
			research.halfDone.add(topic.id());
		}
	}

	public static void forgetLostKingdoms(CivWorldState state) {
		if (!state.military.research.isEmpty()) {
			Collection<Integer> living = state.kingdoms.stream().map(k -> k.id).toList();
			state.military.research.keySet().retainAll(living);
		}
	}
}
