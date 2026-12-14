package io.github.suhass3106.civilizations.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class LayerModelGenerator {
	private static final int MAX_LAYERS = 16;
	private static final String[] SIDES = {"north", "south", "west", "east"};

	private record Look(String block, String top, String side, String bottom, boolean tintedTop) {
	}

	private static final List<Look> LOOKS = List.of(
		new Look("ballast_layer", "minecraft:block/gravel", "minecraft:block/gravel", "minecraft:block/gravel", false),
		new Look("stone_brick_layer", "minecraft:block/stone_bricks", "minecraft:block/stone_bricks",
			"minecraft:block/stone_bricks", false),
		new Look("grass_layer", "minecraft:block/grass_block_top", "minecraft:block/dirt", "minecraft:block/dirt", true));

	private LayerModelGenerator() {
	}

	public static void main(String[] args) throws IOException {
		Path assets = Path.of(args[0]);
		for (Map.Entry<Path, String> file : files().entrySet()) {
			Path target = assets.resolve(file.getKey());
			Files.createDirectories(target.getParent());
			Files.writeString(target, file.getValue());
		}
	}

	public static Map<Path, String> files() {
		Map<Path, String> files = new LinkedHashMap<>();
		for (Look look : LOOKS) {
			files.put(Path.of("blockstates", look.block() + ".json"), blockstate(look.block()));
			for (int n = 1; n <= MAX_LAYERS; n++) {
				files.put(Path.of("models", "block", look.block() + "_" + n + ".json"), model(look, n));
			}
		}
		return files;
	}

	private static String blockstate(String block) {
		List<String> variants = new ArrayList<>();
		for (int n = 1; n <= MAX_LAYERS; n++) {
			variants.add("    \"layers=" + n + "\": {\n      \"model\": \"civilizations:block/" + block + "_" + n + "\"\n    }");
		}
		return "{\n  \"variants\": {\n" + String.join(",\n", variants) + "\n  }\n}\n";
	}

	private static String model(Look look, int n) {
		boolean full = n == MAX_LAYERS;
		List<String> faces = new ArrayList<>();
		faces.add(face("down", "[0, 0, 16, 16]", "#bottom", "down", false));
		faces.add(face("up", "[0, 0, 16, 16]", "#top", full ? "up" : null, look.tintedTop()));
		for (String side : SIDES) {
			faces.add(face(side, "[0, " + (MAX_LAYERS - n) + ", 16, 16]", "#side", full ? side : null, false));
		}
		return "{\n"
			+ "  \"parent\": \"minecraft:block/block\",\n"
			+ "  \"textures\": {\n"
			+ "    \"particle\": \"" + look.side() + "\",\n"
			+ "    \"top\": \"" + look.top() + "\",\n"
			+ "    \"side\": \"" + look.side() + "\",\n"
			+ "    \"bottom\": \"" + look.bottom() + "\"\n"
			+ "  },\n"
			+ "  \"elements\": [\n"
			+ "    {\n"
			+ "      \"from\": [0, 0, 0],\n"
			+ "      \"to\": [16, " + n + ", 16],\n"
			+ "      \"faces\": {\n"
			+ String.join(",\n", faces) + "\n"
			+ "      }\n"
			+ "    }\n"
			+ "  ]\n"
			+ "}\n";
	}

	private static String face(String direction, String uv, String texture, String cullface, boolean tinted) {
		StringBuilder text = new StringBuilder("        \"" + direction + "\": {\"uv\": " + uv + ", \"texture\": \""
			+ texture + "\"");
		if (cullface != null) {
			text.append(", \"cullface\": \"").append(cullface).append('"');
		}
		if (tinted) {
			text.append(", \"tintindex\": 0");
		}
		return text.append('}').toString();
	}
}
