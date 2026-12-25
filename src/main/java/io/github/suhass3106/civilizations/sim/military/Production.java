package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.Peace;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.CraftOrder;
import io.github.suhass3106.civilizations.sim.military.craft.CraftFuel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftStones;
import io.github.suhass3106.civilizations.sim.military.craft.DockFront;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class Production {
	public static final int LABOUR_PER_WORKER = 10;
	public static final String NO_WORKSHOP = "no_workshop";
	public static final String NO_PARKING = "no_parking";

	public sealed interface Result {
	}

	public record Accepted(CraftOrder order) implements Result {
	}

	public record Refused(String reasonKey) implements Result {
	}

	private Production() {
	}

	public static Result order(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, int villageId,
			int buildingId, String unitId) {
		Optional<Village> village = Villages.byId(state, villageId);
		Optional<Kingdom> kingdom = Kingdoms.of(state, villageId);
		Optional<UnitType> unit = catalog.unit(unitId).filter(UnitType::isCraft);
		if (village.isEmpty() || kingdom.isEmpty()) {
			return new Refused(Recruitment.NO_KINGDOM);
		}
		if (unit.isEmpty()) {
			return new Refused(Recruitment.UNKNOWN_UNIT);
		}
		Optional<String> refusal = refusal(state, catalog, topics, kingdom.get(), village.get(), buildingId, unit.get());
		if (refusal.isPresent()) {
			return new Refused(refusal.get());
		}
		unit.get().cost().goods().forEach((good, amount) -> village.get().stockpile.remove(good, (long) amount));
		CraftOrder order = new CraftOrder(state.military.newId(), villageId, buildingId, unitId,
			unit.get().cost().labour());
		state.military.records.craftOrders.add(order);
		return new Accepted(order);
	}

	private static Optional<String> refusal(CivWorldState state, MilitaryCatalog catalog, TopicTree topics,
			Kingdom kingdom, Village village, int buildingId, UnitType unit) {
		if (Recruitment.isLocked(state, topics, kingdom.id, unit.id())) {
			return Optional.of(Recruitment.LOCKED);
		}
		if (Peace.isLimited(state, kingdom.id)) {
			return Optional.of(Recruitment.LIMITED);
		}
		if (workshop(village, buildingId, unit).isEmpty()) {
			return Optional.of(NO_WORKSHOP);
		}
		if (parked(state, catalog, village, unit.cost().madeIn()) >= parking(village, unit.cost().madeIn())) {
			return Optional.of(NO_PARKING);
		}
		boolean paid = unit.cost().goods().entrySet().stream()
			.allMatch(e -> village.stockpile.count(e.getKey()) >= e.getValue());
		return paid ? Optional.empty() : Optional.of(Recruitment.NO_GOODS);
	}

	private static Optional<Building> workshop(Village village, int buildingId, UnitType unit) {
		return village.buildings.stream()
			.filter(building -> building.id() == buildingId && building.definitionId().equals(unit.cost().madeIn()))
			.findFirst();
	}

	private static int parking(Village village, String workshop) {
		return village.buildings.stream()
			.filter(building -> building.definitionId().equals(workshop))
			.map(building -> village.buildingEffects.get(building.id()))
			.filter(Objects::nonNull)
			.mapToInt(Effects::parking)
			.sum();
	}

	private static long parked(CivWorldState state, MilitaryCatalog catalog, Village village, String workshop) {
		long ready = state.military.crafts.stream()
			.filter(craft -> !craft.isAPost() && Objects.equals(craft.homeVillageId, village.id) && isMadeIn(catalog, craft.typeId, workshop))
			.count();
		long ordered = state.military.records.craftOrders.stream()
			.filter(order -> order.villageId() == village.id && isMadeIn(catalog, order.unitId(), workshop))
			.count();
		return ready + ordered;
	}

	private static boolean isMadeIn(MilitaryCatalog catalog, String unitId, String workshop) {
		return catalog.unit(unitId).filter(unit -> unit.cost().madeIn().equals(workshop)).isPresent();
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog) {
		List<CraftOrder> orders = state.military.records.craftOrders;
		Map<Integer, Integer> labour = new HashMap<>();
		for (CraftOrder order : List.copyOf(orders)) {
			Optional<Village> village = Villages.byId(state, order.villageId());
			Optional<UnitType> unit = catalog.unit(order.unitId());
			Optional<Building> workshop = village.flatMap(v -> unit.flatMap(u -> workshop(v, order.buildingId(), u)));
			if (workshop.isEmpty()) {
				orders.remove(order);
				village.ifPresent(v -> unit.ifPresent(u -> giveBack(v, u)));
				continue;
			}
			int free = labour.computeIfAbsent(order.buildingId(),
				id -> Staffing.working(village.get(), id) * LABOUR_PER_WORKER);
			int done = Math.min(free, order.labourLeft());
			labour.put(order.buildingId(), free - done);
			if (done < order.labourLeft()) {
				orders.set(orders.indexOf(order), order.after(done));
			} else {
				orders.remove(order);
				finish(state, catalog, village.get(), unit.get(), workshop.get());
			}
		}
	}

	private static void giveBack(Village village, UnitType unit) {
		unit.cost().goods().forEach((good, amount) -> village.stockpile.add(good, (long) amount));
	}

	private static CraftMotion firstPlace(CivWorldState state, MilitaryCatalog catalog, Village village, UnitType unit,
			Building workshop) {
		if (Voyages.isShip(unit)) {
			int berth = (int) state.military.crafts.stream().filter(craft -> Objects.equals(craft.homeVillageId, village.id)
				&& isMadeIn(catalog, craft.typeId, workshop.definitionId())).count();
			return DockFront.of(workshop.footprint(), workshop.rotation()).berth(berth, workshop.origin().y());
		}
		return CraftMotion.at(new Vec3d(workshop.origin().x() + 0.5, workshop.origin().y(), workshop.origin().z() + 0.5), 0);
	}

	private static void finish(CivWorldState state, MilitaryCatalog catalog, Village village, UnitType unit,
			Building workshop) {
		Kingdoms.of(state, village.id).ifPresent(kingdom -> {
			Craft craft = new Craft(state.military.newId(), unit.id(), unit.id(), kingdom.id,
				firstPlace(state, catalog, village, unit, workshop));
			unit.parts().keySet().forEach(part -> craft.partHealth.put(part, 1.0));
			craft.homeVillageId = village.id;
			CraftStones.refill(catalog, craft, unit);
			CraftFuel.load(unit, craft, village.stockpile);
			state.military.crafts.add(craft);
		});
	}
}
