package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Link.Shipment;
import io.github.suhass3106.civilizations.sim.kingdom.KingSupply;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public final class LinkStep {
	static final int MIN_UNITS = 16;
	static final int MAX_UNITS = 128;
	static final int UNITS_LENGTH_DIVISOR = 20;
	static final long TICKS_PER_BLOCK = 10;

	private LinkStep() {
	}

	public static void run(CivWorldState state, long fromTick, long toTick) {
		for (Link link : state.links) {
			deliver(state, link, toTick);
		}
		for (long day = (fromTick / Simulation.DAY_TICKS + 1) * Simulation.DAY_TICKS; day <= toTick; day += Simulation.DAY_TICKS) {
			for (Link link : state.links) {
				send(state, link, day);
			}
		}
	}

	public static int unitsPerDay(int length) {
		return Math.max(MIN_UNITS, MAX_UNITS - length / UNITS_LENGTH_DIVISOR);
	}

	private static void deliver(CivWorldState state, Link link, long now) {
		Optional<Village> parent = Villages.byId(state, link.toVillageId);
		if (parent.isEmpty() || Sieges.isClosed(state, link.toVillageId)) {
			return;
		}
		List<Shipment> remaining = new ArrayList<>();
		for (Shipment s : link.shipments) {
			if (s.arrivesAtTick() > now) {
				remaining.add(s);
				continue;
			}
			long overflow = parent.get().stockpile.add(s.good(), s.amount());
			if (overflow > 0) {
				remaining.add(new Shipment(s.good(), overflow, now));
			}
		}
		link.shipments.clear();
		link.shipments.addAll(remaining);
	}

	private static void send(CivWorldState state, Link link, long now) {
		if (link.state != LinkState.WORKING || hasWaitingShipment(link, now)
				|| Sieges.isClosed(state, link.toVillageId)) {
			return;
		}
		if (link.kind == LinkKind.ROAD && railWorks(state, link.fromVillageId, link.toVillageId)) {
			return;
		}
		Optional<Village> camp = Villages.byId(state, link.fromVillageId);
		Optional<Village> parent = Villages.byId(state, link.toVillageId);
		if (camp.isEmpty() || parent.isEmpty()) {
			return;
		}
		long room = parent.get().stockpile.capacity() - parent.get().stockpile.total();
		long load = Math.min(unitsPerDay(link.length), room);
		if (load <= 0) {
			return;
		}
		long travel = link.length * TICKS_PER_BLOCK;
		for (Map.Entry<String, Long> entry : new TreeMap<>(camp.get().stockpile.counts()).entrySet()) {
			if (load <= 0) {
				break;
			}
			if (Goods.WATER.equals(entry.getKey())) {
				continue;
			}
			long take = Math.min(entry.getValue(), Math.min(load, KingSupply.wantsFromACamp(state, parent.get(), entry.getKey())));
			if (take <= 0) {
				continue;
			}
			camp.get().stockpile.remove(entry.getKey(), take);
			camp.get().goodsMovedThisWeek += (int) take;
			link.shipments.add(new Shipment(entry.getKey(), take, now + travel));
			load -= take;
		}
	}

	private static boolean hasWaitingShipment(Link link, long now) {
		return link.shipments.stream().anyMatch(s -> s.arrivesAtTick() <= now);
	}

	private static boolean railWorks(CivWorldState state, int from, int to) {
		return state.links.stream().anyMatch(l -> l.kind == LinkKind.RAIL && l.state == LinkState.WORKING
			&& l.fromVillageId == from && l.toVillageId == to);
	}
}
