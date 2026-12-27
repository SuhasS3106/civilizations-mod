package io.github.suhass3106.civilizations.military.siege;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public final class WallPrices {
	private static final String FILE = "/data/civilizations/wall_prices.json";
	private static final Map<String, List<Cost>> BY_TEMPLATE = load();

	private WallPrices() {
	}

	public static List<Cost> of(String templateId) {
		return BY_TEMPLATE.getOrDefault(templateId, List.of());
	}

	private static Map<String, List<Cost>> load() {
		try (InputStream file = WallPrices.class.getResourceAsStream(FILE)) {
			if (file == null) {
				throw new IllegalStateException("missing " + FILE);
			}
			return Codec.unboundedMap(Codec.STRING, DefinitionCodecs.COST.listOf()).parse(JsonOps.INSTANCE,
				JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8))).getOrThrow();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
