package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.SeatPlaces;
import io.github.suhass3106.civilizations.military.craft.SeatPlaces.SeatPlace;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;

public final class SeatTurn {
	private static final float MOST_TURNED_HEAD = 85;
	private static final float BED_TURN = 90;

	private SeatTurn() {
	}

	static float body(float seat, float head) {
		float away = Mth.wrapDegrees(head - seat);
		return head - Mth.clamp(away, -MOST_TURNED_HEAD, MOST_TURNED_HEAD);
	}

	static float lying(float head) {
		return BED_TURN - head;
	}

	public static void apply(LivingEntity person, HumanoidRenderState state, float partialTick) {
		if (person.getVehicle() instanceof CraftBody craft) {
			craft.seats().seatOf(person).flatMap(seat -> SeatPlaces.of(craft.shape().model(), seat))
				.ifPresent(seat -> show(seat, state, craft.getYRot(partialTick)));
		}
	}

	static void show(SeatPlace seat, HumanoidRenderState state, float craftYaw) {
		float ahead = craftYaw + (float) seat.yaw();
		state.isPassenger = seat.pose() == SeatPlaces.Pose.SITS;
		if (seat.pose() == SeatPlaces.Pose.LIES) {
			state.pose = Pose.SLEEPING;
			state.bodyRot = lying(ahead);
			state.yRot = 0;
			state.xRot = 0;
			return;
		}
		float look = state.bodyRot + state.yRot;
		state.bodyRot = body(ahead, look);
		state.yRot = Mth.wrapDegrees(look - state.bodyRot);
	}
}
