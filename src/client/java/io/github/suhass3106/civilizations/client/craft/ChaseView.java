package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

public final class ChaseView {
	private static final float LENGTHS_BEHIND = 1.5F;
	public static final float RISE = 0.25F;

	private static CameraType before;

	private ChaseView() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(ChaseView::tick);
	}

	private static void tick(Minecraft client) {
		boolean flies = PilotSeat.isTaken();
		if (flies && before == null) {
			before = client.options.getCameraType();
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		}
		while (CivKeys.AIRCRAFT_VIEW.consumeClick()) {
			if (flies) {
				client.options.setCameraType(toggled(client.options.getCameraType()));
			}
		}
		if (!flies && before != null) {
			client.options.setCameraType(before);
			before = null;
		}
	}

	static CameraType toggled(CameraType now) {
		return now.isFirstPerson() ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON;
	}

	static float distance(int length) {
		return length * LENGTHS_BEHIND;
	}
}
