package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.network.MemberPayloads.CastVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.ProposeVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetPosition;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetReserve;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetRight;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.Position;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MemberActionsTest {
	private static final PlayerRef ADA = new PlayerRef(new UUID(0, 1));
	private static final PlayerRef BEN = new PlayerRef(new UUID(0, 2));
	private static final PlayerRef CAL = new PlayerRef(new UUID(0, 3));

	private final CivWorldState state = new CivWorldState();
	private final Kingdom own = kingdom("Arden", 1);
	private final Kingdom other = kingdom("Brenn", 2);

	MemberActionsTest() {
		own.rulers.add(ADA);
	}

	private Kingdom kingdom(String name, int villageId) {
		Kingdom kingdom = Kingdoms.create(state, name, villageId);
		Village capital = new Village(villageId, name, new Pos(1000 * villageId, 64, 0), villageId);
		capital.siteKey = "s:" + villageId;
		state.villages.add(capital);
		Kingdoms.addVillage(state, kingdom, capital);
		kingdom.capitalId = villageId;
		return kingdom;
	}

	private MemberActions as(PlayerRef player) {
		return new MemberActions(state, player, ref -> "player", 0);
	}

	private void appoint(PlayerRef player, Role role) {
		Roles.appoint(state, new Appointment(own.id, player, role, Optional.empty()));
	}

	private Role role(PlayerRef player) {
		return Roles.of(state, own.id, player);
	}

	private void meet() {
		state.explored.put(ADA, new HashSet<>(Set.of("s:2")));
	}

	@Test
	void invitedPlayerJoinsAsAMember() {
		assertFalse(as(CAL).join(own.id).ok());
		assertTrue(as(ADA).invite(CAL).ok());
		assertTrue(as(CAL).join(own.id).ok());
		assertEquals(Role.MEMBER, role(CAL));
	}

	@Test
	void memberCannotUseTheActionsOfTheRuler() {
		appoint(BEN, Role.MEMBER);
		appoint(CAL, Role.MEMBER);
		assertFalse(as(BEN).invite(new PlayerRef(new UUID(0, 4))).ok());
		assertFalse(as(BEN).remove(CAL).ok());
		assertFalse(as(BEN).setPosition(new SetPosition(CAL.id(), Position.GENERAL)).ok());
		assertFalse(as(BEN).setPosition(new SetPosition(BEN.id(), Position.GENERAL)).ok());
		assertFalse(as(BEN).setRight(new SetRight(Role.MEMBER, Right.TAXES, true)).ok());
		assertEquals(Role.MEMBER, role(CAL));
		assertFalse(Rights.has(state, own.id, BEN, Right.TAXES));
	}

	@Test
	void rulerMakesACaptainOfAnOwnArmyOnly() {
		appoint(BEN, Role.MEMBER);
		state.military.armies.add(new Army(7, own.id, "First"));
		state.military.armies.add(new Army(8, other.id, "Enemy"));
		assertFalse(as(ADA).setPosition(new SetPosition(BEN.id(), Position.captain(8))).ok());
		assertTrue(as(ADA).setPosition(new SetPosition(BEN.id(), Position.captain(7))).ok());
		assertEquals(Role.CAPTAIN, role(BEN));
	}

	@Test
	void positionIsForMembersAndNeverTheCrown() {
		assertFalse(as(ADA).setPosition(new SetPosition(CAL.id(), Position.GENERAL)).ok());
		appoint(BEN, Role.MEMBER);
		assertFalse(as(ADA).setPosition(new SetPosition(BEN.id(), new Position(Role.RULER, Optional.empty()))).ok());
		assertFalse(as(ADA).setPosition(new SetPosition(BEN.id(), new Position(Role.CAPTAIN, Optional.empty()))).ok());
		assertEquals(Role.MEMBER, role(BEN));
	}

	private Craft craft(int id, Kingdom owner) {
		Craft craft = new Craft(id, "Ram", "civilizations:ram", owner.id, CraftMotion.at(Vec3d.ZERO, 0));
		state.military.crafts.add(craft);
		return craft;
	}

	@Test
	void rulerPutsAnOwnCraftIntoReserveAndWakesIt() {
		Craft craft = craft(5, own);
		assertTrue(as(ADA).setReserve(new SetReserve(5, true)).ok());
		assertTrue(craft.care.inReserve());
		assertEquals("civilizations.reserve.refused.in_reserve",
			as(ADA).setReserve(new SetReserve(5, true)).messageKey());
		assertTrue(as(ADA).setReserve(new SetReserve(5, false)).ok());
		assertFalse(craft.care.inReserve());
	}

	@Test
	void reserveIsForOwnCraftsAndNeedsTheRight() {
		craft(5, other);
		Craft craft = craft(6, own);
		appoint(BEN, Role.MEMBER);
		assertFalse(as(ADA).setReserve(new SetReserve(5, true)).ok());
		assertEquals("civilizations.reserve.refused.no_right",
			as(BEN).setReserve(new SetReserve(6, true)).messageKey());
		assertFalse(craft.care.inReserve());
	}

	@Test
	void onlyMemberDoesNotLeave() {
		assertFalse(as(ADA).leave().ok());
		appoint(BEN, Role.GENERAL);
		assertTrue(as(ADA).leave().ok());
		assertEquals(Role.RULER, role(BEN));
	}

	@Test
	void voteNeedsAKingdomThatAMemberKnows() {
		assertFalse(as(ADA).propose(ProposeVote.about(Vote.Subject.WAR, other.id)).ok());
		assertFalse(as(ADA).propose(ProposeVote.about(Vote.Subject.WAR, own.id)).ok());
		meet();
		assertTrue(as(ADA).propose(ProposeVote.about(Vote.Subject.WAR, other.id)).ok());
		assertTrue(Wars.atWar(state, own.id, other.id));
	}

	@Test
	void councilDecidesWithBallots() {
		appoint(BEN, Role.MEMBER);
		meet();
		assertTrue(as(BEN).propose(ProposeVote.about(Vote.Subject.WAR, other.id)).ok());
		assertFalse(Wars.atWar(state, own.id, other.id));
		int vote = state.military.records.votes.getFirst().id();
		assertTrue(as(ADA).cast(new CastVote(vote, Ballot.YES)).ok());
		assertFalse(as(CAL).cast(new CastVote(vote, Ballot.NO)).ok());
	}

	@Test
	void onlyAMemberCanBecomeTheRuler() {
		appoint(BEN, Role.MEMBER);
		assertFalse(as(BEN).propose(ProposeVote.ruler(CAL.id())).ok());
		assertFalse(as(BEN).propose(ProposeVote.ruler(ADA.id())).ok());
		assertTrue(as(BEN).propose(ProposeVote.ruler(BEN.id())).ok());
	}

	@Test
	void refusedPeaceIsReported() {
		Wars.declare(state, own, other, "test", 0);
		other.rulers.add(CAL);
		assertEquals("civilizations.vote.peace_offered",
			as(ADA).propose(ProposeVote.about(Vote.Subject.PEACE, other.id)).messageKey());
	}
}
