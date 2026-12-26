package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Member;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Role;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class MemberViews {
	public record MemberRow(PlayerRef player, Role role, long lastSeenMillis) {
	}

	public record VoteRow(int id, Vote.Subject subject, int otherKingdomId, long ticksLeft, int yes, int no,
			Optional<Ballot> myBallot) {
	}

	public record MembersPart(List<MemberRow> members, List<VoteRow> votes, Set<Right> myRights) {
	}

	private MemberViews() {
	}

	public static MembersPart of(CivWorldState state, Kingdom kingdom, PlayerRef player, long tick) {
		List<MemberRow> members = Members.of(state, kingdom.id).stream()
			.map((Member m) -> new MemberRow(m.player(), m.role(), m.lastSeenMillis()))
			.toList();
		List<VoteRow> votes = state.military.records.votes.stream()
			.filter(v -> v.kingdomId() == kingdom.id)
			.map(v -> {
				int yes = (int) v.ballots().values().stream().filter(b -> b == Ballot.YES).count();
				int no = (int) v.ballots().values().stream().filter(b -> b == Ballot.NO).count();
				return new VoteRow(v.id(), v.subject(), v.otherKingdomId(), Math.max(0L, v.endsAt() - tick),
					yes, no, Optional.ofNullable(v.ballots().get(player)));
			})
			.toList();
		Set<Right> myRights = java.util.EnumSet.noneOf(Right.class);
		for (Right r : Right.values()) {
			if (Rights.has(state, kingdom.id, player, r)) {
				myRights.add(r);
			}
		}
		return new MembersPart(members, votes, Set.copyOf(myRights));
	}
}
