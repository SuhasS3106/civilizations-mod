package io.github.suhass3106.civilizations.sim.research;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.research.ResearchEvent.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ResearchNotices {
	private static final String PREFIX = "research";
	private static final int PARTS = 3;

	private ResearchNotices() {
	}

	public static void step(CivWorldState state, TopicTree topics, long ticks) {
		Research.forgetLostKingdoms(state);
		for (ResearchEvent event : Research.advance(state, topics, ticks)) {
			Kingdoms.byId(state, event.kingdomId()).filter(k -> k.playerRuled())
				.ifPresent(k -> k.pendingNotices.add(PREFIX + ":" + event.kind() + ":" + event.topicId()));
		}
	}

	public static List<ResearchEvent> take(int kingdomId, List<String> notices) {
		List<ResearchEvent> taken = new ArrayList<>();
		for (String notice : List.copyOf(notices)) {
			read(kingdomId, notice).ifPresent(event -> {
				taken.add(event);
				notices.remove(notice);
			});
		}
		return taken;
	}

	private static Optional<ResearchEvent> read(int kingdomId, String notice) {
		String[] parts = notice.split(":", PARTS);
		return parts.length == PARTS && parts[0].equals(PREFIX)
			? Optional.of(new ResearchEvent(kingdomId, Kind.valueOf(parts[1]), parts[2]))
			: Optional.empty();
	}
}
