package io.github.suhass3106.civilizations.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.command.VehicleLine.Slot;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class VehicleLineTest {
	private static final double CLOSE = 1e-6;

	private final Collection<UnitType> units = TestCatalogs.real().units();
	private final List<Slot> slots = VehicleLine.arrange(units);

	@Test
	void eachVehicleHasOnePlace() {
		assertEquals(units.stream().filter(UnitType::isCraft).map(UnitType::id).collect(Collectors.toSet()),
			slots.stream().map(slot -> slot.unit().id()).collect(Collectors.toSet()));
		assertEquals(units.stream().filter(UnitType::isCraft).count(), slots.size());
	}

	@Test
	void theSpaceBetweenTwoVehiclesIsAlwaysTheSame() {
		for (int i = 1; i < slots.size(); i++) {
			assertEquals(VehicleLine.GAP, left(slots.get(i)) - right(slots.get(i - 1)), CLOSE);
		}
	}

	@Test
	void theMiddleOfTheLineIsInFrontOfThePlayer() {
		assertEquals(0, left(slots.getFirst()) + right(slots.getLast()), CLOSE);
	}

	@Test
	void landAirAndSeaAreTogether() {
		List<UnitType.Domain> domains = slots.stream().map(slot -> slot.unit().domain()).toList();
		assertEquals(domains.stream().sorted().toList(), domains);
	}

	private static double left(Slot slot) {
		return slot.across() - slot.unit().body().width() / 2;
	}

	private static double right(Slot slot) {
		return slot.across() + slot.unit().body().width() / 2;
	}
}
