package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.DeckGround;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.List;
import java.util.Objects;

public final class CarrierDeck {
	private static final String CARRIES_AIRCRAFT = "carries_aircraft";
	private static final String CARRIES_HELICOPTERS = "carries_helicopters";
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

	public static boolean isCarrier(UnitType shipType) {
		return aircraftCapacity(shipType) > 0 || helicopterCapacity(shipType) > 0;
	}

	public static List<Craft> hostedOn(CivWorldState state, MilitaryCatalog catalog, Craft carrier) {
		return state.military.crafts.stream()
			.filter(other -> other.id != carrier.id && other.kingdomId == carrier.kingdomId)
			.filter(other -> catalog.unit(other.typeId).filter(t -> t.domain() == UnitType.Domain.AIR).isPresent())
			.filter(other -> Objects.equals(other.homeShipId, carrier.id)
				|| (other.homeShipId == null && other.mission == null && onDeckFootprint(catalog, carrier, other)))
			.toList();
	}

	static boolean isOnADeck(CivWorldState state, MilitaryCatalog catalog, Craft aircraft) {
		return catalog.unit(aircraft.typeId).filter(airType -> state.military.crafts.stream()
			.filter(ship -> catalog.unit(ship.typeId).filter(shipType -> canHost(shipType, airType)).isPresent())
			.anyMatch(ship -> hostedOn(state, catalog, ship).contains(aircraft))).isPresent();
	}

	public static boolean standsOnADeck(CivWorldState state, MilitaryCatalog catalog, Craft aircraft) {
		if (aircraft.stowed) {
			return false;
		}
		return catalog.unit(aircraft.typeId).filter(airType -> state.military.crafts.stream()
			.filter(ship -> ship.id != aircraft.id && ship.kingdomId == aircraft.kingdomId)
			.filter(ship -> catalog.unit(ship.typeId).filter(shipType -> canHost(shipType, airType)).isPresent())
			.anyMatch(ship -> onDeckFootprint(catalog, ship, aircraft)
				&& Math.abs(aircraft.motion.position().y() - deckHeight(catalog, ship)) <= ABOVE_THE_DECK)).isPresent();
	}

	public static double deckHeight(MilitaryCatalog catalog, Craft carrier) {
		return carrier.motion.position().y() + catalog.unit(carrier.typeId)
			.map(t -> t.body().deck().map(FlightDeck::height).orElse(t.body().height()))
			.orElse(4.0);
	}

	private static boolean onDeckFootprint(MilitaryCatalog catalog, Craft carrier, Craft aircraft) {
		UnitType shipType = catalog.unit(carrier.typeId).orElse(null);
		if (shipType == null) {
			return false;
		}
		FlightDeck deck = shipType.body().deck().orElse(new FlightDeck(shipType.body().height(),
			shipType.body().width(), 0, 0, List.of()));
		DeckSpot spot = DeckSpot.at(aircraft.motion.position(), carrier.motion.position(), carrier.motion.yaw());
		double y = aircraft.motion.position().y();
		double deckY = carrier.motion.position().y() + deck.height();
		return deck.contains(spot, shipType.body().length()) && y >= deckY - DeckGround.BELOW_TOLERANCE;
	}

	public static void sendHome(CivWorldState state, MilitaryCatalog catalog, Craft carrier) {
		for (Craft aircraft : hostedOn(state, catalog, carrier)) {
			UnitType type = catalog.unit(aircraft.typeId).orElseThrow();
			if (aircraft.steered) {
				continue;
			}
			aircraft.homeShipId = null;
			aircraft.deckPlace = null;
			aircraft.stowed = false;
			var nearest = Airfield.nearest(state, aircraft, type);
			if (nearest.isPresent()) {
				Airfield field = nearest.get();
				aircraft.homeVillageId = field.village().id;
				if (aircraft.mission != null && aircraft.mission.manoeuvre().flies()) {
					aircraft.mission = aircraft.mission.atBase(field.building().id(), java.util.Optional.empty())
						.now(Manoeuvre.RETURN);
				} else {
					aircraft.mission = null;
					aircraft.motion = field.place(state, aircraft);
				}
			} else if (aircraft.mission != null && aircraft.mission.manoeuvre().flies()) {
				io.github.suhass3106.civilizations.sim.rail.Vec3d at = aircraft.motion.position();
				Missions.landHere(state, aircraft, type, new io.github.suhass3106.civilizations.sim.rail.Vec3d(at.x(), 64.0, at.z()));
			}
		}
	}
}
