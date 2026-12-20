package io.github.suhass3106.civilizations.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

public final class BuildingDefinitionsGameTest {
	private static final Set<String> SLICE_IDS = Set.of(
		"civilizations:town_hall",
		"civilizations:house",
		"civilizations:wheat_field",
		"civilizations:storehouse",
		"civilizations:warehouse",
		"civilizations:train_station",
		"civilizations:town_square"
	);

	private static BuildingDefinition definition(String id) {
		return new BuildingDefinition(id, "civic", List.of(new LevelDefinition("t", List.of(), List.of(), Effects.NONE)), 0);
	}

	private static Identifier key(String path) {
		return Identifier.fromNamespaceAndPath("civilizations", path);
	}

	@GameTest(setupTicks = 0)
	public void badFileIsSkipped(GameTestHelper context) {
		JsonElement bad = JsonParser.parseString(
			"{\"id\":\"civilizations:bad\",\"category\":\"c\",\"buffer\":-4,\"levels\":[{\"template\":\"t\"}]}");
		context.assertTrue(DefinitionCodecs.BUILDING.parse(JsonOps.INSTANCE, bad).error().isPresent(), "the bad file gives an error");
		BuildingDefinitions definitions = new BuildingDefinitions();
		definitions.apply(Map.of(key("good"), definition("civilizations:good")), null, null);
		context.assertTrue(definitions.get("civilizations:good").isPresent(), "the good file loads");
		context.assertTrue(definitions.get("civilizations:bad").isEmpty(), "the bad file is absent");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void idMismatchIsSkipped(GameTestHelper context) {
		BuildingDefinitions definitions = new BuildingDefinitions();
		definitions.apply(Map.of(
			key("good"), definition("civilizations:good"),
			key("other"), definition("civilizations:wrong")), null, null);
		context.assertTrue(definitions.get("civilizations:good").isPresent(), "the good file loads");
		context.assertTrue(definitions.get("civilizations:wrong").isEmpty(), "the mismatched id is absent");
		context.assertValueEqual(definitions.all().size(), 1, "definition count");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void idsAreInOrder(GameTestHelper context) {
		BuildingDefinitions definitions = new BuildingDefinitions();
		definitions.apply(Map.of(
			key("c"), definition("civilizations:c"),
			key("a"), definition("civilizations:a"),
			key("b"), definition("civilizations:b")), null, null);
		List<String> ids = definitions.all().stream().map(BuildingDefinition::id).toList();
		context.assertValueEqual(ids, List.of("civilizations:a", "civilizations:b", "civilizations:c"), "ids in order");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void everyLevelHasATemplate(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		for (String id : SLICE_IDS) {
			BuildingDefinition definition = civ.definitions().get(id).orElseThrow();
			for (LevelDefinition level : definition.levels()) {
				for (String template : level.templates()) {
					context.assertTrue(civ.templates().get(template, 0).isPresent(),
						"template " + template + " of " + definition.id() + " loads");
				}
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void sliceDefinitionsLoadFromTheDatapack(GameTestHelper context) {
		BuildingDefinitions definitions = CivServer.get(context.getLevel().getServer()).definitions();
		Set<String> ids = definitions.all().stream().map(BuildingDefinition::id).collect(Collectors.toSet());
		context.assertTrue(ids.containsAll(SLICE_IDS), "loaded definition ids: " + ids);
		context.assertTrue(definitions.get("civilizations:town_hall").orElseThrow().levels().size() == 5, "town hall has five levels");
		context.assertTrue(definitions.get("civilizations:train_station").orElseThrow().levels().size() == 5, "train station has five levels");
		context.assertTrue(definitions.get("civilizations:warehouse").orElseThrow().levels().size() == 5, "warehouse has five levels");
		context.assertTrue(definitions.get("civilizations:missing").isEmpty(), "unknown id is empty");
		context.succeed();
	}
}
