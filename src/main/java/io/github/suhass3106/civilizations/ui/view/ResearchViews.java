package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Missing;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import io.github.suhass3106.civilizations.sim.research.Topic;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ActiveTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.AllyTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.CostRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.EraBand;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ResearchPart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicLink;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicState;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ResearchViews {
	public static final List<String> BRANCHES =
		List.of("soldiers", "artillery", "defences", "vehicles", "messages", "ships", "aircraft", "tactics");
	private static final int PERCENT = 100;

	private ResearchViews() {
	}

	public static ResearchPart research(CivWorldState state, Kingdom kingdom, TopicTree topics) {
		if (kingdom == null) {
			return ResearchPart.EMPTY;
		}
		ResearchState research = Research.of(state, kingdom.id).orElseGet(ResearchState::new);
		Optional<Village> capital = Villages.byId(state, kingdom.capitalId);
		Map<String, List<TopicRow>> bands = new LinkedHashMap<>();
		for (Topic topic : topics.all()) {
			bands.computeIfAbsent(topic.era(), era -> new ArrayList<>())
				.add(row(topic, research, topics.missing(topic, state, kingdom), capital));
		}
		return new ResearchPart((int) Knowledge.of(state, kingdom),
			bands.entrySet().stream().map(band -> new EraBand(band.getKey(), List.copyOf(band.getValue()))).toList(),
			topics.topic(research.active).map(topic -> active(topic, research, Knowledge.libraryLevel(state, kingdom))),
			List.copyOf(research.queue), allies(state, kingdom));
	}

	private static TopicRow row(Topic topic, ResearchState research, List<Missing> missing, Optional<Village> capital) {
		TopicState shown = stateOf(topic, research, missing);
		boolean settled = shown == TopicState.FINISHED || shown == TopicState.ACTIVE;
		return new TopicRow(topic.id(), shown, topic.last() ? TopicRow.FULL_BAR : Math.max(0, BRANCHES.indexOf(topic.branch())),
			topic.row(), topic.hours(),
			topic.last() ? List.of()
				: topic.needs().stream().map(need -> new TopicLink(need, research.finished.contains(need))).toList(),
			topic.cost().stream().map(cost -> costRow(cost, settled ? Optional.empty() : capital)).toList(),
			settled ? List.of() : missing, topic.unlocks());
	}

	private static CostRow costRow(Cost cost, Optional<Village> capital) {
		return new CostRow(cost.good(), cost.amount(),
			capital.map(village -> Math.min(cost.amount(), cost.available(village))).orElse(cost.amount()));
	}

	private static TopicState stateOf(Topic topic, ResearchState research, List<Missing> missing) {
		if (research.finished.contains(topic.id())) {
			return TopicState.FINISHED;
		}
		if (research.active.equals(topic.id())) {
			return TopicState.ACTIVE;
		}
		if (research.queue.contains(topic.id())) {
			return TopicState.QUEUED;
		}
		return missing.isEmpty() ? TopicState.OPEN : TopicState.LOCKED;
	}

	private static ActiveTopic active(Topic topic, ResearchState research, int libraryLevel) {
		return new ActiveTopic(topic.id(),
			(int) (PERCENT - Math.ceilDiv(research.remainingTicks * PERCENT, Math.max(1, topic.ticks()))),
			Math.ceilDiv(research.remainingTicks, Topic.HOUR_TICKS), libraryLevel < topic.libraryLevel());
	}

	private static List<AllyTopic> allies(CivWorldState state, Kingdom kingdom) {
		return state.kingdoms.stream()
			.filter(other -> other.id != kingdom.id && Relations.state(kingdom, other) == RelationState.ALLIANCE)
			.flatMap(other -> Research.of(state, other.id)
				.filter(research -> research.speededBy.isEmpty() && Research.has(state, kingdom, research.active))
				.map(research -> new AllyTopic(other.id, other.name, research.active)).stream())
			.toList();
	}
}
