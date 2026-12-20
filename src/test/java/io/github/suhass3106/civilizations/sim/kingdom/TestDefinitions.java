package io.github.suhass3106.civilizations.sim.kingdom;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public final class TestDefinitions {
	private TestDefinitions() {
	}

	public static LevelDefinition level(Plot plot) {
		String path = "/data/civilizations/civ_building/" + plot.definitionId().replace("civilizations:", "") + ".json";
		try (InputStream in = TestDefinitions.class.getResourceAsStream(path)) {
			return DefinitionCodecs.BUILDING.parse(JsonOps.INSTANCE,
				JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))).getOrThrow()
				.level(plot.level()).orElseThrow();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
