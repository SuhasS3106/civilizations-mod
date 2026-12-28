package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public final class AirWing {
	private static final String GUN = "civilizations:aircraft_gun";
	private static final String HELICOPTER = "helicopter";

	private AirWing() {
	}

	public static List<UnitType> of(MilitaryCatalog catalog, UnitType ship) {
		int places = ship.body().deck().map(deck -> deck.places().size()).orElse(0);
		Optional<UnitType> fighter = first(catalog, ship, type -> type.weapons().contains(GUN));
		if (places == 0 || fighter.isEmpty()) {
			return List.of();
		}
		List<UnitType> wing = new ArrayList<>();
		first(catalog, ship, type -> type.family().equals(HELICOPTER))
			.filter(type -> CarrierDeck.helicopterCapacity(ship) > 0).ifPresent(wing::add);
		while (wing.size() < places) {
			wing.addFirst(fighter.get());
		}
		return List.copyOf(wing);
	}

	public static void embark(CivWorldState state, MilitaryCatalog catalog, Craft ship, UnitType shipType,
			Optional<Kingdom> kingdom) {
		Hangar hangar = Hangar.of(state, catalog, ship);
		of(catalog, shipType).forEach(type -> hangar.store(DebugCraft.give(state, type, kingdom, ship.motion)));
	}

	private static Optional<UnitType> first(MilitaryCatalog catalog, UnitType ship, Predicate<UnitType> wanted) {
		return catalog.units().stream()
			.filter(type -> type.domain() == UnitType.Domain.AIR && type.era().equals(ship.era()))
			.filter(wanted).min(Comparator.comparing(UnitType::id));
	}
}
