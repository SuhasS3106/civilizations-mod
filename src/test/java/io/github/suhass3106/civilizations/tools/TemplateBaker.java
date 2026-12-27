package io.github.suhass3106.civilizations.tools;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;

public final class TemplateBaker {
	public static final String ENTRANCE_KEY = "@entrance";
	public static final String ENTRANCE_METADATA = "entrance";
	private static final String ENTRANCE_STATE = "minecraft:structure_block[mode=data]";
	private static final String MARKED_SUFFIX = " " + ENTRANCE_KEY;
	private static final String MARKER_PREFIX = "@";
	private static final Pattern MARKER_NAME = Pattern.compile("[a-z]+");

	private enum Kind {
		BLOCK,
		MARKER,
		MARKED_BLOCK
	}

	private TemplateBaker() {
	}

	public static void main(String[] args) throws IOException {
		Path source = Path.of(args[0]);
		Path output = Path.of(args[1]);
		List<Path> files;
		try (Stream<Path> walk = Files.walk(source)) {
			files = walk.filter(PartsBaker::isTemplate).sorted().toList();
		}
		PartsBaker parts = new PartsBaker();
		parts.readNewShapes(Path.of(args[2]));
		for (Path file : files) {
			String relative = source.relativize(file).toString().replace('\\', '/');
			Path target = output.resolve(relative.substring(0, relative.length() - ".txt".length()) + ".nbt");
			Files.createDirectories(target.getParent());
			NbtIo.writeCompressed(bakeWithParts(parts, relative, file), target);
		}
		Path shapes = Path.of(args[3]);
		Files.createDirectories(shapes);
		for (Map.Entry<String, JsonObject> shape : parts.shapes().entrySet()) {
			Files.writeString(shapes.resolve(shape.getKey() + ".json"), shape.getValue() + "\n");
		}
	}

	static CompoundTag bakeWithParts(PartsBaker parts, String relative, Path file) throws IOException {
		return parts.apply(relative, bake(relative, Files.readAllLines(file)), PartsBaker.partsOf(file));
	}

	public static int dataVersion() {
		SharedConstants.tryDetectVersion();
		return SharedConstants.getCurrentVersion().dataVersion().version();
	}

	private static IllegalArgumentException error(String file, int line, String message) {
		return new IllegalArgumentException(file + ":" + line + ": " + message);
	}

	private static void requireValidMarker(String file, int line, String state) {
		if (state.startsWith(MARKER_PREFIX)) {
			if (!MARKER_NAME.matcher(state.substring(MARKER_PREFIX.length())).matches()) {
				throw error(file, line, "a marker needs a name of lowercase letters after '@'");
			}
			return;
		}
		String block = state.endsWith(MARKED_SUFFIX)
			? state.substring(0, state.length() - MARKED_SUFFIX.length()) : state;
		if (block.contains(" " + MARKER_PREFIX)) {
			throw error(file, line, "only " + ENTRANCE_KEY + " can follow a block state");
		}
	}

	public static CompoundTag bake(String file, List<String> lines) {
		int[] size = null;
		Map<Character, String> keys = new HashMap<>();
		Map<String, Integer> palette = new LinkedHashMap<>();
		List<int[]> placed = new ArrayList<>();
		List<Integer> placedState = new ArrayList<>();
		List<Kind> placedKind = new ArrayList<>();
		List<String> placedMetadata = new ArrayList<>();
		Set<String> filled = new HashSet<>();
		int[] entrancePos = null;
		int entranceLine = 0;
		int layer = -1;
		int row = 0;
		int entrances = 0;
		int lineNumber = 0;
		for (String raw : lines) {
			lineNumber++;
			String line = raw.stripTrailing();
			if (line.isBlank()) {
				continue;
			}
			if (line.startsWith("size ")) {
				String[] parts = line.split("\\s+");
				if (parts.length != 4) {
					throw error(file, lineNumber, "size needs three numbers");
				}
				size = new int[] {Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])};
			} else if (line.startsWith("key ")) {
				String[] parts = line.split("\\s+", 3);
				if (parts.length != 3 || parts[1].length() != 1 || parts[1].charAt(0) == '.') {
					throw error(file, lineNumber, "key needs one character other than '.' and a block state");
				}
				requireValidMarker(file, lineNumber, parts[2].trim());
				if (keys.put(parts[1].charAt(0), parts[2].trim()) != null) {
					throw error(file, lineNumber, "key '" + parts[1] + "' is defined twice");
				}
			} else if (line.startsWith("layer ")) {
				if (size == null) {
					throw error(file, lineNumber, "size must come before the first layer");
				}
				if (layer >= 0 && row != size[2]) {
					throw error(file, lineNumber, "layer " + layer + " has " + row + " rows, expected " + size[2]);
				}
				layer++;
				if (Integer.parseInt(line.substring("layer ".length()).trim()) != layer) {
					throw error(file, lineNumber, "layers must be numbered in order, expected " + layer);
				}
				row = 0;
			} else {
				if (layer < 0) {
					throw error(file, lineNumber, "a row must follow a layer line");
				}
				if (row >= size[2]) {
					throw error(file, lineNumber, "layer " + layer + " has more than " + size[2] + " rows");
				}
				if (line.length() != size[0]) {
					throw error(file, lineNumber, "row has " + line.length() + " characters, expected " + size[0]);
				}
				for (int x = 0; x < line.length(); x++) {
					char c = line.charAt(x);
					if (c == '.') {
						continue;
					}
					String state = keys.get(c);
					if (state == null) {
						throw error(file, lineNumber, "unknown character '" + c + "'");
					}
					boolean marker = state.startsWith(MARKER_PREFIX);
					boolean markedBlock = state.endsWith(MARKED_SUFFIX);
					String metadata = marker ? state.substring(MARKER_PREFIX.length()) : ENTRANCE_METADATA;
					boolean entrance = (marker && metadata.equals(ENTRANCE_METADATA)) || markedBlock;
					if (entrance) {
						entrances++;
						entrancePos = new int[] {x, layer, row};
						entranceLine = lineNumber;
					}
					String stored = marker ? ENTRANCE_STATE
						: markedBlock ? state.substring(0, state.length() - MARKED_SUFFIX.length()).trim() : state;
					if (!marker) {
						filled.add(x + "," + row);
					}
					placed.add(new int[] {x, layer, row});
					placedState.add(palette.computeIfAbsent(stored, s -> palette.size()));
					placedKind.add(marker ? Kind.MARKER : markedBlock ? Kind.MARKED_BLOCK : Kind.BLOCK);
					placedMetadata.add(metadata);
				}
				row++;
			}
		}
		if (size == null) {
			throw error(file, lineNumber, "size is missing");
		}
		if (layer + 1 != size[1] || row != size[2]) {
			throw error(file, lineNumber, "expected " + size[1] + " layers of " + size[2] + " rows, found "
				+ (layer + 1) + " layers");
		}
		if (entrances != 1) {
			throw error(file, lineNumber, "needs exactly one " + ENTRANCE_KEY + ", found " + entrances);
		}
		if (!onOuterEdge(size, filled, entrancePos[0], entrancePos[2])) {
			throw error(file, entranceLine, "the entrance must be on the outer edge of the building");
		}
		return assemble(size, palette, placed, placedState, placedKind, placedMetadata);
	}

	private static boolean onOuterEdge(int[] size, Set<String> filled, int x, int z) {
		int[][] sides = {{x + 1, z}, {x - 1, z}, {x, z + 1}, {x, z - 1}};
		for (int[] side : sides) {
			boolean outside = side[0] < 0 || side[0] >= size[0] || side[1] < 0 || side[1] >= size[2];
			if (outside || !filled.contains(side[0] + "," + side[1])) {
				return true;
			}
		}
		return false;
	}

	private static CompoundTag assemble(int[] size, Map<String, Integer> palette, List<int[]> placed,
			List<Integer> placedState, List<Kind> placedKind, List<String> placedMetadata) {
		CompoundTag root = new CompoundTag();
		root.put("size", intList(size));
		ListTag paletteTag = new ListTag();
		palette.keySet().forEach(state -> paletteTag.add(paletteEntry(state)));
		root.put("palette", paletteTag);
		ListTag blocks = new ListTag();
		for (int i = 0; i < placed.size(); i++) {
			CompoundTag block = new CompoundTag();
			block.put("pos", intList(placed.get(i)));
			block.putInt("state", placedState.get(i));
			if (placedKind.get(i) == Kind.MARKER) {
				CompoundTag nbt = new CompoundTag();
				nbt.putString("id", "minecraft:structure_block");
				nbt.putString("mode", "DATA");
				nbt.putString("metadata", placedMetadata.get(i));
				block.put("nbt", nbt);
			} else if (placedKind.get(i) == Kind.MARKED_BLOCK) {
				CompoundTag nbt = new CompoundTag();
				nbt.putString("metadata", ENTRANCE_METADATA);
				block.put("nbt", nbt);
			}
			blocks.add(block);
		}
		root.put("blocks", blocks);
		root.put("entities", new ListTag());
		root.putInt("DataVersion", dataVersion());
		return root;
	}

	private static ListTag intList(int[] values) {
		ListTag list = new ListTag();
		for (int value : values) {
			list.add(IntTag.valueOf(value));
		}
		return list;
	}

	private static CompoundTag paletteEntry(String state) {
		CompoundTag entry = new CompoundTag();
		int bracket = state.indexOf('[');
		entry.putString("Name", bracket < 0 ? state : state.substring(0, bracket));
		if (bracket >= 0) {
			CompoundTag properties = new CompoundTag();
			for (String pair : state.substring(bracket + 1, state.length() - 1).split(",")) {
				String[] kv = pair.split("=", 2);
				properties.putString(kv[0], kv[1]);
			}
			entry.put("Properties", properties);
		}
		return entry;
	}
}
