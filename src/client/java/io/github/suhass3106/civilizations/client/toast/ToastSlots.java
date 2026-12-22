package io.github.suhass3106.civilizations.client.toast;

import net.minecraft.client.gui.components.toasts.Toast;

final class ToastSlots {
	private ToastSlots() {
	}

	static int top(int firstSlotIndex) {
		return firstSlotIndex * Toast.SLOT_HEIGHT;
	}
}
