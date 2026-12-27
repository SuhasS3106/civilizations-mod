package io.github.suhass3106.civilizations.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.tools.PartsBaker.Cell;
import io.github.suhass3106.civilizations.tools.PartsBaker.PartLine;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

class PartsBakerTest {
	private static final Path TEMPLATES = Path.of("src/main/templates");
	private static final Path NEW_SHAPES = Path.of("src/main/parts");
	private static final Path SHAPES = Path.of("src/main/resources/assets/civilizations/moving_part");
	private static final List<String> TOWER = List.of("size 3 3 3", "key # minecraft:stone", "key D minecraft:dirt",
		"key E minecraft:stone @entrance", "layer 0", "###", "###", "#E#", "layer 1", "...", ".D.", "...", "layer 2", "DDD",
		"...", "...");

	private static List<Path> templates() throws IOException {
		try (Stream<Path> walk = Files.walk(TEMPLATES)) {
			return walk.filter(PartsBaker::isTemplate).sorted().toList();
		}
	}

	private static Map<Cell, String> blocks(CompoundTag structure) {
		ListTag palette = structure.getListOrEmpty("palette");
		ListTag blocks = structure.getListOrEmpty("blocks");
		Map<Cell, String> all = new HashMap<>();
		for (int i = 0; i < blocks.size(); i++) {
			CompoundTag block = blocks.getCompoundOrEmpty(i);
			all.put(PartsBaker.cell(block), PartsBaker.state(palette.getCompoundOrEmpty(block.getIntOr("state", 0))));
		}
		return all;
	}

	private static void putBack(Map<Cell, String> blocks, PartLine part, JsonObject shape) {
		String anchor = blocks.remove(part.pivot());
		assertTrue(anchor.startsWith(PartsBaker.ANCHOR), anchor);
		JsonArray palette = shape.getAsJsonArray("palette");
		shape.getAsJsonArray("cut").forEach(element -> {
			JsonArray cell = element.getAsJsonArray();
			blocks.put(new Cell(part.pivot().x() + cell.get(0).getAsInt(), part.pivot().y() + cell.get(1).getAsInt(),
				part.pivot().z() + cell.get(2).getAsInt()), palette.get(cell.get(3).getAsInt()).getAsString());
		});
	}

	@Test
	void partAndStructureTogetherAreTheTemplateOfTheAuthor() throws IOException {
		PartsBaker baker = new PartsBaker();
		int parts = 0;
		for (Path file : templates()) {
			List<PartLine> lines = PartsBaker.partsOf(file);
			Map<Cell, String> author = blocks(TemplateBaker.bake(file.toString(), Files.readAllLines(file)));
			Map<Cell, String> structure = blocks(TemplateBaker.bakeWithParts(baker, file.toString(), file));
			for (PartLine line : lines) {
				if (line.isNewShape()) {
					assertTrue(structure.remove(line.pivot()).startsWith(PartsBaker.ANCHOR));
				} else {
					putBack(structure, line, baker.shapes().get(line.part()));
				}
				parts++;
			}
			assertEquals(author, structure, file.toString());
		}
		assertTrue(parts > 0);
	}

	@Test
	void shapeFilesMatchTheSources() throws IOException {
		PartsBaker baker = new PartsBaker();
		baker.readNewShapes(NEW_SHAPES);
		for (Path file : templates()) {
			TemplateBaker.bakeWithParts(baker, file.toString(), file);
		}
		for (Map.Entry<String, JsonObject> shape : baker.shapes().entrySet()) {
			Path committed = SHAPES.resolve(shape.getKey() + ".json");
			assertEquals(shape.getValue(), JsonParser.parseString(Files.readString(committed)),
				committed + " is old; run bakeTemplates");
		}
	}

	@Test
	void boxLeavesTheStructureAndTheAnchorStaysAtThePivot() {
		PartsBaker baker = new PartsBaker();
		CompoundTag baked = baker.apply("tower", TemplateBaker.bake("tower", TOWER),
			PartsBaker.parse("tower", List.of("part arm pivot 1 1 1 box 0 1 0 2 2 2")));
		Map<Cell, String> blocks = blocks(baked);
		assertEquals(10, blocks.size());
		assertEquals("civilizations:moving_part[facing=north,part=arm]", blocks.get(new Cell(1, 1, 1)));
		assertEquals(4, baker.shapes().get("arm").getAsJsonArray("cut").size());
	}

	@Test
	void emptyBoxAndTakenPivotFailWithTheNameOfThePart() {
		PartsBaker baker = new PartsBaker();
		List<PartLine> empty = PartsBaker.parse("tower", List.of("part arm pivot 0 1 0 box 0 1 0 0 1 0"));
		assertTrue(assertThrows(IllegalArgumentException.class,
			() -> baker.apply("tower", TemplateBaker.bake("tower", TOWER), empty)).getMessage().contains("arm"));
		List<PartLine> taken = PartsBaker.parse("tower", List.of("sound hum at 0 0 0 when working"));
		assertThrows(IllegalArgumentException.class,
			() -> baker.apply("tower", TemplateBaker.bake("tower", TOWER), taken));
		assertFalse(PartsBaker.isTemplate(Path.of("level_1.parts.txt")));
	}
}
