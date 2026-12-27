package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer.Term;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Tribute;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Truce;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.WeaponLimit;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class Peace {
	public static final int TRUCE_DAYS = 20;
	public static final int DAYS_TO_PAY = 3;
	public static final String MISSED_PAYMENT = "missed_payment";
	private static final String PAYMENT_OWED = "payment_owed";
	private static final String PAYMENT_MISSED = "payment_missed";
	private static final String WAR_FOR_OUR_DEBT = "war_for_our_debt";
	private static final String WAR_FOR_THEIR_DEBT = "war_for_their_debt";
	public static final int BROKEN_TRUST = -40;
	public static final String BROKEN = "broken_peace";
	public static final int WEAPON_LIMIT_DAYS = 30;
	public static final int WEAPON_LIMIT_POINTS = 15;
	private static final long DAY = Simulation.DAY_TICKS;
	private static final long CROWNS_FOR_A_POINT = 20;
	private static final int GOODS_FOR_A_POINT = 50;
	private static final long MOST_GOODS = 100_000;

	public enum Result {
		ACCEPTED,
		SENT,
		REFUSED,
		NO_WAR,
		ABOVE_THE_SCORE,
		NOT_POSSIBLE
	}

	private Peace() {
	}

	public static int cost(CivWorldState state, PeaceOffer offer) {
		return offer.terms().stream().mapToInt(term -> cost(state, offer.giver(), term)).sum();
	}

	private static int cost(CivWorldState state, int giver, Term term) {
		return switch (term.kind()) {
			case LAND -> Kingdoms.byId(state, giver).filter(k -> k.capitalId == term.villageId()).isPresent()
				? WarScore.CAPITAL : WarScore.SETTLEMENT;
			case CROWNS -> points(term.amount(), CROWNS_FOR_A_POINT);
			case GOODS -> points(term.amount() * term.days(), GOODS_FOR_A_POINT);
			case WEAPON_LIMIT -> WEAPON_LIMIT_POINTS;
		};
	}

	private static int points(long amount, long forOne) {
		return (int) Math.min(Integer.MAX_VALUE / 16, Math.ceilDiv(amount, forOne));
	}

	public static Result offer(CivWorldState state, PeaceOffer offer, long day) {
		Optional<War> war = war(state, offer);
		if (war.isEmpty()) {
			return Result.NO_WAR;
		}
		if (!possible(state, offer)) {
			return Result.NOT_POSSIBLE;
		}
		if (offer.giver() == offer.to() && cost(state, offer) > WarScore.of(war.get(), offer.from())) {
			return Result.ABOVE_THE_SCORE;
		}
		if (Kingdoms.byId(state, offer.to()).filter(Kingdom::playerRuled).isPresent()) {
			state.military.records.offers.removeIf(o -> o.from() == offer.from() && o.to() == offer.to());
			state.military.records.offers.add(offer);
			return Result.SENT;
		}
		return isFair(state, war.get(), offer) ? accept(state, offer, day) : Result.REFUSED;
	}

	static boolean isFair(CivWorldState state, War war, PeaceOffer offer) {
		int gain = offer.receiver() == offer.to() ? cost(state, offer) : -cost(state, offer);
		return gain >= WarScore.of(war, offer.to()) - WarScore.of(war, offer.from());
	}

	private static Optional<War> war(CivWorldState state, PeaceOffer offer) {
		return Wars.between(state, offer.from(), offer.to()).filter(war -> war.id == offer.warId());
	}

	private static boolean possible(CivWorldState state, PeaceOffer offer) {
		Optional<Kingdom> giver = Kingdoms.byId(state, offer.giver());
		if (giver.isEmpty() || offer.giver() != offer.from() && offer.giver() != offer.to()) {
			return false;
		}
		long land = offer.terms().stream().filter(t -> t.kind() == PeaceOffer.Kind.LAND).map(Term::villageId).distinct().count();
		return land < Occupation.towns(state, giver.get()).size()
			&& offer.terms().stream().allMatch(term -> possible(state, giver.get(), term));
	}

	private static boolean possible(CivWorldState state, Kingdom giver, Term term) {
		return switch (term.kind()) {
			case LAND -> Occupation.towns(state, giver).stream().anyMatch(v -> v.id == term.villageId());
			case CROWNS -> term.amount() > 0 && term.amount() <= crowns(state, giver);
			case GOODS -> term.amount() > 0 && term.amount() <= MOST_GOODS && term.days() > 0
				&& term.amount() <= Villages.byId(state, giver.capitalId).map(v -> v.stockpile.count(term.good())).orElse(0L);
			case WEAPON_LIMIT -> term.days() == WEAPON_LIMIT_DAYS;
		};
	}

	private static long crowns(CivWorldState state, Kingdom kingdom) {
		return Villages.byId(state, kingdom.capitalId).map(v -> v.treasury.balance()).orElse(0L)
			+ WarChest.balance(state, kingdom.id);
	}

	public static Result accept(CivWorldState state, PeaceOffer offer, long day) {
		Optional<War> war = war(state, offer);
		if (war.isEmpty()) {
			return Result.NO_WAR;
		}
		if (!possible(state, offer)) {
			return Result.NOT_POSSIBLE;
		}
		Kingdom giver = Kingdoms.byId(state, offer.giver()).orElseThrow();
		Kingdom receiver = Kingdoms.byId(state, offer.receiver()).orElseThrow();
		offer.terms().forEach(term -> fulfil(state, giver, receiver, term, day));
		for (int attacker : war.get().attackers) {
			for (int defender : war.get().defenders) {
				state.military.records.truces.removeIf(t -> t.between(attacker, defender));
				state.military.records.truces.add(new Truce(attacker, defender, day + TRUCE_DAYS));
			}
		}
		state.military.records.offers.removeIf(o -> o.warId() == offer.warId());
		WarMood.ended(state, war.get());
		Wars.end(state, offer.warId());
		return Result.ACCEPTED;
	}

	private static void fulfil(CivWorldState state, Kingdom giver, Kingdom receiver, Term term, long day) {
		switch (term.kind()) {
			case LAND -> Villages.byId(state, term.villageId())
				.ifPresent(village -> Occupation.moveTo(state, receiver, giver, village));
			case CROWNS -> pay(state, giver, receiver, term.amount());
			case GOODS -> state.military.records.tributes.add(new Tribute(giver.id, receiver.id, term.good(),
				term.amount(), day + term.days()));
			case WEAPON_LIMIT -> {
				state.military.records.weaponLimits.removeIf(limit -> limit.kingdomId() == giver.id);
				state.military.records.weaponLimits.add(new WeaponLimit(giver.id, day + term.days()));
			}
		}
	}

	public static boolean isLimited(CivWorldState state, int kingdomId) {
		return state.military.records.weaponLimits.stream()
			.anyMatch(limit -> limit.kingdomId() == kingdomId && state.lastTick / DAY < limit.endDay());
	}

	private static void pay(CivWorldState state, Kingdom giver, Kingdom receiver, long amount) {
		long fromChest = Math.min(amount, WarChest.balance(state, giver.id));
		WarChest.withdraw(state, giver.id, fromChest);
		long fromTreasury = Villages.byId(state, giver.capitalId)
			.map(v -> v.treasury.withdrawUpTo(amount - fromChest)).orElse(0L);
		Villages.byId(state, receiver.capitalId).ifPresent(v -> v.treasury.deposit(fromChest + fromTreasury));
	}

	public static boolean truce(CivWorldState state, int a, int b, long day) {
		return state.military.records.truces.stream().anyMatch(t -> t.between(a, b) && day < t.endDay());
	}

	public static void attack(CivWorldState state, Kingdom attacker, Kingdom defender, long day) {
		if (truce(state, attacker.id, defender.id, day)) {
			state.kingdoms.stream().filter(k -> k.id != attacker.id)
				.forEach(k -> Relations.event(k, attacker.id, BROKEN, BROKEN_TRUST));
		}
		state.military.records.truces.removeIf(t -> t.between(attacker.id, defender.id));
		state.military.records.tributes.removeIf(t -> t.giver() == attacker.id && t.receiver() == defender.id
			|| t.giver() == defender.id && t.receiver() == attacker.id);
	}

	public static void daily(CivWorldState state, long day) {
		WarRecords records = state.military.records;
		records.truces.removeIf(t -> day >= t.endDay() || gone(state, t.first()) || gone(state, t.second()));
		records.tributes.removeIf(t -> day > t.lastDay() && !t.isMissed() || gone(state, t.giver()) || gone(state, t.receiver()));
		records.weaponLimits.removeIf(limit -> day >= limit.endDay() || gone(state, limit.kingdomId()));
		records.offers.removeIf(o -> war(state, o).isEmpty());
		records.tributes.replaceAll(tribute -> collect(state, tribute, day));
		List.copyOf(records.tributes).stream()
			.filter(tribute -> tribute.isMissed() && day - tribute.missedDay() >= DAYS_TO_PAY)
			.forEach(tribute -> endForMissedPayment(state, tribute));
	}

	private static Tribute collect(CivWorldState state, Tribute tribute, long day) {
		if (send(state, tribute)) {
			return tribute.missedOn(Tribute.PAID);
		}
		if (tribute.isMissed()) {
			return tribute;
		}
		String amount = Long.toString(tribute.amount());
		String good = Raids.shortName(tribute.good());
		tell(state, tribute.giver(), tribute.receiver(), PAYMENT_OWED, amount, good, Integer.toString(DAYS_TO_PAY));
		tell(state, tribute.receiver(), tribute.giver(), PAYMENT_MISSED, amount, good, Integer.toString(DAYS_TO_PAY));
		return tribute.missedOn(day);
	}

	private static void endForMissedPayment(CivWorldState state, Tribute tribute) {
		if (Wars.atWar(state, tribute.giver(), tribute.receiver())) {
			state.military.records.tributes.remove(tribute);
			return;
		}
		Kingdom giver = Kingdoms.byId(state, tribute.giver()).orElseThrow();
		Kingdom receiver = Kingdoms.byId(state, tribute.receiver()).orElseThrow();
		Wars.declare(state, giver, receiver, MISSED_PAYMENT, state.lastTick);
		tell(state, giver.id, receiver.id, WAR_FOR_OUR_DEBT);
		tell(state, receiver.id, giver.id, WAR_FOR_THEIR_DEBT);
	}

	private static void tell(CivWorldState state, int readerId, int otherId, String event, String... words) {
		Kingdom reader = Kingdoms.byId(state, readerId).orElseThrow();
		String other = Kingdoms.byId(state, otherId).orElseThrow().name;
		Members.tell(state, reader, state.lastTick, event,
			Stream.concat(Stream.of(other), Stream.of(words)).toList());
	}

	private static boolean gone(CivWorldState state, int kingdomId) {
		return Kingdoms.byId(state, kingdomId).isEmpty();
	}

	private static boolean send(CivWorldState state, Tribute tribute) {
		Optional<Village> from = Kingdoms.byId(state, tribute.giver()).flatMap(k -> Villages.byId(state, k.capitalId));
		Optional<Village> to = Kingdoms.byId(state, tribute.receiver()).flatMap(k -> Villages.byId(state, k.capitalId));
		if (from.isEmpty() || to.isEmpty()) {
			return true;
		}
		long amount = Math.min(tribute.amount(), from.get().stockpile.count(tribute.good()));
		long overflow = to.get().stockpile.add(tribute.good(), amount);
		from.get().stockpile.remove(tribute.good(), amount - overflow);
		return amount == tribute.amount();
	}
}
