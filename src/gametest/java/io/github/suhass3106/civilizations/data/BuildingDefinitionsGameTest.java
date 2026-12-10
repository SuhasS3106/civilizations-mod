package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class BuildingDefinitionsGameTest {
	private static final Set<String> SLICE_IDS = Set.of(
		"civilizations:town_hall",
		"civilizations:house",
		"civilizations:wheat_field",
		"civilizations:storehouse"
	);

	@GameTest(setupTicks = 0)
	public void sliceDefinitionsLoadFromTheDatapack(GameTestHelper context) {
		BuildingDefinitions definitions = CivServer.get(context.getLevel().getServer()).definitions();
		Set<String> ids = definitions.all().stream().map(BuildingDefinition::id).collect(Collectors.toSet());
		context.assertTrue(ids.containsAll(SLICE_IDS), "loaded definition ids: " + ids);
		context.assertTrue(definitions.get("civilizations:town_hall").orElseThrow().levels().size() == 2, "town hall has two levels");
		context.assertTrue(definitions.get("civilizations:missing").isEmpty(), "unknown id is empty");
		context.succeed();
	}
}
