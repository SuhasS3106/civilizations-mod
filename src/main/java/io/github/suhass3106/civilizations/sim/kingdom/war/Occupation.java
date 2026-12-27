package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Revolt;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Holding;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class Occupation {
	public static final double APPROVAL = 20;
	public static final String CAPTURED = "settlement_captured";
	public static final String LOST = "settlement_lost";
	public static final String EXILED = "exiled";
	public static final String REBELLED = "settlement_rebelled";
	public static final String RETURNED = "settlement_returned";
	public static final double CALM_APPROVAL = 40;
	public static final int REBELLION_DAYS = 5;
	public static final int SLOW_DAYS = 5;
	public static final double SLOW_SHARE = 0.25;
	private static final long DAY = Simulation.DAY_TICKS;
	private static final int CITIZENS_FOR_A_SOLDIER = 15;
	private static final double GARRISON_MARGIN = 32;

	private Occupation() {
	}

	public static double factoryShare(CivWorldState state, Village village, long day) {
		Long captured = state.military.records.captureDays.get(village.id);
		if (captured == null) {
			return 1;
		}
		if (day - captured <= SLOW_DAYS) {
			return SLOW_SHARE;
		}
		if (village.approval.value() >= CALM_APPROVAL) {
			state.military.records.captureDays.remove(village.id);
			return 1;
		}
		return Math.max(SLOW_SHARE, village.approval.value() / CALM_APPROVAL);
	}

	public static List<Village> towns(CivWorldState state, Kingdom kingdom) {
		return kingdom.villageIds.stream()
			.flatMap(id -> Villages.byId(state, id).stream())
			.filter(village -> village.kind != VillageKind.OUTPOST)
			.toList();
	}

	public static void capture(CivWorldState state, TopicTree topics, Kingdom winner, Village village, long tick) {
		Kingdom loser = Kingdoms.of(state, village.id).orElseThrow();
		int points = loser.capitalId == village.id ? WarScore.CAPITAL : WarScore.SETTLEMENT;
		WarScore.add(state, winner.id, loser.id, points);
		Wars.between(state, winner.id, loser.id).ifPresent(war -> war.occupied.add(village.id));
		village.buildings.forEach(building ->
			Research.capture(state, topics, winner.id, loser.id, building.definitionId()));
		tell(winner, winner.rulers, CAPTURED, village.name, tick);
		tell(loser, loser.rulers, LOST, village.name, tick);
		village.approval.set(Math.min(village.approval.value(), APPROVAL));
		moveTo(state, winner, loser, village);
		state.military.records.holdings.put(village.id, new Holding(village.id, loser.id, winner.id, 0));
		state.military.records.captureDays.put(village.id, tick / DAY);
		if (towns(state, loser).isEmpty()) {
			conquer(state, winner, loser, tick);
		}
	}

	static void moveTo(CivWorldState state, Kingdom receiver, Kingdom giver, Village village) {
		Garrison.find(state, village.id).ifPresent(army -> state.military.armies.remove(army));
		state.military.alarms.remove(village.id);
		Kingdoms.addVillage(state, receiver, village);
		state.villages.stream()
			.filter(v -> v.kind == VillageKind.OUTPOST && Objects.equals(v.parentId, village.id))
			.forEach(outpost -> Claims.handOver(state, outpost, receiver, giver));
		List<Village> left = towns(state, giver);
		if (!left.isEmpty() && left.stream().noneMatch(v -> v.id == giver.capitalId)) {
			giver.capitalId = left.getFirst().id;
		}
	}

	private static void conquer(CivWorldState state, Kingdom winner, Kingdom loser, long tick) {
		List.copyOf(loser.villageIds).forEach(id ->
			Villages.byId(state, id).ifPresent(outpost -> Claims.handOver(state, outpost, winner, loser)));
		if (loser.siteCell != null) {
			winner.heldCells.add(loser.siteCell);
		}
		winner.heldCells.addAll(loser.heldCells);
		WarChest.deposit(state, winner.id, WarChest.balance(state, loser.id));
		for (PlayerRef ruler : loser.rulers) {
			winner.exiles.add(ruler);
			winner.reputation.put(ruler, Revolt.EXILE_REPUTATION);
		}
		tell(winner, loser.rulers, EXILED, loser.name, tick);
		Kingdoms.remove(state, loser);
	}

	public static void daily(CivWorldState state) {
		for (Holding holding : List.copyOf(state.military.records.holdings.values())) {
			state.military.records.holdings.remove(holding.villageId());
			Optional<Village> village = Villages.byId(state, holding.villageId());
			Optional<Kingdom> holder = Kingdoms.byId(state, holding.holderId());
			Optional<Kingdom> former = Kingdoms.byId(state, holding.formerId());
			if (village.isPresent() && holder.isPresent() && former.isPresent()
					&& holder.get().villageIds.contains(holding.villageId())
					&& village.get().approval.value() < CALM_APPROVAL) {
				waitOrRebel(state, holding, village.get(), holder.get(), former.get());
			}
		}
	}

	private static void waitOrRebel(CivWorldState state, Holding holding, Village village, Kingdom holder,
			Kingdom former) {
		int restless = garrison(state, village, holder) >= neededGarrison(village) ? 0 : holding.restlessDays() + 1;
		if (restless < REBELLION_DAYS || towns(state, holder).size() == 1) {
			state.military.records.holdings.put(village.id,
				new Holding(village.id, former.id, holder.id, restless));
			return;
		}
		moveTo(state, former, holder, village);
		tell(holder, holder.rulers, REBELLED, village.name, state.lastTick);
		tell(former, former.rulers, RETURNED, village.name, state.lastTick);
	}

	public static int neededGarrison(Village village) {
		int citizens = (int) village.citizens.stream().filter(citizen -> !citizen.dead).count();
		return Math.ceilDiv(citizens, CITIZENS_FOR_A_SOLDIER);
	}

	private static long garrison(CivWorldState state, Village village, Kingdom holder) {
		double reach = village.buildRadius + GARRISON_MARGIN;
		return state.military.armies.stream().filter(army -> army.kingdomId == holder.id)
			.flatMap(army -> army.squads.stream().flatMap(squad -> squad.members.stream())
				.filter(soldier -> army.garrison && Objects.equals(army.homeVillageId, village.id)
					|| Math.hypot(soldier.position.x() - village.centre.x(),
						soldier.position.z() - village.centre.z()) <= reach))
			.count();
	}

	private static void tell(Kingdom keeper, List<PlayerRef> readers, String event, String word, long tick) {
		readers.forEach(ruler ->
			keeper.pendingNotices.add(new NewsNotice(ruler, tick, event, List.of(word)).text()));
	}
}
