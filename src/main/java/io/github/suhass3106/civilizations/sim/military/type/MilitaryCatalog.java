package io.github.suhass3106.civilizations.sim.military.type;

import java.util.Collection;
import java.util.Optional;

public interface MilitaryCatalog {
	Optional<UnitType> unit(String id);

	Optional<WeaponType> weapon(String id);

	Optional<OrderType> order(String id);

	EraType era(String id);

	Collection<UnitType> units();

	default Behaviour behaviour(String unitId) {
		return unit(unitId).flatMap(u -> Kinds.BEHAVIOUR.get(u.ai().behaviour())).orElse(Behaviour.HOLDS);
	}
}
