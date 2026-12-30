package io.github.suhass3106.civilizations.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ContainerLootBakerTest {
	private static final Path SOURCE = Path.of("src/main/loot/containers.txt");
	private static final Path TEMPLATES = Path.of("src/main/templates");
	private static final Path BAKED = Path.of("src/main/resources/data/civilizations/loot_table/containers");
	private static final int MOST_STACKS = 8;

	@Test
	void bakedFilesMatchTheSource() throws IOException {
		Map<Path, String> found = new TreeMap<>();
		try (Stream<Path> files = Files.walk(BAKED)) {
			for (Path file : files.filter(Files::isRegularFile).toList()) {
				found.put(BAKED.relativize(file), Files.readString(file).replace("\r\n", "\n"));
			}
		}
		assertEquals(ContainerLootBaker.files(SOURCE, TEMPLATES), found);
	}

	@Test
	void eachListHasABuildingWithStorage() throws IOException {
		assertEquals(ContainerLootBaker.levelsWithStorage(TEMPLATES).keySet(),
			ContainerLootBaker.read(Files.readAllLines(SOURCE)).keySet());
	}

	@Test
	void noListGivesMoreThanTheLimit() throws IOException {
		ContainerLootBaker.read(Files.readAllLines(SOURCE)).forEach((building, loot) -> {
			int chancePools = (loot.rare.isEmpty() ? 0 : 1) + (loot.guns.isEmpty() ? 0 : 1);
			assertTrue(loot.fewestStacks >= 1, building);
			assertTrue(ContainerLootBaker.MOST_USUAL_STACKS + chancePools <= MOST_STACKS, building);
		});
	}
}
