package io.github.suhass3106.civilizations.client.craft;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.DeckAnchor;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatAnswer;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatMove;
import java.util.Optional;
import java.util.function.IntConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class SeatKeys {
	private SeatKeys() {
	}

	public static void tick(Minecraft client) {
		if (client.player == null) {
			return;
		}
		Optional<CraftBody> body = craftOf(client);
		if (body.isEmpty()) {
			forgetClicks(CivKeys.SEAT_YES, CivKeys.SEAT_NO, CivKeys.NEXT_SEAT);
			return;
		}
		if (!SeatHud.hasAsk()) {
			forgetClicks(CivKeys.SEAT_YES, CivKeys.SEAT_NO);
		} else {
			if (CivKeys.SEAT_YES.consumeClick()) {
				SeatHud.clearAsk();
				ClientPlayNetworking.send(new SeatAnswer(true));
				return;
			}
			if (CivKeys.SEAT_NO.consumeClick()) {
				SeatHud.clearAsk();
				ClientPlayNetworking.send(new SeatAnswer(false));
				return;
			}
		}
		boolean ctrl = isCtrlDown(client);
		boolean[] pressed = new boolean[CivKeys.SEATS.length];
		for (int i = 0; i < CivKeys.SEATS.length; i++) {
			if (ctrl) {
				pressed[i] = CivKeys.SEATS[i].consumeClick();
			} else {
				while (CivKeys.SEATS[i].consumeClick()) {
				}
			}
		}
		int chosen = pressedSeat(ctrl, pressed, slot -> {
			while (client.options.keyHotbarSlots[slot].consumeClick()) {
			}
		});
		if (chosen >= 0) {
			ClientPlayNetworking.send(new SeatMove(body.get().getId(), chosen));
			return;
		}
		if (CivKeys.NEXT_SEAT.consumeClick()) {
			ClientPlayNetworking.send(new SeatMove(body.get().getId(), SeatMove.NEXT));
		}
	}

	private static void forgetClicks(KeyMapping... keys) {
		for (KeyMapping key : keys) {
			while (key.consumeClick()) {
			}
		}
	}

	static int pressedSeat(boolean ctrlDown, boolean[] seatKeys, IntConsumer consumeHotbar) {
		if (!ctrlDown) {
			return -1;
		}
		int chosen = -1;
		for (int i = 0; i < seatKeys.length; i++) {
			if (seatKeys[i]) {
				consumeHotbar.accept(i);
				if (chosen < 0) {
					chosen = i;
				}
			}
		}
		return chosen;
	}

	static boolean isCtrlDown(Minecraft client) {
		return InputConstants.isKeyDown(client.getWindow(), InputConstants.KEY_LCONTROL)
			|| InputConstants.isKeyDown(client.getWindow(), InputConstants.KEY_RCONTROL);
	}

	private static Optional<CraftBody> craftOf(Minecraft client) {
		if (client.player.getVehicle() instanceof CraftBody body) {
			return Optional.of(body);
		}
		if (client.player.getVehicle() instanceof DeckAnchor anchor) {
			return anchor.craft();
		}
		return Optional.empty();
	}
}
