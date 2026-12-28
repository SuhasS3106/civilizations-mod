package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.military.craft.RemoteView;
import io.github.suhass3106.civilizations.network.RemotePayloads.RemoteEnd;
import io.github.suhass3106.civilizations.network.RemotePayloads.RemoteLeave;
import io.github.suhass3106.civilizations.network.RemotePayloads.RemoteStart;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class RemoteCamera {
	private static final int NONE = -1;
	private static final int SIGNAL_LOST_DURATION = 40;

	private static int entityId = NONE;
	private static RemoteView.End lastEnd;
	private static int signalLostTicks;
	private static int leaveTicks;

	private RemoteCamera() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(RemoteStart.TYPE, (payload, context) -> {
			entityId = payload.entity();
			lastEnd = null;
			signalLostTicks = 0;
			sync(context.client());
		});
		ClientPlayNetworking.registerGlobalReceiver(RemoteEnd.TYPE, (payload, context) -> {
			entityId = NONE;
			lastEnd = payload.why();
			signalLostTicks = payload.why() == RemoteView.End.SIGNAL ? SIGNAL_LOST_DURATION : 0;
			MissileSeat.onRemoteEnd(payload.why());
			Minecraft client = context.client();
			if (client.player != null) {
				client.setCameraEntity(client.player);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			sync(client);
			readTheLeaveKey();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> forget());
	}

	public static boolean isOn() {
		return entityId != NONE;
	}

	public static Optional<Entity> entity() {
		if (entityId == NONE) {
			return Optional.empty();
		}
		Minecraft client = Minecraft.getInstance();
		return client.level == null ? Optional.empty() : Optional.ofNullable(client.level.getEntity(entityId));
	}

	public static Optional<RemoteView.End> lastEnd() {
		return Optional.ofNullable(lastEnd);
	}

	public static int signalLostTicks() {
		return signalLostTicks;
	}

	public static void forgetClicks(Minecraft client) {
		while (client.options.keyAttack.consumeClick() || client.options.keyUse.consumeClick()) {
		}
	}

	private static void readTheLeaveKey() {
		if (!isOn()) {
			leaveTicks = 0;
			return;
		}
		boolean tapped = CivKeys.LEAVE_AIRCRAFT.consumeClick();
		leaveTicks = CivKeys.LEAVE_AIRCRAFT.isDown() ? leaveTicks + 1 : 0;
		if (tapped && DroneSeat.isParked() || leaveTicks == PilotSeat.TICKS_TO_LEAVE) {
			leave();
		}
	}

	private static void leave() {
		if (isOn() && ClientPlayNetworking.canSend(RemoteLeave.TYPE)) {
			ClientPlayNetworking.send(new RemoteLeave());
		}
	}

	static void forget() {
		entityId = NONE;
		lastEnd = null;
		signalLostTicks = 0;
		MissileSeat.forget();
	}

	private static void sync(Minecraft client) {
		if (signalLostTicks > 0) {
			signalLostTicks--;
		}
		if (entityId == NONE || client.level == null) {
			return;
		}
		Entity target = client.level.getEntity(entityId);
		if (target != null && client.getCameraEntity() != target) {
			client.setCameraEntity(target);
		}
	}
}
