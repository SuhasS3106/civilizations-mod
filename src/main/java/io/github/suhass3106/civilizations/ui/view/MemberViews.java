package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Member;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftReserve;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.ArmyRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.CraftRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.ForeignRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.MemberRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.Position;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.VoteRow;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class MemberViews {
	private static final long TICKS_IN_AN_HOUR = 1000;
	private static final long MILLIS_IN_A_DAY = 24L * 3600 * 1000;
	private static final List<Role> ROLES = List.of(Role.RULER, Role.GENERAL, Role.CAPTAIN, Role.MEMBER);

	public record Reader(PlayerRef player, String era, Function<PlayerRef, String> names, Predicate<PlayerRef> online,
			Set<Integer> knownKingdoms, long nowMillis) {
	}

	public record Invitation(int kingdomId, String kingdomName) {
	}

	private MemberViews() {
	}

	public static Optional<MemberSheet> sheet(CivWorldState state, Reader reader) {
		return Roles.kingdomOf(state, reader.player()).map(kingdom -> sheet(state, kingdom, reader));
	}

	private static MemberSheet sheet(CivWorldState state, Kingdom kingdom, Reader reader) {
		List<Member> members = Members.of(state, kingdom.id);
		return new MemberSheet(kingdom.id, kingdom.name, reader.era(), reader.player().id(),
			Roles.of(state, kingdom.id, reader.player()), rights(state, kingdom, reader.player()),
			members.size() <= 1 || kingdom.rulerDecidesAlone,
			members.stream().map(member -> row(state, kingdom, member, reader)).toList(),
			state.military.records.votes.stream().filter(vote -> vote.kingdomId() == kingdom.id)
				.map(vote -> row(state, vote, reader)).toList(),
			roleRights(kingdom),
			state.military.armies.stream().filter(army -> army.kingdomId == kingdom.id && !army.garrison)
				.map(army -> new ArmyRow(army.id, army.name)).toList(),
			foreign(state, kingdom, reader), crafts(state, kingdom));
	}

	private static List<CraftRow> crafts(CivWorldState state, Kingdom kingdom) {
		return state.military.crafts.stream().filter(craft -> craft.kingdomId == kingdom.id)
			.sorted(Comparator.comparing((Craft craft) -> craft.typeId).thenComparingInt(craft -> craft.id))
			.map(craft -> new CraftRow(craft.id, craft.typeId, craft.care.inReserve(),
				CraftReserve.refusal(state, craft).filter(reason -> !reason.equals(CraftReserve.IN_RESERVE))))
			.toList();
	}

	private static Set<Right> rights(CivWorldState state, Kingdom kingdom, PlayerRef player) {
		return Stream.of(Right.values()).filter(right -> Rights.has(state, kingdom.id, player, right))
			.collect(Collectors.toUnmodifiableSet());
	}

	private static MemberRow row(CivWorldState state, Kingdom kingdom, Member member, Reader reader) {
		Optional<Integer> army = state.military.appointments.stream()
			.filter(a -> a.kingdomId() == kingdom.id && a.player().equals(member.player()))
			.findFirst().flatMap(Appointment::armyId);
		boolean online = reader.online().test(member.player());
		long away = online || member.lastSeenMillis() == 0 ? 0 : reader.nowMillis() - member.lastSeenMillis();
		return new MemberRow(member.player().id(), reader.names().apply(member.player()),
			new Position(member.role(), army), online, (int) Math.max(0, away / MILLIS_IN_A_DAY));
	}

	private static VoteRow row(CivWorldState state, Vote vote, Reader reader) {
		String about = vote.candidate().map(reader.names())
			.orElseGet(() -> Kingdoms.byId(state, vote.otherKingdomId()).map(k -> k.name).orElse(""));
		return new VoteRow(vote.id(), vote.subject(), about,
			(int) Math.max(0, Math.ceilDiv(vote.endsAt() - state.lastTick, TICKS_IN_AN_HOUR)),
			count(state, vote, Ballot.YES), count(state, vote, Ballot.NO),
			Optional.ofNullable(vote.ballots().get(reader.player())));
	}

	private static int count(CivWorldState state, Vote vote, Ballot ballot) {
		return (int) vote.ballots().entrySet().stream()
			.filter(entry -> entry.getValue() == ballot && Members.isMember(state, vote.kingdomId(), entry.getKey()))
			.count();
	}

	private static Map<Role, Set<Right>> roleRights(Kingdom kingdom) {
		Map<Role, Set<Right>> rights = new EnumMap<>(Role.class);
		ROLES.forEach(role -> rights.put(role, Set.copyOf(Rights.forRole(kingdom, role))));
		return rights;
	}

	private static List<ForeignRow> foreign(CivWorldState state, Kingdom own, Reader reader) {
		return state.kingdoms.stream()
			.filter(other -> other.id != own.id)
			.map(other -> new ForeignRow(other.id, other.name, Wars.atWar(state, own.id, other.id)))
			.filter(other -> other.atWar() || reader.knownKingdoms().contains(other.kingdomId()))
			.sorted(Comparator.comparing((ForeignRow row) -> !row.atWar()).thenComparing(ForeignRow::name))
			.toList();
	}

	public static List<Invitation> invitations(CivWorldState state, PlayerRef player) {
		if (Roles.kingdomOf(state, player).isPresent()) {
			return List.of();
		}
		return state.kingdoms.stream()
			.filter(kingdom -> kingdom.invitations.getOrDefault(player, Long.MIN_VALUE) >= state.lastTick)
			.map(kingdom -> new Invitation(kingdom.id, kingdom.name)).toList();
	}
}
