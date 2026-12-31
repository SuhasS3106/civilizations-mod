package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CitizensTest {
	private final Village from = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
	private final Village to = new Village(2, "Birch", new Pos(500, 64, 0), 2L);

	@Test
	void aMovedCitizenIsOnlyInTheNewSettlement() {
		to.newId();
		to.newId();
		Citizen citizen = new Citizen(from.newId(), "Ada", false, false);
		citizen.homeBuildingId = 7;
		citizen.workplaceId = 8;
		citizen.profession = "minecraft:farmer";
		from.citizens.add(citizen);
		Citizen moved = Citizens.move(citizen, from, to);
		assertTrue(from.citizens.isEmpty());
		assertEquals(List.of(moved), to.citizens);
		assertNotEquals(citizen.id, moved.id);
		assertEquals("Ada", moved.name);
		assertEquals("minecraft:farmer", moved.profession);
		assertNull(moved.homeBuildingId);
		assertNull(moved.workplaceId);
	}
}
