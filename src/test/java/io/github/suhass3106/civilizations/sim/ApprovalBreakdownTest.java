package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ApprovalBreakdownTest {
	private final SimConfig config = SimConfig.defaults();

	@Test
	void linesFollowStoredFactors() {
		Approval approval = Approval.restore(50, Map.of("food", 25.0, "tax", 5.0), Map.of());
		ApprovalBreakdown breakdown = ApprovalBreakdown.of(approval, config);
		assertEquals(2, breakdown.factors().size());
		assertEquals("food", breakdown.factors().get(0).key());
		assertTrue(breakdown.factors().get(0).positive());
		assertEquals("tax", breakdown.factors().get(1).key());
		assertFalse(breakdown.factors().get(1).positive());
		assertEquals(25, breakdown.factors().get(1).max());
	}

	@Test
	void breakdownChangesNothing() {
		Approval approval = Approval.restore(50, Map.of("food", 25.0), Map.of());
		Approval before = approval.copy();
		ApprovalBreakdown.of(approval, config);
		assertEquals(before, approval);
	}
}
