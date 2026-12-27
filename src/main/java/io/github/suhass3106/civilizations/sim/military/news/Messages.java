package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.portal.NetherJourney;
import io.github.suhass3106.civilizations.sim.military.portal.Passage;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLinks;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.show.TownEvents;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class Messages {
	public static final double SEEN = 32;
	private static final double NEAR_VILLAGE = 48;
	private static final int SECOND_TRY_AFTER = 2;

	private Messages() {
	}

	public static Optional<Message> send(CivWorldState state, MilitaryCatalog catalog, int kingdomId, int battleId, Vec3d place,
			String event, List<String> words, long tick) {
		return Kingdoms.byId(state, kingdomId).filter(Kingdom::playerRuled).map(kingdom -> {
			Message message = leave(state, catalog, kingdom, battleId, place, event, words, tick, false);
			state.military.messages.add(message);
			return message;
		});
	}

	private static Message leave(CivWorldState state, MilitaryCatalog catalog, Kingdom kingdom, int battleId, Vec3d place,
			String event, List<String> words, long tick, boolean secondTry) {
		Optional<Village> village = villageAt(state, kingdom, place);
		March march = route(state, kingdom, place, capital(state, kingdom).orElse(place));
		double speed = catalog.era(kingdom.era).messengerSpeed();
		long travel = speed > 0 ? (long) Math.ceil(march.time() / speed) : 0;
		return new Message(state.military.newId(), kingdom.id, battleId, event, words, village.map(v -> Report.of(v, tick)),
			village.flatMap(v -> carrier(state, v)), march, tick, travel, false, secondTry);
	}

	private static March route(CivWorldState state, Kingdom kingdom, Vec3d from, Vec3d to) {
		return Passage.fastest(Passage.best(state, kingdom.id, PortalLinks.MESSENGERS, from, to), from, to,
			(start, end) -> Optional.of(NewsRoute.find(state, villageAt(state, kingdom, start), start, end))).orElseThrow();
	}

	static Optional<Village> villageAt(CivWorldState state, Kingdom kingdom, Vec3d place) {
		return state.villages.stream()
			.filter(village -> kingdom.villageIds.contains(village.id) && isAt(village, place))
			.min(Comparator.comparingDouble(village -> distance(village, place)));
	}

	static boolean isAt(Village village, Vec3d place) {
		return distance(village, place) <= reach(village);
	}

	private static double reach(Village village) {
		return village.buildRadius + NEAR_VILLAGE;
	}

	private static double distance(Village village, Vec3d place) {
		return NewsRoute.middle(village).subtract(place).horizontalLength();
	}

	private static Optional<SoldierId> carrier(CivWorldState state, Village village) {
		List<SoldierId> busy = state.military.messages.stream().flatMap(m -> m.carrier().stream()).toList();
		return village.citizens.stream()
			.filter(Citizen::civilianAdult)
			.map(citizen -> new SoldierId(village.id, citizen.id))
			.filter(id -> !busy.contains(id))
			.min(Comparator.comparing(id -> hasUrgentWork(village, id)));
	}

	private static boolean hasUrgentWork(Village village, SoldierId id) {
		return village.citizens.stream().anyMatch(citizen -> citizen.id == id.citizenId()
			&& (citizen.job == Job.BUILDER || citizen.job == Job.GUARD || citizen.railBuilder()));
	}

	public static Optional<Message> carriedBy(CivWorldState state, SoldierId citizen) {
		return state.military.messages.stream()
			.filter(message -> !message.lost() && message.carrier().filter(citizen::equals).isPresent())
			.findFirst();
	}

	public static boolean handOver(CivWorldState state, Message written, PlayerRef player, Vec3d place) {
		Optional<Kingdom> receiver = Kingdoms.byId(state, written.kingdomId()).filter(Kingdom::playerRuled);
		boolean accepted = receiver.filter(kingdom -> Members.isMember(state, kingdom.id, player)
			|| !isEnemy(state, kingdom, player) && villageAt(state, kingdom, place).isPresent()).isPresent();
		if (accepted) {
			state.military.messages.removeIf(message -> isSameNews(message, written));
			deliver(state, receiver.get(), written);
		}
		return accepted;
	}

	private static boolean isEnemy(CivWorldState state, Kingdom kingdom, PlayerRef player) {
		return Roles.kingdomOf(state, player)
			.filter(own -> Sides.relation(state, kingdom.id, own.id) == Relation.ENEMY).isPresent();
	}

	private static boolean isSameNews(Message message, Message written) {
		return message.id() == written.id() || message.secondTry() && message.kingdomId() == written.kingdomId()
			&& message.battleId() == written.battleId() && message.event().equals(written.event());
	}

	private static Optional<Vec3d> capital(CivWorldState state, Kingdom kingdom) {
		return Villages.byId(state, kingdom.capitalId).map(NewsRoute::middle);
	}

	public static void advance(CivWorldState state, MilitaryCatalog catalog, PlayerPlaces players, long tick, long ticks) {
		List<Message> left = new ArrayList<>();
		for (Message message : List.copyOf(state.military.messages)) {
			Kingdoms.byId(state, message.kingdomId()).filter(Kingdom::playerRuled)
				.flatMap(kingdom -> advance(state, catalog, players, kingdom, message, tick, ticks))
				.ifPresent(left::add);
		}
		state.military.messages.clear();
		state.military.messages.addAll(left);
	}

	private static Optional<Message> advance(CivWorldState state, MilitaryCatalog catalog, PlayerPlaces players,
			Kingdom kingdom, Message message, long tick, long ticks) {
		if (message.lost() || isDead(state, message)) {
			return afterALoss(state, catalog, kingdom, message, tick);
		}
		Message aimed = aim(state, players, kingdom, message);
		double speed = catalog.era(kingdom.era).messengerSpeed();
		Message moved = speed > 0 ? aimed.on(NetherJourney.walk(state, aimed.march(), speed * ticks).march()) : aimed;
		boolean onAWire = goesOnAWire(state, kingdom, aimed);
		if (onAWire) {
			villageAt(state, kingdom, aimed.place()).ifPresent(from -> telegram(state, from));
			villageAt(state, kingdom, aimed.march().end()).ifPresent(to -> telegram(state, to));
		}
		boolean arrived = speed <= 0 || moved.march().arrived() || onAWire || !moved.march().inTheNether()
			&& readers(state, players, kingdom).anyMatch(reader -> reader.subtract(moved.place()).horizontalLength() <= SEEN);
		if (!arrived) {
			return Optional.of(moved);
		}
		deliver(state, kingdom, moved);
		return Optional.empty();
	}

	private static void telegram(CivWorldState state, Village village) {
		state.military.townEvents.happened(village.id, TownEvents.Kind.TELEGRAM);
	}

	private static boolean goesOnAWire(CivWorldState state, Kingdom kingdom, Message message) {
		return !message.march().inTheNether() && Telegraph.carries(state, villageAt(state, kingdom, message.place()),
			villageAt(state, kingdom, message.march().end()));
	}

	private static Optional<Message> afterALoss(CivWorldState state, MilitaryCatalog catalog, Kingdom kingdom,
			Message message, long tick) {
		if (message.secondTry()) {
			return Optional.empty();
		}
		if (tick - message.sentTick() < SECOND_TRY_AFTER * message.travelTicks()) {
			return Optional.of(message.asLost());
		}
		return Optional.of(leave(state, catalog, kingdom, message.battleId(), message.march().start(), message.event(), message.words(),
			tick, true));
	}

	private static boolean isDead(CivWorldState state, Message message) {
		return message.carrier().filter(id -> Villages.byId(state, id.villageId()).stream()
			.flatMap(village -> village.citizens.stream())
			.noneMatch(citizen -> citizen.id == id.citizenId() && !citizen.dead)).isPresent();
	}

	private static Message aim(CivWorldState state, PlayerPlaces players, Kingdom kingdom, Message message) {
		if (message.march().inTheNether()) {
			return message;
		}
		Vec3d now = message.place();
		Optional<Vec3d> target = readers(state, players, kingdom)
			.filter(reader -> villageAt(state, kingdom, reader).isPresent())
			.min(Comparator.comparingDouble(reader -> reader.subtract(now).horizontalLength()))
			.or(() -> capital(state, kingdom));
		return target.filter(place -> place.subtract(message.march().end()).horizontalLength() > SEEN)
			.map(place -> message.on(route(state, kingdom, now, place)))
			.orElse(message);
	}

	private static Stream<Vec3d> readers(CivWorldState state, PlayerPlaces players, Kingdom kingdom) {
		return Members.players(state, kingdom).stream().flatMap(player -> players.of(player).stream());
	}

	private static void deliver(CivWorldState state, Kingdom kingdom, Message message) {
		state.military.battles.stream().filter(battle -> battle.id == message.battleId())
			.forEach(battle -> battle.knownTo.add(kingdom.id));
		message.report().ifPresent(report -> state.military.reports.merge(report.villageId(), report,
			(old, latest) -> latest.tick() >= old.tick() ? latest : old));
		Members.tell(state, kingdom, message.sentTick(), message.event(), message.words());
	}
}
