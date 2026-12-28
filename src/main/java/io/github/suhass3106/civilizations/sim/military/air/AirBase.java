package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Objects;
import java.util.Optional;

public interface AirBase {
	int id();

	boolean isShip();

	Optional<Integer> shipId();

	Strip strip();

	CraftMotion place(Craft craft);

	default CraftMotion place(CivWorldState state, Craft craft) {
		return place(craft);
	}

	Vec3d start();

	Vec3d approach();

	double yaw();

	boolean isDamaged(CivWorldState state);

	boolean isStaffed();

	boolean supply(CivWorldState state, Craft craft, UnitType type);

	default boolean supply(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type) {
		return supply(state, craft, type);
	}

	default boolean matches(Craft craft) {
		if (craft.mission == null || craft.mission.airfieldId() != id()) {
			return false;
		}
		return Objects.equals(craft.mission.shipId(), shipId());
	}

	default long loadFood(UnitType type) {
		return 0;
	}

	default void prepareTakeoff(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
	}

	default void takeOff(Craft craft) {
	}

	default void finishLanding(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		craft.motion = place(state, craft);
	}

	static Optional<AirBase> homeOf(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		Optional<UnitType> airType = catalog.unit(craft.typeId);
		if (airType.isEmpty()) {
			return Optional.empty();
		}
		Integer shipId = craft.mission != null && craft.mission.shipId().isPresent()
			? craft.mission.shipId().get() : craft.homeShipId;
		if (shipId != null) {
			return ShipBase.of(state, catalog, shipId, craft.kingdomId, airType.get()).map(base -> base);
		}
		Optional<Airfield> field = Airfield.homeOf(state, craft, airType.get());
		if (field.isPresent()) {
			return field.map(base -> base);
		}
		return ShipBase.deckUnder(state, catalog, craft, airType.get()).map(base -> base);
	}
}
