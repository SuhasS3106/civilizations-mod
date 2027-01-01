package io.github.suhass3106.civilizations.persist;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.CraftOrder;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Demand;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.HallClock;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Holding;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Mood;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Prisoner;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Raid;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.RaidCount;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Removal;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Siege;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Tribute;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Truce;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.WeaponLimit;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Stalemate;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Wreck;
import io.github.suhass3106.civilizations.sim.military.siege.Minefield;
import io.github.suhass3106.civilizations.sim.military.siege.SiegeDamage;
import java.util.List;
import java.util.Optional;
import java.util.Map;

final class WarCodecs {
	private static final Codec<HallClock> CLOCK = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(HallClock::villageId),
		Codec.INT.fieldOf("holder").forGetter(HallClock::holderId),
		Codec.LONG.fieldOf("ticks").forGetter(HallClock::ticks)
	).apply(i, HallClock::new));

	private static final Codec<Truce> TRUCE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("first").forGetter(Truce::first),
		Codec.INT.fieldOf("second").forGetter(Truce::second),
		Codec.LONG.fieldOf("end_day").forGetter(Truce::endDay)
	).apply(i, Truce::new));

	private static final Codec<Tribute> TRIBUTE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("giver").forGetter(Tribute::giver),
		Codec.INT.fieldOf("receiver").forGetter(Tribute::receiver),
		Codec.STRING.fieldOf("good").forGetter(Tribute::good),
		Codec.LONG.fieldOf("amount").forGetter(Tribute::amount),
		Codec.LONG.fieldOf("last_day").forGetter(Tribute::lastDay),
		Codec.LONG.optionalFieldOf("missed_day", Tribute.PAID).forGetter(Tribute::missedDay)
	).apply(i, Tribute::new));

	private static final Codec<PeaceOffer.Term> TERM = RecordCodecBuilder.create(i -> i.group(
		Limits.oneOf(PeaceOffer.Kind.class).fieldOf("kind").forGetter(PeaceOffer.Term::kind),
		Codec.INT.optionalFieldOf("village", 0).forGetter(PeaceOffer.Term::villageId),
		Codec.STRING.optionalFieldOf("good", "").forGetter(PeaceOffer.Term::good),
		Codec.LONG.optionalFieldOf("amount", 0L).forGetter(PeaceOffer.Term::amount),
		Codec.INT.optionalFieldOf("days", 0).forGetter(PeaceOffer.Term::days)
	).apply(i, PeaceOffer.Term::new));

	private static final Codec<PeaceOffer> OFFER = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("war").forGetter(PeaceOffer::warId),
		Codec.INT.fieldOf("from").forGetter(PeaceOffer::from),
		Codec.INT.fieldOf("to").forGetter(PeaceOffer::to),
		Codec.INT.fieldOf("giver").forGetter(PeaceOffer::giver),
		TERM.listOf().optionalFieldOf("terms", List.of()).forGetter(PeaceOffer::terms)
	).apply(i, PeaceOffer::new));

	private static final Codec<Holding> HOLDING = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(Holding::villageId),
		Codec.INT.fieldOf("former").forGetter(Holding::formerId),
		Codec.INT.fieldOf("holder").forGetter(Holding::holderId),
		Codec.INT.optionalFieldOf("restless_days", 0).forGetter(Holding::restlessDays)
	).apply(i, Holding::new));

	private static final Codec<Demand> DEMAND = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("from").forGetter(Demand::from),
		Codec.INT.fieldOf("to").forGetter(Demand::to),
		Codec.STRING.fieldOf("good").forGetter(Demand::good),
		Codec.LONG.fieldOf("amount").forGetter(Demand::amount),
		Codec.LONG.fieldOf("last_day").forGetter(Demand::lastDay)
	).apply(i, Demand::new));

	private static final Codec<Removal> REMOVAL = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("from").forGetter(Removal::from),
		Codec.INT.fieldOf("to").forGetter(Removal::to),
		Codec.INT.fieldOf("village").forGetter(Removal::villageId),
		Codec.LONG.fieldOf("last_day").forGetter(Removal::lastDay)
	).apply(i, Removal::new));

	private static final Codec<Raid> RAID = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("army").forGetter(Raid::armyId),
		Codec.INT.fieldOf("from").forGetter(Raid::from),
		Codec.INT.fieldOf("to").forGetter(Raid::to),
		Codec.INT.fieldOf("village").forGetter(Raid::villageId),
		Codec.STRING.fieldOf("good").forGetter(Raid::good),
		Codec.LONG.optionalFieldOf("loot", 0L).forGetter(Raid::loot),
		Codec.BOOL.optionalFieldOf("goes_home", false).forGetter(Raid::goesHome)
	).apply(i, Raid::new));

	private static final Codec<RaidCount> RAID_COUNT = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("from").forGetter(RaidCount::from),
		Codec.INT.fieldOf("to").forGetter(RaidCount::to),
		Codec.INT.fieldOf("count").forGetter(RaidCount::count)
	).apply(i, RaidCount::new));

	private static final Codec<Prisoner> PRISONER = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(Prisoner::villageId),
		Codec.INT.fieldOf("citizen").forGetter(Prisoner::citizenId),
		Codec.INT.fieldOf("war").forGetter(Prisoner::warId),
		Codec.INT.fieldOf("holder").forGetter(Prisoner::holderId)
	).apply(i, Prisoner::new));

	private static final Codec<WeaponLimit> WEAPON_LIMIT = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(WeaponLimit::kingdomId),
		Codec.LONG.fieldOf("end_day").forGetter(WeaponLimit::endDay)
	).apply(i, WeaponLimit::new));

	private static final Codec<Mood> MOOD = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(Mood::kingdomId),
		Codec.STRING.fieldOf("event").forGetter(Mood::event),
		Codec.DOUBLE.fieldOf("amount").forGetter(Mood::amount)
	).apply(i, Mood::new));

	private static final Codec<Siege> SIEGE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(Siege::villageId),
		Codec.INT.fieldOf("besieger").forGetter(Siege::besiegerId),
		Codec.INT.fieldOf("days").forGetter(Siege::days),
		Codec.INT.fieldOf("lasts_days").forGetter(Siege::lastsDays)
	).apply(i, Siege::new));

	private static final Codec<Map.Entry<Integer, Long>> CAPTURE_DAY = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(Map.Entry::getKey),
		Codec.LONG.fieldOf("day").forGetter(Map.Entry::getValue)
	).apply(i, Map::entry));

	private static final Codec<CraftOrder> CRAFT_ORDER = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(CraftOrder::id),
		Codec.INT.fieldOf("village").forGetter(CraftOrder::villageId),
		Codec.INT.fieldOf("building").forGetter(CraftOrder::buildingId),
		Codec.STRING.fieldOf("unit").forGetter(CraftOrder::unitId),
		Codec.INT.fieldOf("labour_left").forGetter(CraftOrder::labourLeft)
	).apply(i, CraftOrder::new));

	private static final Codec<Minefield> MINEFIELD = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Minefield::id),
		Codec.INT.fieldOf("kingdom").forGetter(Minefield::kingdomId),
		Codec.STRING.fieldOf("weapon").forGetter(Minefield::weaponId),
		RailCodecs.VEC3D.fieldOf("middle").forGetter(Minefield::middle),
		Codec.DOUBLE.fieldOf("radius").forGetter(Minefield::radius),
		Codec.INT.fieldOf("mines").forGetter(Minefield::mines)
	).apply(i, Minefield::new));

	private static final Codec<Stalemate> STALEMATE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("first").forGetter(Stalemate::firstArmyId),
		Codec.INT.fieldOf("second").forGetter(Stalemate::secondArmyId),
		Codec.LONG.fieldOf("until").forGetter(Stalemate::untilTick)
	).apply(i, Stalemate::new));

	private static final Codec<Wreck> WRECK = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Wreck::id),
		Codec.STRING.fieldOf("type").forGetter(Wreck::typeId),
		RailCodecs.VEC3D.fieldOf("position").forGetter(Wreck::position),
		Codec.DOUBLE.optionalFieldOf("yaw", 0.0).forGetter(Wreck::yaw),
		Codec.LONG.optionalFieldOf("metal", 0L).forGetter(Wreck::metal),
		Codec.LONG.optionalFieldOf("expires_tick", 0L).forGetter(Wreck::expiresTick)
	).apply(i, Wreck::new));

	private static final Codec<Pair<PlayerRef, Ballot>> BALLOT_ENTRY = RecordCodecBuilder.create(i -> i.group(
		StateCodecs.PLAYER.fieldOf("player").forGetter(Pair::getFirst),
		StateCodecs.enumCodec(Ballot.class).fieldOf("ballot").forGetter(Pair::getSecond)
	).apply(i, Pair::of));

	private static final Codec<WarRecords.SavedReport> SAVED_REPORT = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(WarRecords.SavedReport::id),
		Codec.INT.fieldOf("kingdom_id").forGetter(WarRecords.SavedReport::kingdomId),
		Codec.LONG.fieldOf("tick").forGetter(WarRecords.SavedReport::tick),
		Codec.STRING.fieldOf("reason").forGetter(WarRecords.SavedReport::reason),
		Codec.INT.fieldOf("winner_side").forGetter(WarRecords.SavedReport::winnerSide),
		Codec.INT.fieldOf("losses_a").forGetter(WarRecords.SavedReport::lossesA),
		Codec.INT.fieldOf("losses_b").forGetter(WarRecords.SavedReport::lossesB),
		Codec.STRING.optionalFieldOf("enemy", "").forGetter(WarRecords.SavedReport::enemy)
	).apply(i, WarRecords.SavedReport::new));

	private static final Codec<Vote> VOTE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Vote::id),
		Codec.INT.fieldOf("kingdom_id").forGetter(Vote::kingdomId),
		StateCodecs.enumCodec(Vote.Subject.class).fieldOf("subject").forGetter(Vote::subject),
		Codec.INT.optionalFieldOf("other_kingdom_id", 0).forGetter(Vote::otherKingdomId),
		StateCodecs.PLAYER.optionalFieldOf("candidate").forGetter(Vote::candidate),
		Codec.INT.optionalFieldOf("giver").forGetter(vote -> Optional.of(vote.giver())),
		TERM.listOf().optionalFieldOf("terms", List.of()).forGetter(Vote::terms),
		Codec.LONG.fieldOf("ends_at").forGetter(Vote::endsAt),
		BALLOT_ENTRY.listOf().optionalFieldOf("ballots", List.of()).forGetter(v -> v.ballots().entrySet().stream()
			.map(e -> Pair.of(e.getKey(), e.getValue())).toList())
	).apply(i, (id, kingdomId, subject, otherKingdomId, candidate, giver, terms, endsAt, ballots) -> {
		java.util.Map<PlayerRef, Ballot> map = new java.util.LinkedHashMap<>();
		ballots.forEach(pair -> map.put(pair.getFirst(), pair.getSecond()));
		return new Vote(id, kingdomId, subject, otherKingdomId, candidate, giver.orElse(kingdomId), terms, endsAt,
			map);
	}));

	static final Codec<WarRecords> RECORDS = RecordCodecBuilder.create(i -> i.group(
		CLOCK.listOf().optionalFieldOf("clocks", List.of()).forGetter(r -> List.copyOf(r.clocks.values())),
		TRUCE.listOf().optionalFieldOf("truces", List.of()).forGetter(r -> r.truces),
		TRIBUTE.listOf().optionalFieldOf("tributes", List.of()).forGetter(r -> r.tributes),
		OFFER.listOf().optionalFieldOf("offers", List.of()).forGetter(r -> r.offers),
		HOLDING.listOf().optionalFieldOf("holdings", List.of()).forGetter(r -> List.copyOf(r.holdings.values())),
		Codec.mapPair(
			DEMAND.listOf().optionalFieldOf("demands", List.of()),
			REMOVAL.listOf().optionalFieldOf("removals", List.of())).forGetter(r -> Pair.of(r.demands, r.removals)),
		RAID.listOf().optionalFieldOf("raids", List.of()).forGetter(r -> r.raids),
		RAID_COUNT.listOf().optionalFieldOf("raid_counts", List.of()).forGetter(r -> r.raidCounts),
		PRISONER.listOf().optionalFieldOf("prisoners", List.of()).forGetter(r -> r.prisoners),
		WEAPON_LIMIT.listOf().optionalFieldOf("weapon_limits", List.of()).forGetter(r -> r.weaponLimits),
		MOOD.listOf().optionalFieldOf("moods", List.of()).forGetter(r -> r.moods),
		SIEGE.listOf().optionalFieldOf("sieges", List.of()).forGetter(r -> List.copyOf(r.sieges.values())),
		CAPTURE_DAY.listOf().optionalFieldOf("capture_days", List.of())
			.forGetter(r -> List.copyOf(r.captureDays.entrySet())),
		CRAFT_ORDER.listOf().optionalFieldOf("craft_orders", List.of()).forGetter(r -> r.craftOrders),
		SiegeCodecs.DAMAGE.optionalFieldOf("siege_damage", new SiegeDamage()).forGetter(r -> r.siegeDamage),
		Codec.mapPair(
			Codec.mapPair(
				ArmyLifeCodecs.UPGRADE.listOf().optionalFieldOf("upgrades", List.of()),
				STALEMATE.listOf().optionalFieldOf("stalemates", List.of())),
			Codec.mapPair(
				Codec.mapPair(
					MINEFIELD.listOf().optionalFieldOf("minefields", List.of()),
					SAVED_REPORT.listOf().optionalFieldOf("saved_reports", List.of())),
				Codec.mapPair(
					WRECK.listOf().optionalFieldOf("wrecks", List.of()),
					VOTE.listOf().optionalFieldOf("votes", List.of()))))
			.forGetter(r -> Pair.of(Pair.of(r.upgrades, r.stalemates), Pair.of(Pair.of(r.minefields, r.savedReports), Pair.of(r.wrecks, r.votes))))
	).apply(i, (clocks, truces, tributes, offers, holdings, demands, raids, raidCounts, prisoners, limits, moods,
			sieges, captureDays, craftOrders, siegeDamage, extras) -> {
		WarRecords records = new WarRecords();
		clocks.forEach(clock -> records.clocks.put(clock.villageId(), clock));
		records.truces.addAll(truces);
		records.tributes.addAll(tributes);
		records.offers.addAll(offers);
		holdings.forEach(holding -> records.holdings.put(holding.villageId(), holding));
		records.demands.addAll(demands.getFirst());
		records.removals.addAll(demands.getSecond());
		records.raids.addAll(raids);
		records.raidCounts.addAll(raidCounts);
		records.prisoners.addAll(prisoners);
		records.weaponLimits.addAll(limits);
		records.moods.addAll(moods);
		sieges.forEach(siege -> records.sieges.put(siege.villageId(), siege));
		captureDays.forEach(entry -> records.captureDays.put(entry.getKey(), entry.getValue()));
		records.craftOrders.addAll(craftOrders);
		records.siegeDamage = siegeDamage.copy();
		records.upgrades.addAll(extras.getFirst().getFirst());
		records.stalemates.addAll(extras.getFirst().getSecond());
		records.minefields.addAll(extras.getSecond().getFirst().getFirst());
		records.savedReports.addAll(extras.getSecond().getFirst().getSecond());
		records.wrecks.addAll(extras.getSecond().getSecond().getFirst());
		records.votes.addAll(extras.getSecond().getSecond().getSecond());
		return records;
	}));

	private WarCodecs() {
	}
}
