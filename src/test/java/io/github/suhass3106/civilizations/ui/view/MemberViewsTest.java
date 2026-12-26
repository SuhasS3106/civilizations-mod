package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Votes;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.MemberRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.Position;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MemberViewsTest {
	private static final long DAY_MILLIS = 24L * 3600 * 1000;
	private static final PlayerRef ADA = new PlayerRef(new UUID(0, 1));
	private static final PlayerRef BEN = new PlayerRef(new UUID(0, 2));
	private static final PlayerRef CAL = new PlayerRef(new UUID(0, 3));
	private static final Map<PlayerRef, String> NAMES = Map.of(ADA, "Ada", BEN, "Ben", CAL, "Cal");

	private final CivWorldState state = new CivWorldState();
	private final Kingdom own = Kingdoms.create(state, "Arden", 1);
	private final Kingdom other = Kingdoms.create(state, "Brenn", 2);

	MemberViewsTest() {
		own.rulers.add(ADA);
		Roles.appoint(state, new Appointment(own.id, BEN, Role.MEMBER, Optional.empty()));
	}

	private MemberSheet sheet(PlayerRef reader) {
		return MemberViews.sheet(state, new MemberViews.Reader(reader, "medieval", NAMES::get, ADA::equals,
			Set.of(other.id), 10 * DAY_MILLIS)).orElseThrow();
	}

	private static MemberRow row(MemberSheet sheet, PlayerRef player) {
		return sheet.members().stream().filter(row -> row.id().equals(player.id())).findFirst().orElseThrow();
	}

	private Vote openWarVote() {
		return ((Votes.Opened) Votes.open(state, own.id, ADA, Vote.Subject.WAR, other.id, Optional.empty(), List.of(),
			0, 0)).vote();
	}

	@Test
	void memberSeesNoButtonsOfTheRuler() {
		MemberSheet sheet = sheet(BEN);
		assertFalse(sheet.mayInvite());
		assertFalse(sheet.maySetRights());
		sheet.members().forEach(row -> {
			assertFalse(sheet.mayChange(row));
			assertFalse(sheet.mayRemove(row));
		});
		assertTrue(sheet.mayPropose());
	}

	@Test
	void rulerChangesAllMembersExceptRulers() {
		MemberSheet sheet = sheet(ADA);
		assertTrue(sheet.mayChange(row(sheet, BEN)));
		assertTrue(sheet.mayRemove(row(sheet, BEN)));
		assertFalse(sheet.mayChange(row(sheet, ADA)));
		assertFalse(sheet.mayRemove(row(sheet, ADA)));
	}

	@Test
	void lostRightHidesItsButton() {
		Rights.set(state, own.id, ADA, Role.MEMBER, Right.INVITE, true);
		assertTrue(sheet(BEN).mayInvite());
		Rights.set(state, own.id, ADA, Role.MEMBER, Right.INVITE, false);
		assertFalse(sheet(BEN).mayInvite());
	}

	@Test
	void voteScreenShowsTheResultAfterMyVote() {
		Vote vote = openWarVote();
		MemberSheet.VoteRow before = sheet(BEN).votes().getFirst();
		assertTrue(before.waitsForMe());
		assertEquals("Brenn", before.about());
		assertEquals(24, before.hoursLeft());
		Votes.cast(state, vote.id(), BEN, Ballot.NO);
		MemberSheet.VoteRow after = sheet(BEN).votes().getFirst();
		assertEquals(Optional.of(Ballot.NO), after.mine());
		assertEquals(1, after.yes());
		assertEquals(1, after.no());
	}

	@Test
	void voteOfAFormerMemberDoesNotCount() {
		Vote vote = openWarVote();
		Votes.cast(state, vote.id(), BEN, Ballot.NO);
		Members.leave(state, own.id, BEN);
		assertEquals(0, sheet(ADA).votes().getFirst().no());
	}

	@Test
	void positionsGoAroundThroughEachArmy() {
		state.military.armies.add(new Army(7, own.id, "First"));
		assertEquals(Position.GENERAL, sheet(ADA).nextPosition(row(sheet(ADA), BEN)));
		Roles.appoint(state, new Appointment(own.id, BEN, Role.GENERAL, Optional.empty()));
		assertEquals(Position.captain(7), sheet(ADA).nextPosition(row(sheet(ADA), BEN)));
		Roles.appoint(state, new Appointment(own.id, BEN, Role.CAPTAIN, Optional.of(7)));
		assertEquals("First", sheet(ADA).armyOf(row(sheet(ADA), BEN)).orElseThrow().name());
		assertEquals(Position.MEMBER, sheet(ADA).nextPosition(row(sheet(ADA), BEN)));
	}

	@Test
	void memberWithoutAConnectionShowsTheDaysAway() {
		own.memberLastSeen.put(BEN, 7 * DAY_MILLIS);
		assertTrue(row(sheet(ADA), ADA).online());
		assertFalse(row(sheet(ADA), BEN).online());
		assertEquals(3, row(sheet(ADA), BEN).daysAway());
	}

	@Test
	void onlyMemberDecidesAlone() {
		Members.leave(state, own.id, BEN);
		MemberSheet sheet = sheet(ADA);
		assertTrue(sheet.rulerDecides());
		assertTrue(sheet.mayPropose());
		assertFalse(sheet.mayLeave());
	}

	@Test
	void unknownKingdomIsNotShown() {
		Kingdoms.create(state, "Corin", 3);
		assertEquals(List.of("Brenn"), sheet(ADA).foreign().stream().map(MemberSheet.ForeignRow::name).toList());
	}

	@Test
	void onlyAPlayerWithoutAKingdomSeesInvitations() {
		Members.invite(state, own.id, ADA, CAL, 0);
		assertEquals(List.of(new MemberViews.Invitation(own.id, "Arden")), MemberViews.invitations(state, CAL));
		assertEquals(List.of(), MemberViews.invitations(state, BEN));
		state.lastTick = Members.INVITATION_TICKS + 1;
		assertEquals(List.of(), MemberViews.invitations(state, CAL));
	}
}
