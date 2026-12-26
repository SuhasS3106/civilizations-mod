package io.github.suhass3106.civilizations.sim.research;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ResearchLadderTest {
	private static final Path DATA = Path.of("src/main/resources/data/civilizations");

	private static JsonElement read(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file));
	}

	private static int levels(String building) throws IOException {
		Path file = DATA.resolve("civ_building/" + building.substring(building.indexOf(':') + 1) + ".json");
		return read(file).getAsJsonObject().getAsJsonArray("levels").size();
	}

	private static List<Path> topicFiles() throws IOException {
		try (Stream<Path> files = Files.list(DATA.resolve("civ_topic"))) {
			return files.sorted().toList();
		}
	}

	@Test
	void everyTopicHasABuildingLevelThatOpensIt() throws IOException {
		List<String> closed = new ArrayList<>();
		for (Path file : topicFiles()) {
			for (JsonElement entry : read(file).getAsJsonObject().getAsJsonArray("topics")) {
				int wanted = entry.getAsJsonObject().get("library").getAsInt();
				if (levels(Knowledge.ladderBuilding(wanted)) < Knowledge.ladderLevel(wanted)) {
					closed.add(entry.getAsJsonObject().get("id").getAsString());
				}
			}
		}
		assertEquals(List.of(), closed);
	}
}
