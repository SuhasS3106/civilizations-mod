package io.github.suhass3106.civilizations.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;

class TemplateBakerTest {
	private static final Path SOURCES = Path.of("src/main/templates");
	private static final Path BAKED = Path.of("src/main/resources/data/civilizations/structure");

	private static List<String> source(String... rows) {
		return List.of(
			"size 3 1 1",
			"key # minecraft:stone",
			"key E @entrance",
			"layer 0",
			rows[0]);
	}

	@Test
	void rejectsWrongRowLength() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
			() -> TemplateBaker.bake("bad.txt", source("#E")));
		assertTrue(e.getMessage().startsWith("bad.txt:5:"), e.getMessage());
	}

	@Test
	void rejectsMissingEntrance() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
			() -> TemplateBaker.bake("bad.txt", source("###")));
		assertTrue(e.getMessage().contains("exactly one"), e.getMessage());
	}

	@Test
	void rejectsTwoEntrances() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
			() -> TemplateBaker.bake("bad.txt", source("EE#")));
		assertTrue(e.getMessage().contains("found 2"), e.getMessage());
	}

	@Test
	void rejectsUnknownCharacter() {
		assertThrows(IllegalArgumentException.class, () -> TemplateBaker.bake("bad.txt", source("#x#")));
	}

	@Test
	void rejectsMissingLayer() {
		assertThrows(IllegalArgumentException.class, () -> TemplateBaker.bake("bad.txt", List.of(
			"size 3 2 1", "key E @entrance", "layer 0", "E..")));
	}

	@Test
	void bakesBlocksAndMarker() {
		CompoundTag baked = TemplateBaker.bake("ok.txt", source("#.E"));
		assertEquals(2, baked.getListOrEmpty("blocks").size());
		assertEquals(2, baked.getListOrEmpty("palette").size());
		CompoundTag marker = baked.getListOrEmpty("blocks").getCompoundOrEmpty(1);
		assertEquals("entrance", marker.getCompoundOrEmpty("nbt").getStringOr("metadata", ""));
	}

	@Test
	void bakedFilesMatchSources() throws IOException {
		List<Path> sources;
		try (Stream<Path> walk = Files.walk(SOURCES)) {
			sources = walk.filter(p -> p.toString().endsWith(".txt")).sorted().toList();
		}
		assertEquals(18, sources.size());
		for (Path file : sources) {
			String relative = SOURCES.relativize(file).toString().replace('\\', '/');
			Path committed = BAKED.resolve(relative.substring(0, relative.length() - ".txt".length()) + ".nbt");
			CompoundTag expected = TemplateBaker.bake(relative, Files.readAllLines(file));
			CompoundTag actual = NbtIo.readCompressed(committed, NbtAccounter.unlimitedHeap());
			assertEquals(expected, actual, relative + " differs from " + committed + "; run bakeTemplates");
		}
	}
}
