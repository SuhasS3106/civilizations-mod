package io.github.suhass3106.civilizations.sim.kingdom;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

public record Banner(int base, List<Layer> layers) {
	public record Layer(String pattern, int colour) {
	}

	public static final int MAX_LAYERS = 6;
	public static final int DEFAULT_ACCENT = 0xF7F7F7;
	public static final Banner EMPTY = new Banner(0xA6ACAF, List.of());
	public static final List<String> PATTERNS = List.of(
		"minecraft:stripe_top",
		"minecraft:stripe_bottom",
		"minecraft:stripe_center",
		"minecraft:cross",
		"minecraft:saltire",
		"minecraft:chevron_bottom",
		"minecraft:border",
		"minecraft:circle",
		"minecraft:rhombus",
		"minecraft:half_vertical",
		"minecraft:half_horizontal",
		"minecraft:diagonal_left",
		"minecraft:gradient"
	);

	public Banner {
		layers = List.copyOf(layers);
	}

	public static Banner fromSeed(long seed, int baseColour) {
		SplittableRandom random = new SplittableRandom(seed ^ 0x517CC1B727220A95L);
		int count = 1 + random.nextInt(2);
		List<Integer> palette = KingdomNames.palette();
		List<Layer> picked = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			String pattern = PATTERNS.get(random.nextInt(PATTERNS.size()));
			int colour = palette.get(random.nextInt(palette.size()));
			if (colour == (baseColour & 0xFFFFFF)) {
				colour = 0xF7F7F7;
			}
			picked.add(new Layer(pattern, colour));
		}
		return new Banner(baseColour & 0xFFFFFF, picked);
	}
}
