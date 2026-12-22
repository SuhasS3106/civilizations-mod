package io.github.suhass3106.civilizations.client.toast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ToastSlotsTest {
	@Test
	void secondSlotStartsBelowAFullVanillaToast() {
		assertEquals(0, ToastSlots.top(0));
		assertEquals(32, ToastSlots.top(1));
		assertEquals(64, ToastSlots.top(2));
	}
}
