package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.AirBase;
import io.github.suhass3106.civilizations.sim.military.air.Airfield;
import io.github.suhass3106.civilizations.sim.military.air.Hangar;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.air.ShipBase;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.ui.view.ViewPart.AirPart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.BaseRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.PlaneRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.PlaneState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class AirViews {
	private static final double PERCENT = 100;
	private static final Place NOWHERE = new Place(false, 0, 0);

	private record Place(boolean ship, int villageId, int id) {
		static Place of(AirBase base) {
			return new Place(base.isShip(), base instanceof Airfield field ? field.village().id : 0, base.id());
		}
	}

	private AirViews() {
	}

	public static AirPart air(CivWorldState state, Kingdom kingdom, MilitaryCatalog catalog) {
		if (kingdom == null) {
			return AirPart.EMPTY;
		}
		Map<Place, BaseRow> bases = new LinkedHashMap<>();
		kingdom.villageIds.stream().flatMap(id -> Villages.byId(state, id).stream()).flatMap(Airfield::in)
			.forEach(field -> bases.put(Place.of(field), row(field)));
		List<Craft> crafts = state.military.crafts.stream().filter(craft -> craft.kingdomId == kingdom.id)
			.sorted(Comparator.comparingInt(craft -> craft.id)).toList();
		for (Craft ship : crafts) {
			if (places(state, catalog, ship) > 0) {
				bases.put(new Place(true, 0, ship.id),
					new BaseRow(ship.name, true, places(state, catalog, ship), new ArrayList<>()));
			}
		}
		for (Craft craft : crafts) {
			catalog.unit(craft.typeId).filter(Missions::isAircraft).ifPresent(type -> {
				Optional<AirBase> home = AirBase.homeOf(state, catalog, craft);
				BaseRow base = home.map(at -> bases.computeIfAbsent(Place.of(at), place -> row(at)))
					.orElseGet(() -> bases.computeIfAbsent(NOWHERE, place -> new BaseRow("", false, 0, new ArrayList<>())));
				base.planes().add(plane(catalog, craft, type, home));
			});
		}
		return new AirPart(bases.values().stream()
			.map(base -> new BaseRow(base.name(), base.ship(), base.places(), List.copyOf(base.planes()))).toList());
	}

	private static int places(CivWorldState state, MilitaryCatalog catalog, Craft ship) {
		return catalog.unit(ship.typeId).isEmpty() ? 0 : Hangar.of(state, catalog, ship).capacity();
	}

	private static BaseRow row(AirBase base) {
		return switch (base) {
			case Airfield field -> new BaseRow(field.village().name, false, field.places().size(), new ArrayList<>());
			case ShipBase deck -> new BaseRow(deck.ship().name, true, 0, new ArrayList<>());
			default -> throw new IllegalArgumentException("Unknown base " + base);
		};
	}

	private static PlaneRow plane(MilitaryCatalog catalog, Craft craft, UnitType type, Optional<AirBase> home) {
		int fuel = type.supply().usesFuel()
			? (int) Math.clamp(Math.round(craft.fuel / type.supply().tank() * PERCENT), 0, (long) PERCENT) : (int) PERCENT;
		return new PlaneRow(craft.id, craft.typeId, state(catalog, craft, type, home), fuel,
			craft.lightAmmunition + craft.heavyAmmunition);
	}

	private static PlaneState state(MilitaryCatalog catalog, Craft craft, UnitType type, Optional<AirBase> home) {
		if (craft.mission != null && craft.mission.manoeuvre().comesBack()) {
			return PlaneState.RETURNS;
		}
		if (craft.mission != null || craft.steered) {
			return PlaneState.FLIES;
		}
		if (!craft.care.isReady()) {
			return PlaneState.REPAIRS;
		}
		boolean isEmpty = type.supply().usesFuel() && craft.fuel <= 0;
		if (isEmpty && home.filter(base -> Missions.canGetFuel(catalog, base, craft, type)).isEmpty()) {
			return PlaneState.NO_FUEL;
		}
		return craft.stowed ? PlaneState.BELOW_DECK : PlaneState.READY;
	}
}
