package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.military.craft.SeatPlaces.Pose;
import io.github.suhass3106.civilizations.military.craft.SeatPlaces.SeatPlace;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

class SeatTurnTest {
	private static HumanoidRenderState shown(Pose pose, double seatYaw, float craftYaw, float look) {
		HumanoidRenderState state = new HumanoidRenderState();
		state.isPassenger = true;
		state.bodyRot = look;
		SeatTurn.show(new SeatPlace(Vec3d.ZERO, seatYaw, pose, false), state, craftYaw);
		return state;
	}

	@Test
	void theBodyLooksAlongTheSeatAndTheHeadKeepsItsLook() {
		HumanoidRenderState state = shown(Pose.SITS, 90, 30, 100);
		assertTrue(state.isPassenger);
		assertEquals(120, Mth.wrapDegrees(state.bodyRot), 1.0E-3);
		assertEquals(-20, state.yRot, 1.0E-3);
	}

	@Test
	void theBodyFollowsALookFarFromTheSeat() {
		HumanoidRenderState state = shown(Pose.STANDS, 0, 0, 170);
		assertFalse(state.isPassenger);
		assertEquals(85, state.bodyRot, 1.0E-3);
		assertEquals(85, state.yRot, 1.0E-3);
	}

	@Test
	void theTurnIsCorrectPastTheHalfCircle() {
		HumanoidRenderState state = shown(Pose.STANDS, -90, -120, 140);
		assertEquals(150, Mth.wrapDegrees(state.bodyRot), 1.0E-3);
		assertEquals(-10, state.yRot, 1.0E-3);
	}

	@Test
	void aPersonThatLiesHasTheHeadInTheDirectionOfTheSeat() {
		HumanoidRenderState state = shown(Pose.LIES, 0, 180, 40);
		assertFalse(state.isPassenger);
		assertEquals(net.minecraft.world.entity.Pose.SLEEPING, state.pose);
		assertEquals(-90, state.bodyRot, 1.0E-3);
	}
}
