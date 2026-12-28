package io.github.suhass3106.civilizations.client.screen.section;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.network.AirPayloads.Order;
import io.github.suhass3106.civilizations.ui.view.ViewPart.PlaneState;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AirSectionTest {
	private static Optional<String> refusal(PlaneState state, Order order, boolean hasTarget) {
		return AirSection.refusal(Optional.of(state), order, hasTarget);
	}

	@Test
	void anInactiveButtonHasAReason() {
		assertEquals(Optional.of("civilizations.air.needs_aircraft"),
			AirSection.refusal(Optional.empty(), Order.PATROL, true));
		assertEquals(Optional.of("civilizations.air.needs_target"), refusal(PlaneState.READY, Order.STRIKE, false));
		assertEquals(Optional.of("civilizations.air.not_ready"), refusal(PlaneState.REPAIRS, Order.STRIKE, true));
		assertEquals(Optional.of("civilizations.flight.refused.busy"), refusal(PlaneState.FLIES, Order.ESCORT, true));
	}

	@Test
	void aReadyAircraftWithATargetTakesAnOrder() {
		assertEquals(Optional.empty(), refusal(PlaneState.READY, Order.STRIKE, true));
		assertEquals(Optional.empty(), refusal(PlaneState.BELOW_DECK, Order.PATROL, true));
	}

	@Test
	void onlyAnAircraftOnAMissionReturns() {
		assertEquals(Optional.empty(), refusal(PlaneState.FLIES, Order.RETURN, false));
		assertEquals(Optional.of("civilizations.air.recall.no_mission"),
			refusal(PlaneState.READY, Order.RETURN, true));
	}
}
