package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public final class CarrierDeck {
	private static final String CARRIES_AIRCRAFT = "carries_aircraft";
	private static final String CARRIES_HELICOPTERS = "carries_helicopters";
	private static final double DECK_RADIUS = 12;
	private static final double ABOVE_THE_DECK = 3;

	private CarrierDeck() {
	}

	public static int aircraftCapacity(UnitType shipType) {
		return (int) Math.floor(shipType.ai().parameters().getOrDefault(CARRIES_AIRCRAFT, 0.0));
	}

	public static int helicopterCapacity(UnitType shipType) {
		return (int) Math.floor(shipType.ai().parameters().getOrDefault(CARRIES_HELICOPTERS, 0.0));
	}

	public static boolean canHost(UnitType shipType, UnitType airType) {
		if (airType.domain() != UnitType.Domain.AIR) {
			return false;
		}
		if (airType.movement().kind().equals("hover")) {
			return helicopterCapacity(shipType) > 0 || aircraftCapacity(shipType) > 0;
		}
		return aircraftCapacity(shipType) > 0;
	}

	public static List<Craft> hostedOn(CivWorldState state, MilitaryCatalog catalog, Craft carrier) {
		Vec3d deck = carrier.motion.position();
		return state.military.crafts.stream()
			.filter(other -> other.id != carrier.id && other.kingdomId == carrier.kingdomId)
			.filter(other -> catalog.unit(other.typeId).filter(t -> t.domain() == UnitType.Domain.AIR).isPresent())
			.filter(other -> other.mission == null && other.motion.position().subtract(deck).horizontalLength() <= DECK_RADIUS)
			.toList();
	}

	static boolean isOnADeck(CivWorldState state, MilitaryCatalog catalog, Craft aircraft) {
		return catalog.unit(aircraft.typeId).filter(airType -> state.military.crafts.stream()
			.filter(ship -> catalog.unit(ship.typeId).filter(shipType -> canHost(shipType, airType)).isPresent())
			.anyMatch(ship -> hostedOn(state, catalog, ship).contains(aircraft))).isPresent();
	}

	public static boolean standsOnADeck(CivWorldState state, MilitaryCatalog catalog, Craft aircraft) {
		return catalog.unit(aircraft.typeId).filter(airType -> state.military.crafts.stream()
			.filter(ship -> catalog.unit(ship.typeId).filter(shipType -> canHost(shipType, airType)).isPresent())
			.filter(ship -> aircraft.motion.position().y() - deckHeight(catalog, ship) <= ABOVE_THE_DECK)
			.anyMatch(ship -> hostedOn(state, catalog, ship).contains(aircraft))).isPresent();
	}

	private static double deckHeight(MilitaryCatalog catalog, Craft carrier) {
		return carrier.motion.position().y() + catalog.unit(carrier.typeId).map(t -> t.body().height()).orElse(4.0);
	}

	public static void sendHome(CivWorldState state, MilitaryCatalog catalog, Craft carrier) {
		for (Craft aircraft : hostedOn(state, catalog, carrier)) {
			UnitType type = catalog.unit(aircraft.typeId).orElseThrow();
			if (!aircraft.steered && Airfield.homeOf(state, aircraft, type).isEmpty()) {
				Airfield.nearest(state, aircraft, type).ifPresent(field -> {
					aircraft.homeVillageId = field.village().id;
					aircraft.motion = field.place(state, aircraft);
				});
			}
		}
	}

	public static void moveWithCarrier(CivWorldState state, MilitaryCatalog catalog, Craft carrier) {
		Vec3d deck = carrier.motion.position();
		double deckY = deckHeight(catalog, carrier);
		for (Craft air : hostedOn(state, catalog, carrier)) {
			air.motion = io.github.suhass3106.civilizations.sim.military.craft.CraftMotion.at(
				new Vec3d(deck.x(), deckY, deck.z()), carrier.motion.yaw());
		}
	}
}
