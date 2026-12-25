package io.github.suhass3106.civilizations.tools;

import io.github.suhass3106.civilizations.sim.Pos;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

public final class TemplateContract {
	public static final int PASSAGE_MIN_X = 2;
	public static final int PASSAGE_MAX_X = 6;
	public static final int PASSAGE_TOP = 5;

	public record Size(int x, int y, int z) {
	}

	public static final Map<String, Size> SIZES = Map.ofEntries(
		Map.entry("large_field/level_1", new Size(17, 2, 17)),
		Map.entry("wall/level_1", new Size(8, 6, 3)),
		Map.entry("wall_corner/level_1", new Size(5, 7, 5)),
		Map.entry("gate/level_1", new Size(9, 8, 3)),
		Map.entry("army_camp/level_1", new Size(27, 15, 27)),
		Map.entry("army_camp/level_2", new Size(27, 17, 27)),
		Map.entry("army_camp/level_3", new Size(27, 17, 27)),
		Map.entry("field_camp/level_1", new Size(15, 9, 15)),
		Map.entry("hospital/level_1", new Size(19, 18, 16)),
		Map.entry("supply_depot/level_1", new Size(19, 14, 17)),
		Map.entry("stable/level_1", new Size(21, 17, 15)),
		Map.entry("portal_guard/level_1", new Size(13, 27, 13)),
		Map.entry("portal_building/level_1", new Size(15, 17, 13)),
		Map.entry("nether_road_straight/level_1", new Size(7, 6, 8)),
		Map.entry("nether_road_corner/level_1", new Size(7, 6, 7)));

	private static final Path STRUCTURES = Path.of("src/main/resources/data/civilizations/structure");

	private TemplateContract() {
	}

	public static Optional<CompoundTag> structure(String name) {
		Path file = STRUCTURES.resolve(name + ".nbt");
		if (!Files.exists(file)) {
			return Optional.empty();
		}
		try {
			return Optional.of(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static Size size(CompoundTag structure) {
		ListTag size = structure.getListOrEmpty("size");
		return new Size(size.getIntOr(0, 0), size.getIntOr(1, 0), size.getIntOr(2, 0));
	}

	public static Pos position(CompoundTag block) {
		ListTag pos = block.getListOrEmpty("pos");
		return new Pos(pos.getIntOr(0, 0), pos.getIntOr(1, 0), pos.getIntOr(2, 0));
	}

	public static boolean solid(String blockName) {
		return !blockName.equals("minecraft:air") && !blockName.equals("minecraft:structure_void");
	}

	public static boolean inPassage(Pos pos) {
		return pos.y() <= PASSAGE_TOP && pos.x() >= PASSAGE_MIN_X && pos.x() <= PASSAGE_MAX_X;
	}
}
