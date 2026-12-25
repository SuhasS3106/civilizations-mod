package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Production;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class CraftBuilding {
	public static final String KING_WANTS = "king_wants";

	private CraftBuilding() {
	}

	public static Optional<String> order(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, Kingdom kingdom,
			String unitId) {
		Optional<UnitType> unit = catalog.unit(unitId).filter(UnitType::isCraft);
		if (unit.isEmpty()) {
			return Optional.of(Recruitment.UNKNOWN_UNIT);
		}
		Optional<Village> town = town(state, kingdom, unit.get());
		if (town.isEmpty()) {
			return Optional.of(Production.NO_WORKSHOP);
		}
		int workshop = workshop(town.get(), unit.get()).orElseThrow().id();
		return switch (Production.order(state, catalog, topics, town.get().id, workshop, unitId)) {
			case Production.Refused refused -> Optional.of(refused.reasonKey());
			case Production.Accepted accepted -> {
				recruitTheCrews(state, catalog, topics, kingdom, unit.get());
				yield Optional.empty();
			}
		};
	}

	public static int missingCrew(CivWorldState state, Kingdom kingdom, UnitType unit) {
		return Missions.isAircraft(unit) ? 0
			: Math.max(0, count(state, kingdom, unit) * unit.crew().seats().size() - soldiers(state, kingdom, unit));
	}

	public static Optional<String> recruitTheCrews(CivWorldState state, MilitaryCatalog catalog, TopicTree topics,
			Kingdom kingdom, UnitType unit) {
		Optional<Village> town = town(state, kingdom, unit);
		int missing = missingCrew(state, kingdom, unit);
		if (town.isEmpty() || missing == 0) {
			return Optional.empty();
		}
		return Recruitment.order(state, catalog, topics, town.get().id, unit.id(), missing)
			instanceof Recruitment.Refused refused ? Optional.of(refused.reasonKey()) : Optional.empty();
	}

	public static void kingDaily(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, Kingdom king) {
		catalog.units().stream().filter(UnitType::isCraft).sorted(Comparator.comparing(UnitType::id)).forEach(unit -> {
			if (count(state, king, unit) < unit.ai().parameters().getOrDefault(KING_WANTS, 0.0)) {
				order(state, catalog, topics, king, unit.id());
			}
			recruitTheCrews(state, catalog, topics, king, unit);
		});
	}

	private static int count(CivWorldState state, Kingdom kingdom, UnitType unit) {
		long ready = state.military.crafts.stream()
			.filter(craft -> !craft.isAPost() && craft.kingdomId == kingdom.id && craft.typeId.equals(unit.id())).count();
		long ordered = state.military.records.craftOrders.stream()
			.filter(order -> kingdom.villageIds.contains(order.villageId()) && order.unitId().equals(unit.id())).count();
		return (int) (ready + ordered);
	}

	private static int soldiers(CivWorldState state, Kingdom kingdom, UnitType unit) {
		long trained = state.military.armies.stream().filter(army -> army.kingdomId == kingdom.id)
			.flatMap(army -> army.squads.stream()).flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.unitId.equals(unit.id()) && Armies.soldier(state, soldier.id).isPresent()).count();
		long training = state.military.training.stream()
			.filter(t -> kingdom.villageIds.contains(t.villageId()) && t.unitId().equals(unit.id()))
			.mapToLong(t -> t.citizens().size()).sum();
		return (int) (trained + training);
	}

	private static Optional<Village> town(CivWorldState state, Kingdom kingdom, UnitType unit) {
		return List.copyOf(kingdom.villageIds).stream().sorted()
			.flatMap(id -> Villages.byId(state, id).stream())
			.filter(village -> workshop(village, unit).isPresent())
			.findFirst();
	}

	private static Optional<Building> workshop(Village village, UnitType unit) {
		return village.buildings.stream()
			.filter(building -> building.definitionId().equals(unit.cost().madeIn()))
			.min(Comparator.comparingInt(Building::id));
	}
}
