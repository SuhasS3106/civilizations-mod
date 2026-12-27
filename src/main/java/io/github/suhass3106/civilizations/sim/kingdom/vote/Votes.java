package io.github.suhass3106.civilizations.sim.kingdom.vote;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Member;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.war.Peace;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Votes {
	public static final long DURATION_TICKS = Simulation.DAY_TICKS;
	public static final long ACTIVE_WINDOW_MILLIS = 3L * 24 * 3600 * 1000;
	public static final long ABSENT_RULER_MILLIS = 7L * 24 * 3600 * 1000;

	public sealed interface OpenResult {
	}

	public record Opened(Vote vote) implements OpenResult {
	}

	public record DecidedImmediately(boolean passed) implements OpenResult {
	}

	public record Refused(String reason) implements OpenResult {
	}

	private Votes() {
	}

	public static OpenResult open(CivWorldState state, int kingdomId, PlayerRef proposer, Vote.Subject subject,
			int otherKingdomId, Optional<PlayerRef> candidate, List<PeaceOffer.Term> terms, long tick,
			long nowMillis) {
		Optional<PeaceOffer> answered = subject == Vote.Subject.PEACE && terms.isEmpty()
			? received(state, kingdomId, otherKingdomId).findFirst() : Optional.empty();
		return open(state, kingdomId, proposer, subject, otherKingdomId, candidate,
			answered.map(PeaceOffer::giver).orElse(kingdomId), answered.map(PeaceOffer::terms).orElse(terms), tick,
			nowMillis);
	}

	public static OpenResult openPeace(CivWorldState state, PeaceOffer offer, PlayerRef proposer, long tick,
			long nowMillis) {
		return open(state, offer.from(), proposer, Vote.Subject.PEACE, offer.to(), Optional.empty(), offer.giver(),
			offer.terms(), tick, nowMillis);
	}

	private static Stream<PeaceOffer> received(CivWorldState state, int kingdomId, int otherKingdomId) {
		return state.military.records.offers.stream()
			.filter(o -> o.from() == otherKingdomId && o.to() == kingdomId);
	}

	private static OpenResult open(CivWorldState state, int kingdomId, PlayerRef proposer, Vote.Subject subject,
			int otherKingdomId, Optional<PlayerRef> candidate, int giver, List<PeaceOffer.Term> terms, long tick,
			long nowMillis) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		if (kingdom.isEmpty() || !Members.isMember(state, kingdomId, proposer)) {
			return new Refused("not_a_member");
		}
		if (subject == Vote.Subject.WAR && Wars.atWar(state, kingdomId, otherKingdomId)) {
			return new Refused("already_at_war");
		}
		if (subject == Vote.Subject.PEACE && !Wars.atWar(state, kingdomId, otherKingdomId)) {
			return new Refused("no_war");
		}
		boolean duplicate = state.military.records.votes.stream().anyMatch(v -> v.kingdomId() == kingdomId
			&& v.subject() == subject && v.otherKingdomId() == otherKingdomId
			&& v.candidate().equals(candidate));
		if (duplicate) {
			return new Refused("duplicate_vote");
		}
		List<Member> members = Members.of(state, kingdomId);
		if (members.size() <= 1 || kingdom.get().rulerDecidesAlone) {
			if (Roles.of(state, kingdomId, proposer) != Role.RULER) {
				return new Refused("ruler_only");
			}
			Vote immediate = new Vote(state.military.newId(), kingdomId, subject, otherKingdomId, candidate, giver, terms,
				tick, Map.of(proposer, Ballot.YES));
			applyOutcome(state, immediate, true, tick);
			tellMembers(state, new Vote.Outcome(immediate, true), tick);
			return new DecidedImmediately(true);
		}
		Vote vote = new Vote(state.military.newId(), kingdomId, subject, otherKingdomId, candidate, giver, terms,
			tick + DURATION_TICKS, Map.of(proposer, Ballot.YES));
		state.military.records.votes.add(vote);
		return new Opened(vote);
	}

	public static boolean cast(CivWorldState state, int voteId, PlayerRef player, Ballot ballot) {
		List<Vote> votes = state.military.records.votes;
		for (int i = 0; i < votes.size(); i++) {
			Vote vote = votes.get(i);
			if (vote.id() != voteId) {
				continue;
			}
			if (!Members.isMember(state, vote.kingdomId(), player)) {
				return false;
			}
			votes.set(i, vote.withBallot(player, ballot));
			return true;
		}
		return false;
	}

	public static List<Vote.Outcome> step(CivWorldState state, long tick, long nowMillis) {
		List<Vote.Outcome> closed = new ArrayList<>();
		List<Vote> open = List.copyOf(state.military.records.votes);
		for (Vote vote : open) {
			Optional<Boolean> result = evaluate(state, vote, tick, nowMillis);
			if (result.isPresent()) {
				state.military.records.votes.remove(vote);
				applyOutcome(state, vote, result.get(), tick);
				closed.add(new Vote.Outcome(vote, result.get()));
			}
		}
		return closed;
	}

	public static boolean rulerAbsent(Kingdom kingdom, long nowMillis) {
		if (kingdom.rulers.isEmpty()) {
			return true;
		}
		return kingdom.rulers.stream()
			.allMatch(r -> nowMillis - kingdom.memberLastSeen.getOrDefault(r, 0L) >= ABSENT_RULER_MILLIS);
	}

	private static Optional<Boolean> evaluate(CivWorldState state, Vote vote, long tick, long nowMillis) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, vote.kingdomId());
		if (kingdom.isEmpty()) {
			return Optional.of(false);
		}
		List<Member> members = Members.of(state, vote.kingdomId());
		Set<PlayerRef> eligible = members.stream().map(Member::player).collect(Collectors.toSet());
		long activeCount = members.stream()
			.filter(m -> m.lastSeenMillis() == 0L || nowMillis - m.lastSeenMillis() <= ACTIVE_WINDOW_MILLIS)
			.count();
		int quorum = (int) Math.ceil(Math.max(1, activeCount) / 2.0);
		int yes = 0;
		int no = 0;
		Ballot rulerBallot = null;
		for (Map.Entry<PlayerRef, Ballot> entry : vote.ballots().entrySet()) {
			if (!eligible.contains(entry.getKey())) {
				continue;
			}
			if (entry.getValue() == Ballot.YES) {
				yes++;
			} else {
				no++;
			}
			if (kingdom.get().rulers.contains(entry.getKey())) {
				rulerBallot = entry.getValue();
			}
		}
		int remaining = Math.max(0, eligible.size() - (yes + no));
		boolean expired = tick >= vote.endsAt();
		boolean rulerCanBreakTie = vote.subject() == Vote.Subject.PEACE && rulerBallot != Ballot.NO;
		boolean cannotPass = eligible.size() < quorum || (yes + remaining) < no
			|| (yes + remaining == no && !rulerCanBreakTie);
		boolean guaranteedPass = (yes + no) >= quorum && yes > no + remaining;
		if (!expired && !cannotPass && !guaranteedPass) {
			return Optional.empty();
		}
		if (yes + no < quorum) {
			return Optional.of(false);
		}
		if (yes > no) {
			return Optional.of(true);
		}
		if (yes == no && vote.subject() == Vote.Subject.PEACE && rulerBallot == Ballot.YES) {
			return Optional.of(true);
		}
		return Optional.of(false);
	}

	private static void applyOutcome(CivWorldState state, Vote vote, boolean passed, long tick) {
		if (!passed) {
			return;
		}
		if (vote.subject() == Vote.Subject.WAR) {
			if (!Wars.atWar(state, vote.kingdomId(), vote.otherKingdomId())) {
				Optional<Kingdom> a = Kingdoms.byId(state, vote.kingdomId());
				Optional<Kingdom> b = Kingdoms.byId(state, vote.otherKingdomId());
				if (a.isPresent() && b.isPresent()) {
					Wars.declare(state, a.get(), b.get(), "vote", tick);
				}
			}
		} else if (vote.subject() == Vote.Subject.PEACE) {
			long day = tick / DURATION_TICKS;
			Optional<PeaceOffer> received = received(state, vote.kingdomId(), vote.otherKingdomId())
				.filter(o -> o.terms().equals(vote.terms()) && (o.terms().isEmpty() || o.giver() == vote.giver()))
				.findFirst();
			if (received.isPresent()) {
				Peace.accept(state, received.get(), day);
			} else {
				Wars.between(state, vote.kingdomId(), vote.otherKingdomId())
					.ifPresent(war -> Peace.offer(state, vote.offer(war.id), day));
			}
		} else if (vote.subject() == Vote.Subject.RULER && vote.candidate().isPresent()) {
			Kingdoms.byId(state, vote.kingdomId()).ifPresent(k -> {
				PlayerRef newRuler = vote.candidate().get();
				if (Members.isMember(state, k.id, newRuler)) {
					for (PlayerRef old : List.copyOf(k.rulers)) {
						if (!old.equals(newRuler)) {
							k.rulers.remove(old);
							Roles.appoint(state, new Appointment(k.id, old, Role.MEMBER, Optional.empty()));
						}
					}
					Roles.dismiss(state, newRuler);
					if (!k.rulers.contains(newRuler)) {
						k.rulers.add(newRuler);
					}
				}
			});
		}
	}

	public static void tellMembers(CivWorldState state, Vote.Outcome outcome, long tick) {
		Vote vote = outcome.vote();
		Kingdoms.byId(state, vote.kingdomId()).ifPresent(kingdom -> {
			String suffix = outcome.passed() ? "passed" : "failed";
			String event;
			List<String> words;
			if (vote.subject() == Vote.Subject.WAR) {
				event = "vote_war_" + suffix;
				words = List.of(otherKingdomName(state, vote.otherKingdomId()));
			} else if (vote.subject() == Vote.Subject.PEACE) {
				event = "vote_peace_" + suffix;
				words = List.of(otherKingdomName(state, vote.otherKingdomId()));
			} else {
				event = "vote_ruler_" + suffix;
				words = List.of();
			}
			for (Member member : Members.of(state, kingdom.id)) {
				kingdom.pendingNotices.add(new NewsNotice(member.player(), tick, event, words).text());
			}
		});
	}

	private static String otherKingdomName(CivWorldState state, int kingdomId) {
		return Kingdoms.byId(state, kingdomId).map(k -> k.name).orElse("#" + kingdomId);
	}
}
