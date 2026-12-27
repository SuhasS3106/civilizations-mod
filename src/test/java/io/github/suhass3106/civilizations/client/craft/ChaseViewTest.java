package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.CameraType;
import org.junit.jupiter.api.Test;

class ChaseViewTest {
	private static final int JET_FIGHTER_LENGTH = 10;

	@Test
	void keyChangesBetweenTheSeatAndTheChaseView() {
		assertEquals(CameraType.THIRD_PERSON_BACK, ChaseView.toggled(CameraType.FIRST_PERSON));
		assertEquals(CameraType.FIRST_PERSON, ChaseView.toggled(CameraType.THIRD_PERSON_BACK));
		assertEquals(CameraType.FIRST_PERSON, ChaseView.toggled(CameraType.THIRD_PERSON_FRONT));
	}

	@Test
	void cameraStaysBehindTheTail() {
		assertTrue(ChaseView.distance(JET_FIGHTER_LENGTH) > JET_FIGHTER_LENGTH);
	}
}
