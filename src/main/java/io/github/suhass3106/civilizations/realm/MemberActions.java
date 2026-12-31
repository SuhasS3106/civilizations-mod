package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.MemberPayloads.CastVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.ProposeVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetPosition;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetReserve;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetRight;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Votes;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftReserve;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.Position;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

public record MemberActions(CivWorldState state, PlayerRef actor, Function<PlayerRef, String> names, long nowMillis) {
	private static final String TEXT = "civilizations.member.";
	private static final String VOTE = "civilizations.vote.";
	private static final String RESERVE = "civilizations.reserve.refused.";

	private static ActionResult done(String key, String... args) {
		return new ActionResult(true, key, List.of(args));
	}

	private ActionResult inKingdom(Function<Kingdom, ActionResult> action) {
		return Roles.kingdomOf(state, actor).map(action).orElseGet(() -> BuildActions.fail(TEXT + "no_kingdom"));
	}

	public ActionResult invite(PlayerRef target) {
		return inKingdom(kingdom -> Members.invite(state, kingdom.id, actor, target, state.lastTick)
			? done(TEXT + "invited", names.apply(target))
			: BuildActions.fail(TEXT + "invite_refused", names.apply(target)));
	}

	public ActionResult join(int kingdomId) {
		if (!Members.accept(state, kingdomId, actor, state.lastTick, nowMillis)) {
			return BuildActions.fail(TEXT + "join_refused");
		}
		return inKingdom(kingdom -> done(TEXT + "joined", kingdom.name));
	}

	public ActionResult leave() {
		return inKingdom(kingdom -> Members.of(state, kingdom.id).size() > 1
				&& Members.leave(state, kingdom.id, actor)
			? done(TEXT + "left", kingdom.name) : BuildActions.fail(TEXT + "leave_refused"));
	}

	public ActionResult remove(PlayerRef target) {
		return inKingdom(kingdom -> Members.remove(state, kingdom.id, actor, target)
			? done(TEXT + "removed", names.apply(target)) : BuildActions.fail(TEXT + "remove_refused"));
	}

	public ActionResult setPosition(SetPosition request) {
		return inKingdom(kingdom -> {
			PlayerRef target = new PlayerRef(request.player());
			Position position = request.position();
			if (!isGiven(position) || !Members.isMember(state, kingdom.id, target)) {
				return BuildActions.fail(TEXT + "remove_refused");
			}
			return Roles.refusal(state, kingdom.id, actor, target, position.armyId())
				.map(reason -> BuildActions.fail("civilizations.role.refused." + reason))
				.orElseGet(() -> appoint(kingdom, target, position));
		});
	}

	private static boolean isGiven(Position position) {
		return switch (position.role()) {
			case MEMBER, GENERAL -> position.armyId().isEmpty();
			case CAPTAIN -> position.armyId().isPresent();
			case RULER, NONE -> false;
		};
	}

	private ActionResult appoint(Kingdom kingdom, PlayerRef target, Position position) {
		Roles.appoint(state, new Appointment(kingdom.id, target, position.role(), position.armyId()));
		return done("civilizations.role.given." + position.role().name().toLowerCase(Locale.ROOT),
			names.apply(target), kingdom.name, position.armyId().map(String::valueOf).orElse(""));
	}

	public ActionResult setRight(SetRight request) {
		return inKingdom(kingdom -> Rights.set(state, kingdom.id, actor, request.role(), request.right(),
				request.allowed())
			? done("civilizations.message.done") : BuildActions.fail(TEXT + "right_refused"));
	}

	public ActionResult setReserve(SetReserve request) {
		return inKingdom(kingdom -> {
			Optional<Craft> craft = Crew.craft(state, request.craftId()).filter(found -> found.kingdomId == kingdom.id);
			if (craft.isEmpty()) {
				return BuildActions.fail("civilizations.command.no_craft", String.valueOf(request.craftId()));
			}
			if (!Rights.has(state, kingdom.id, actor, Right.RECRUIT)) {
				return BuildActions.fail(RESERVE + "no_right");
			}
			return request.inReserve() ? putIntoReserve(craft.get()) : wake(craft.get());
		});
	}

	private ActionResult putIntoReserve(Craft craft) {
		Optional<String> refusal = CraftReserve.refusal(state, craft);
		if (refusal.isPresent()) {
			return BuildActions.fail(RESERVE + refusal.get());
		}
		CraftReserve.put(state, craft);
		return done("civilizations.command.craft_in_reserve", ReadableIds.of(craft.typeId), String.valueOf(craft.id));
	}

	private static ActionResult wake(Craft craft) {
		return CraftReserve.wake(craft)
			? done("civilizations.command.craft_wakes", ReadableIds.of(craft.typeId), String.valueOf(craft.id))
			: BuildActions.fail(RESERVE + "not_in_reserve");
	}

	public ActionResult propose(ProposeVote request) {
		return inKingdom(kingdom -> {
			Optional<PlayerRef> candidate = request.candidate().map(PlayerRef::new);
			boolean possible = request.subject() == Vote.Subject.RULER
				? candidate.filter(player -> mayRule(kingdom, player)).isPresent()
				: candidate.isEmpty() && isKnown(kingdom, request.otherKingdomId());
			if (!possible) {
				return BuildActions.fail(VOTE + "refused.not_possible");
			}
			return answer(kingdom, request, Votes.open(state, kingdom.id, actor, request.subject(),
				request.otherKingdomId(), candidate, List.of(), state.lastTick, nowMillis));
		});
	}

	private boolean mayRule(Kingdom kingdom, PlayerRef player) {
		return Members.isMember(state, kingdom.id, player) && Roles.of(state, kingdom.id, player) != Role.RULER;
	}

	private boolean isKnown(Kingdom kingdom, int otherKingdomId) {
		return otherKingdomId != kingdom.id && Kingdoms.byId(state, otherKingdomId).isPresent()
			&& (Wars.atWar(state, kingdom.id, otherKingdomId)
				|| KingdomKnowledge.metKingdomIds(state, kingdom).contains(otherKingdomId));
	}

	private ActionResult answer(Kingdom kingdom, ProposeVote request, Votes.OpenResult result) {
		return switch (result) {
			case Votes.Refused refused -> BuildActions.fail(VOTE + "refused." + refused.reason());
			case Votes.Opened ignored -> done(VOTE + "opened");
			case Votes.DecidedImmediately ignored -> request.subject() == Vote.Subject.PEACE
				? peace(kingdom, request.otherKingdomId()) : done("civilizations.message.done");
		};
	}

	private ActionResult peace(Kingdom kingdom, int otherKingdomId) {
		if (!Wars.atWar(state, kingdom.id, otherKingdomId)) {
			return done(VOTE + "peace_made");
		}
		boolean waits = state.military.records.offers.stream()
			.anyMatch(offer -> offer.from() == kingdom.id && offer.to() == otherKingdomId);
		return waits ? done(VOTE + "peace_offered") : BuildActions.fail(VOTE + "peace_refused");
	}

	public ActionResult cast(CastVote request) {
		return inKingdom(kingdom -> Votes.cast(state, request.voteId(), actor, request.ballot())
			? done(VOTE + "cast") : BuildActions.fail(VOTE + "refused.closed"));
	}
}
