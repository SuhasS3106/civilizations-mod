package io.github.suhass3106.civilizations.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.command.GalleryLayout.Item;
import io.github.suhass3106.civilizations.command.GalleryLayout.Slot;
import java.util.List;
import org.junit.jupiter.api.Test;

class GalleryLayoutTest {
	@Test
	void levelsOfOneStructureShareARow() {
		List<Slot> slots = GalleryLayout.arrange(List.of(
			new Item("town_hall/level_1", 13, 12),
			new Item("town_hall/level_2", 17, 15)));
		assertEquals(new Slot("town_hall/level_1", 0, 0), slots.get(0));
		assertEquals(new Slot("town_hall/level_2", 13 + GalleryLayout.GAP, 0), slots.get(1));
	}

	@Test
	void nextStructureStartsBelowTheDeepestOfTheRow() {
		List<Slot> slots = GalleryLayout.arrange(List.of(
			new Item("house/level_1", 9, 8),
			new Item("house/level_2", 11, 14),
			new Item("well/level_1", 5, 5)));
		assertEquals(new Slot("well/level_1", 0, 14 + GalleryLayout.GAP), slots.get(2));
	}

	@Test
	void itemsAreSortedByFolderThenName() {
		List<Slot> slots = GalleryLayout.arrange(List.of(
			new Item("b/level_2", 1, 1),
			new Item("a/level_1", 1, 1),
			new Item("b/level_1", 1, 1)));
		assertEquals(List.of("a/level_1", "b/level_1", "b/level_2"), slots.stream().map(Slot::id).toList());
	}

	@Test
	void folderIsThePartBeforeTheSlash() {
		assertEquals("train_station", GalleryLayout.folder("train_station/level_5"));
		assertEquals("gate", GalleryLayout.folder("gate"));
	}
}
