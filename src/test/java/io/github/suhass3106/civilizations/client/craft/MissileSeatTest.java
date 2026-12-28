package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.client.craft.MissileSeat.Aim;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

class MissileSeatTest {
	@Test
	void theMouseTurnsTheWantedDirection() {
		Aim next = MissileSeat.steerAim(0.0F, 0.0F, 0.0F, 0.0F, 12.0F, -6.0F);
		assertEquals(12.0F, next.yaw(), 0.01F);
		assertEquals(-6.0F, next.pitch(), 0.01F);
	}

	@Test
	void theWantedDirectionStaysInFrontOfTheNose() {
		Aim next = MissileSeat.steerAim(10.0F, 5.0F, 10.0F, 5.0F, 80.0F, 40.0F);
		float dy = Mth.wrapDegrees(next.yaw() - 10.0F);
		float dp = next.pitch() - 5.0F;
		assertTrue(Math.hypot(dy, dp) <= MissileSeat.MAX_OFFSET_DEGREES + 0.01F);
	}

	@Test
	void wAndSMoveTheLever() {
		assertEquals(1, MissileSeat.lever(true, false));
		assertEquals(-1, MissileSeat.lever(false, true));
		assertEquals(0, MissileSeat.lever(false, false));
		assertEquals(0, MissileSeat.lever(true, true));
	}
}
