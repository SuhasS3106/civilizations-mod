package io.github.suhass3106.civilizations.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.placement.ConfirmFlow.Step;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConfirmFlowTest {
	@Test
	void validSends() {
		assertEquals(Step.SEND, ConfirmFlow.onConfirm(List.of(), 0, false));
	}

	@Test
	void overlapArmsThenSendsDemolish() {
		assertEquals(Step.ARM, ConfirmFlow.onConfirm(List.of("OVERLAPS_BUILDING"), 1, false));
		assertEquals(Step.SEND_DEMOLISH, ConfirmFlow.onConfirm(List.of("OVERLAPS_BUILDING"), 1, true));
	}

	@Test
	void otherProblemRefuses() {
		assertEquals(Step.REFUSE, ConfirmFlow.onConfirm(List.of("NOT_ON_ROAD"), 0, false));
		assertEquals(Step.REFUSE, ConfirmFlow.onConfirm(List.of("MESSAGE:you rule no village"), 0, true));
	}

	@Test
	void overlapPlusOtherProblemRefuses() {
		assertEquals(Step.REFUSE, ConfirmFlow.onConfirm(List.of("OVERLAPS_BUILDING", "NOT_ON_ROAD"), 1, true));
	}
}
