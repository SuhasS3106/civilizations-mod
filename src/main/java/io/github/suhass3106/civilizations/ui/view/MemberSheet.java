package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record MemberSheet(int kingdomId, String kingdomName, String era, UUID me, Role myRole, Set<Right> myRights,
		boolean rulerDecides, List<MemberRow> members, List<VoteRow> votes, Map<Role, Set<Right>> roleRights,
		List<ArmyRow> armies, List<ForeignRow> foreign, List<CraftRow> crafts) {
	public record MemberRow(UUID id, String name, Position position, boolean online, int daysAway) {
	}

	public record Position(Role role, Optional<Integer> armyId) {
		public static final Position MEMBER = new Position(Role.MEMBER, Optional.empty());
		public static final Position GENERAL = new Position(Role.GENERAL, Optional.empty());

		public static Position captain(int armyId) {
			return new Position(Role.CAPTAIN, Optional.of(armyId));
		}
	}

	public record VoteRow(int id, Vote.Subject subject, String about, int hoursLeft, int yes, int no,
			Optional<Ballot> mine) {
		public boolean waitsForMe() {
			return mine.isEmpty();
		}
	}

	public record ArmyRow(int id, String name) {
	}

	public record ForeignRow(int kingdomId, String name, boolean atWar) {
	}

	public record CraftRow(int id, String unitId, boolean inReserve, Optional<String> refusal) {
	}

	public boolean mayChange(CraftRow row) {
		return myRights.contains(Right.RECRUIT) && (row.inReserve() || row.refusal().isEmpty());
	}

	public boolean maySetRoles() {
		return myRole == Role.RULER;
	}

	public boolean mayChange(MemberRow row) {
		return maySetRoles() && row.position().role() != Role.RULER;
	}

	public boolean mayRemove(MemberRow row) {
		return myRights.contains(Right.ROLES) && !row.id().equals(me) && row.position().role() != Role.RULER;
	}

	public boolean mayInvite() {
		return myRights.contains(Right.INVITE);
	}

	public boolean maySetRights() {
		return myRights.contains(Right.ROLES);
	}

	public boolean mayLeave() {
		return members.size() > 1;
	}

	public boolean mayPropose() {
		return !rulerDecides || myRole == Role.RULER;
	}

	public boolean mayProposeRuler(MemberRow row) {
		return !rulerDecides && row.position().role() != Role.RULER;
	}

	public Position nextPosition(MemberRow row) {
		List<Position> positions = new ArrayList<>(List.of(Position.MEMBER, Position.GENERAL));
		armies.forEach(army -> positions.add(Position.captain(army.id())));
		return positions.get((positions.indexOf(row.position()) + 1) % positions.size());
	}

	public Optional<ArmyRow> armyOf(MemberRow row) {
		return row.position().armyId().flatMap(id -> armies.stream().filter(army -> army.id() == id).findFirst());
	}

	public Set<Right> rightsOf(Role role) {
		return roleRights.getOrDefault(role, Set.of());
	}

	public static boolean isFixed(Role role, Right right) {
		return role == Role.RULER && (right == Right.ROLES || right == Right.INVITE);
	}
}
