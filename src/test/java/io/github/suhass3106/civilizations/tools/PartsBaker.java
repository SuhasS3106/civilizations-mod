package io.github.suhass3106.civilizations.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;

public final class PartsBaker {
	public static final String PARTS_SUFFIX = ".parts.txt";
	public static final String ANCHOR = "civilizations:moving_part";
	private static final String TEMPLATE_SUFFIX = ".txt";
	private static final int BOX_NUMBERS = 6;

	public record Cell(int x, int y, int z) {
		private boolean isIn(int[] box) {
			return x >= box[0] && y >= box[1] && z >= box[2] && x <= box[3] && y <= box[4] && z <= box[5];
		}
	}

	public record PartLine(String part, Cell pivot, double[] offset, String facing, List<int[]> cut, List<int[]> copied) {
		public boolean isNewShape() {
			return cut.isEmpty() && copied.isEmpty();
		}
	}

	private final Map<String, JsonObject> shapes = new TreeMap<>();

	public Map<String, JsonObject> shapes() {
		return shapes;
	}

	public static boolean isTemplate(Path file) {
		return file.toString().endsWith(TEMPLATE_SUFFIX) && !file.toString().endsWith(PARTS_SUFFIX);
	}

	public static List<PartLine> partsOf(Path template) throws IOException {
		String name = template.getFileName().toString();
		Path parts = template.resolveSibling(name.substring(0, name.length() - TEMPLATE_SUFFIX.length()) + PARTS_SUFFIX);
		return Files.exists(parts) ? parse(parts.toString(), Files.readAllLines(parts)) : List.of();
	}

	public static List<PartLine> parse(String file, List<String> lines) {
		return lines.stream().filter(line -> !line.isBlank()).map(line -> parseLine(file, line.trim().split("\\s+"))).toList();
	}

	private static PartLine parseLine(String file, String[] words) {
		if (!words[0].equals("part") && !words[0].equals("sound")) {
			throw new IllegalArgumentException(file + ": a line must start with part or sound: " + words[0]);
		}
		Cell pivot = null;
		double[] offset = new double[3];
		String facing = "north";
		List<int[]> cut = new ArrayList<>();
		List<int[]> copied = new ArrayList<>();
		int i = 2;
		while (i < words.length) {
			switch (words[i]) {
				case "pivot", "at" -> {
					int[] place = numbers(words, i + 1, 3);
					pivot = new Cell(place[0], place[1], place[2]);
					i += 4;
				}
				case "offset" -> {
					offset = new double[] {Double.parseDouble(words[i + 1]), Double.parseDouble(words[i + 2]),
						Double.parseDouble(words[i + 3])};
					i += 4;
				}
				case "facing" -> {
					facing = words[i + 1];
					i += 2;
				}
				case "box" -> {
					cut.add(numbers(words, i + 1, BOX_NUMBERS));
					i += BOX_NUMBERS + 1;
				}
				case "copy" -> {
					copied.add(numbers(words, i + 1, BOX_NUMBERS));
					i += BOX_NUMBERS + 1;
				}
				case "when" -> i += 2;
				default -> throw new IllegalArgumentException(file + ": unknown word " + words[i]);
			}
		}
		if (pivot == null) {
			throw new IllegalArgumentException(file + ": the part " + words[1] + " has no pivot");
		}
		return new PartLine(words[1], pivot, offset, facing, cut, copied);
	}

	private static int[] numbers(String[] words, int from, int count) {
		int[] numbers = new int[count];
		for (int i = 0; i < count; i++) {
			numbers[i] = Integer.parseInt(words[from + i]);
		}
		return numbers;
	}

	public CompoundTag apply(String file, CompoundTag structure, List<PartLine> parts) {
		for (PartLine part : parts) {
			apply(file, structure, part);
		}
		return structure;
	}

	private void apply(String file, CompoundTag structure, PartLine part) {
		ListTag blocks = structure.getListOrEmpty("blocks");
		ListTag palette = structure.getListOrEmpty("palette");
		ListTag kept = new ListTag();
		Map<Cell, String> cut = new HashMap<>();
		Map<Cell, String> copied = new HashMap<>();
		boolean pivotIsFree = true;
		for (int i = 0; i < blocks.size(); i++) {
			CompoundTag block = blocks.getCompoundOrEmpty(i);
			Cell place = cell(block);
			String state = state(palette.getCompoundOrEmpty(block.getIntOr("state", 0)));
			if (part.cut().stream().anyMatch(place::isIn)) {
				if (block.contains("nbt")) {
					throw new IllegalArgumentException(file + ": the part " + part.part() + " cuts a marker at " + place);
				}
				cut.put(relative(place, part.pivot()), state);
				continue;
			}
			if (part.copied().stream().anyMatch(place::isIn)) {
				copied.put(relative(place, part.pivot()), state);
			}
			pivotIsFree &= !place.equals(part.pivot());
			kept.add(block);
		}
		if (!pivotIsFree) {
			throw new IllegalArgumentException(file + ": the pivot of " + part.part() + " is not free");
		}
		if (!part.isNewShape()) {
			if (cut.isEmpty()) {
				throw new IllegalArgumentException(file + ": the box of " + part.part() + " has no blocks");
			}
			keep(file, part.part(), shape(1, part.offset(), cut, copied));
		}
		CompoundTag anchor = new CompoundTag();
		ListTag place = new ListTag();
		place.add(IntTag.valueOf(part.pivot().x()));
		place.add(IntTag.valueOf(part.pivot().y()));
		place.add(IntTag.valueOf(part.pivot().z()));
		anchor.put("pos", place);
		anchor.putInt("state", palette.size());
		kept.add(anchor);
		palette.add(anchorState(part));
		structure.put("blocks", kept);
		structure.put("palette", palette);
	}

	private void keep(String file, String part, JsonObject shape) {
		JsonObject before = shapes.putIfAbsent(part, shape);
		if (before != null && !before.equals(shape)) {
			throw new IllegalArgumentException(file + ": the part " + part + " has two different shapes");
		}
	}

	private static CompoundTag anchorState(PartLine part) {
		CompoundTag state = new CompoundTag();
		state.putString("Name", ANCHOR);
		CompoundTag properties = new CompoundTag();
		properties.putString("facing", part.facing());
		properties.putString("part", part.part());
		state.put("Properties", properties);
		return state;
	}

	public static Cell cell(CompoundTag block) {
		ListTag place = block.getListOrEmpty("pos");
		return new Cell(place.getIntOr(0, 0), place.getIntOr(1, 0), place.getIntOr(2, 0));
	}

	private static Cell relative(Cell place, Cell pivot) {
		return new Cell(place.x() - pivot.x(), place.y() - pivot.y(), place.z() - pivot.z());
	}

	public static String state(CompoundTag entry) {
		String name = entry.getStringOr("Name", "");
		Optional<CompoundTag> properties = entry.getCompound("Properties");
		if (properties.isEmpty() || properties.get().isEmpty()) {
			return name;
		}
		return name + properties.get().keySet().stream().sorted()
			.map(key -> key + "=" + properties.get().getStringOr(key, ""))
			.collect(java.util.stream.Collectors.joining(",", "[", "]"));
	}

	private static JsonObject shape(double scale, double[] offset, Map<Cell, String> cut, Map<Cell, String> added) {
		List<String> palette = Stream.concat(cut.values().stream(), added.values().stream()).distinct().sorted().toList();
		JsonObject shape = new JsonObject();
		shape.addProperty("scale", scale);
		JsonArray move = new JsonArray();
		for (double value : offset) {
			move.add(value);
		}
		shape.add("offset", move);
		JsonArray names = new JsonArray();
		palette.forEach(names::add);
		shape.add("palette", names);
		shape.add("cut", cells(cut, palette));
		shape.add("added", cells(added, palette));
		return shape;
	}

	private static JsonArray cells(Map<Cell, String> cells, List<String> palette) {
		JsonArray all = new JsonArray();
		cells.entrySet().stream().sorted(Map.Entry.comparingByKey(java.util.Comparator.comparingInt(Cell::y)
			.thenComparingInt(Cell::z).thenComparingInt(Cell::x))).forEach(entry -> {
				JsonArray cell = new JsonArray();
				cell.add(entry.getKey().x());
				cell.add(entry.getKey().y());
				cell.add(entry.getKey().z());
				cell.add(palette.indexOf(entry.getValue()));
				all.add(cell);
			});
		return all;
	}

	public void readNewShapes(Path folder) throws IOException {
		if (!Files.isDirectory(folder)) {
			return;
		}
		try (Stream<Path> files = Files.list(folder)) {
			for (Path file : files.filter(PartsBaker::isTemplate).sorted().toList()) {
				String name = file.getFileName().toString();
				keep(name, name.substring(0, name.length() - TEMPLATE_SUFFIX.length()),
					newShape(Files.readAllLines(file)));
			}
		}
	}

	static JsonObject newShape(List<String> lines) {
		Map<Character, String> keys = new HashMap<>();
		Map<Cell, String> cells = new HashMap<>();
		double[] offset = new double[3];
		double scale = 1;
		Cell pivot = new Cell(0, 0, 0);
		int layer = -1;
		int row = 0;
		for (String line : lines.stream().filter(line -> !line.isBlank()).toList()) {
			String[] words = line.trim().split("\\s+");
			switch (words[0]) {
				case "scale" -> scale = Double.parseDouble(words[1]);
				case "offset" -> offset = new double[] {Double.parseDouble(words[1]), Double.parseDouble(words[2]),
					Double.parseDouble(words[3])};
				case "pivot" -> pivot = new Cell(Integer.parseInt(words[1]), Integer.parseInt(words[2]),
					Integer.parseInt(words[3]));
				case "key" -> keys.put(words[1].charAt(0), words[2]);
				case "layer" -> {
					layer++;
					row = 0;
				}
				default -> {
					readRow(line.stripTrailing(), keys, cells, new Cell(0, layer, row));
					row++;
				}
			}
		}
		Cell middle = pivot;
		Map<Cell, String> placed = new HashMap<>();
		cells.forEach((cell, state) -> placed.put(relative(cell, middle), state));
		return shape(scale, offset, Map.of(), placed);
	}

	private static void readRow(String line, Map<Character, String> keys, Map<Cell, String> cells, Cell start) {
		for (int x = 0; x < line.length(); x++) {
			char letter = line.charAt(x);
			if (letter != '.') {
				if (!keys.containsKey(letter)) {
					throw new IllegalArgumentException("unknown character '" + letter + "'");
				}
				cells.put(new Cell(x, start.y(), start.z()), keys.get(letter));
			}
		}
	}
}
