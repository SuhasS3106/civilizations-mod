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
import net.minecraft.nbt.ListTag;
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
	void namedMarkerBakesWithItsName() {
		CompoundTag baked = TemplateBaker.bake("ok.txt", List.of(
			"size 3 1 1",
			"key # minecraft:stone",
			"key S @staff",
			"key E @entrance",
			"layer 0",
			"ES#"));
		CompoundTag staff = baked.getListOrEmpty("blocks").getCompoundOrEmpty(1).getCompoundOrEmpty("nbt");
		assertEquals("minecraft:structure_block", staff.getStringOr("id", ""));
		assertEquals("staff", staff.getStringOr("metadata", ""));
	}

	private static String errorForKey(String state) {
		return assertThrows(IllegalArgumentException.class, () -> TemplateBaker.bake("bad.txt", List.of(
			"size 3 1 1",
			"key E @entrance",
			"key S " + state,
			"layer 0",
			"ES."))).getMessage();
	}

	@Test
	void rejectsEmptyMarkerName() {
		String message = errorForKey("@");
		assertTrue(message.startsWith("bad.txt:3:"), message);
		assertTrue(message.contains("lowercase letters"), message);
	}

	@Test
	void rejectsInvalidMarkerName() {
		String message = errorForKey("@Staff");
		assertTrue(message.startsWith("bad.txt:3:"), message);
		assertTrue(message.contains("lowercase letters"), message);
	}

	@Test
	void rejectsNamedMarkerWithEntranceSuffix() {
		String message = errorForKey("@staff @entrance");
		assertTrue(message.startsWith("bad.txt:3:"), message);
	}

	@Test
	void rejectsStaffMarkerOnRealBlock() {
		String message = errorForKey("minecraft:stone @staff");
		assertTrue(message.startsWith("bad.txt:3:"), message);
		assertTrue(message.contains("only @entrance"), message);
	}

	@Test
	void staffMarkerIsNotAnEntrance() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> TemplateBaker.bake("bad.txt",
			List.of("size 3 1 1", "key # minecraft:stone", "key S @staff", "layer 0", "S##")));
		assertTrue(e.getMessage().contains("exactly one"), e.getMessage());
	}

	@Test
	void bakesEntranceOnRealBlock() {
		CompoundTag baked = TemplateBaker.bake("ok.txt", List.of(
			"size 3 1 1",
			"key # minecraft:stone",
			"key S minecraft:oak_stairs[facing=north,half=bottom] @entrance",
			"layer 0",
			"S##"));
		ListTag blocks = baked.getListOrEmpty("blocks");
		CompoundTag entrance = blocks.getCompoundOrEmpty(0);
		String name = baked.getListOrEmpty("palette")
			.getCompoundOrEmpty(entrance.getIntOr("state", -1)).getStringOr("Name", "");
		assertEquals("minecraft:oak_stairs", name);
		assertEquals("entrance", entrance.getCompoundOrEmpty("nbt").getStringOr("metadata", ""));
		assertEquals(3, blocks.size());
	}

	@Test
	void oldEntranceFormStillBakesAsMarker() {
		CompoundTag baked = TemplateBaker.bake("ok.txt", source("E##"));
		CompoundTag entrance = baked.getListOrEmpty("blocks").getCompoundOrEmpty(0);
		assertEquals("minecraft:structure_block", entrance.getCompoundOrEmpty("nbt").getStringOr("id", ""));
	}

	@Test
	void rejectsEntranceInsideFootprint() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> TemplateBaker.bake("bad.txt",
			List.of("size 3 1 3", "key # minecraft:stone", "key E @entrance", "layer 0", "###", "#E#", "###")));
		assertTrue(e.getMessage().startsWith("bad.txt:6:"), e.getMessage());
		assertTrue(e.getMessage().contains("outer edge"), e.getMessage());
	}

	@Test
	void bakedFilesMatchSources() throws IOException {
		List<Path> sources;
		try (Stream<Path> walk = Files.walk(SOURCES)) {
			sources = walk.filter(PartsBaker::isTemplate).sorted().toList();
		}
		PartsBaker parts = new PartsBaker();
		assertTrue(!sources.isEmpty(), "no template sources");
		for (Path file : sources) {
			String relative = SOURCES.relativize(file).toString().replace('\\', '/');
			Path committed = BAKED.resolve(relative.substring(0, relative.length() - ".txt".length()) + ".nbt");
			CompoundTag expected = TemplateBaker.bakeWithParts(parts, relative, file);
			CompoundTag actual = NbtIo.readCompressed(committed, NbtAccounter.unlimitedHeap());
			assertEquals(expected, actual, relative + " differs from " + committed + "; run bakeTemplates");
		}
	}
}
