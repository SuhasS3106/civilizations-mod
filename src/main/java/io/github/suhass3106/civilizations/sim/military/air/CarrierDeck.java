package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class CarrierDeck {
	private static final String CARRIES_AIRCRAFT = "carries_aircraft";
	private static final String CARRIES_HELICOPTERS = "carries_helicopters";
	private static final double DECK_RADIUS = 12;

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

	public static Optional<Craft> availableCarrier(CivWorldState state, MilitaryCatalog catalog, int kingdomId,
			UnitType airType, Vec3d near) {
		return state.military.crafts.stream()
			.filter(ship -> ship.kingdomId == kingdomId && !ship.crew.isEmpty())
			.filter(ship -> catalog.unit(ship.typeId).filter(st -> canHost(st, airType)
				&& hostedOn(state, catalog, ship).size() < Math.max(aircraftCapacity(st), helicopterCapacity(st))).isPresent())
			.min((a, b) -> Double.compare(
				a.motion.position().subtract(near).horizontalLength(),
				b.motion.position().subtract(near).horizontalLength()));
	}

	public static void moveWithCarrier(CivWorldState state, MilitaryCatalog catalog, Craft carrier) {
		Vec3d deck = carrier.motion.position();
		double deckY = deck.y() + catalog.unit(carrier.typeId).map(t -> t.body().height()).orElse(4.0);
		for (Craft air : hostedOn(state, catalog, carrier)) {
			air.motion = io.github.suhass3106.civilizations.sim.military.craft.CraftMotion.at(
				new Vec3d(deck.x(), deckY, deck.z()), carrier.motion.yaw());
		}
	}
}
