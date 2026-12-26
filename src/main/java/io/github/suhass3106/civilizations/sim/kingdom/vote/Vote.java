package io.github.suhass3106.civilizations.sim.kingdom.vote;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record Vote(int id, int kingdomId, Subject subject, int otherKingdomId, Optional<PlayerRef> candidate,
		List<PeaceOffer.Term> terms, long endsAt, Map<PlayerRef, Ballot> ballots) {
	public enum Subject {
		WAR,
		PEACE,
		RULER
	}

	public record Outcome(Vote vote, boolean passed) {
	}

	public Vote {
		terms = List.copyOf(terms);
		ballots = Map.copyOf(ballots);
	}

	public Vote withBallot(PlayerRef player, Ballot ballot) {
		Map<PlayerRef, Ballot> next = new LinkedHashMap<>(ballots);
		next.put(player, ballot);
		return new Vote(id, kingdomId, subject, otherKingdomId, candidate, terms, endsAt, next);
	}
}
