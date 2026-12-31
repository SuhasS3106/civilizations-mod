package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.sim.Ids;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GalleryLayout {
	public static final int GAP = 6;

	public record Item(String id, int width, int depth) {
	}

	public record Slot(String id, int x, int z) {
	}

	private GalleryLayout() {
	}

	public static List<Slot> arrange(List<Item> items) {
		List<Item> sorted = items.stream()
			.sorted(Comparator.comparing((Item item) -> Ids.folder(item.id())).thenComparing(Item::id))
			.toList();
		List<Slot> slots = new ArrayList<>();
		String row = null;
		int x = 0;
		int z = 0;
		int rowDepth = 0;
		for (Item item : sorted) {
			String folder = Ids.folder(item.id());
			if (row != null && !row.equals(folder)) {
				z += rowDepth + GAP;
				x = 0;
				rowDepth = 0;
			}
			row = folder;
			slots.add(new Slot(item.id(), x, z));
			x += item.width() + GAP;
			rowDepth = Math.max(rowDepth, item.depth());
		}
		return slots;
	}
}
