package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.ui.view.MemberSheet.VoteRow;
import io.github.suhass3106.civilizations.ui.view.MemberViews.Invitation;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class MemberNews {
	private MemberNews() {
	}

	public static List<VoteRow> newVotes(Optional<MemberSheet> before, Optional<MemberSheet> after) {
		Set<Integer> known = votes(before).stream().map(VoteRow::id).collect(Collectors.toSet());
		return votes(after).stream().filter(vote -> vote.waitsForMe() && !known.contains(vote.id())).toList();
	}

	private static List<VoteRow> votes(Optional<MemberSheet> sheet) {
		return sheet.map(MemberSheet::votes).orElse(List.of());
	}

	public static List<Invitation> newInvitations(List<Invitation> before, List<Invitation> after) {
		return after.stream().filter(invitation -> !before.contains(invitation)).toList();
	}
}
