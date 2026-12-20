package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import java.util.List;
import java.util.SplittableRandom;

public final class KingdomNames {
	private static final List<String> KINGDOMS = NameGenerator.load("kingdoms");
	private static final List<String> SETTLEMENTS = NameGenerator.load("settlements");
	private static final int[] COLOURS = {
		0xC0392B, 0x2E86C1, 0x28B463, 0xF1C40F,
		0x8E44AD, 0xE67E22, 0x17A589, 0xD98CB3,
		0x1F3A93, 0x9ACD32, 0x873600, 0x5DADE2,
		0xF5B7B1, 0x5B2C6F, 0x7D8A2E, 0xA6ACAF
	};
	private static final int COLOURS_ACROSS = 4;

	private KingdomNames() {
	}

	public static int colour(int cellX, int cellZ) {
		return COLOURS[Math.floorMod(cellX, COLOURS_ACROSS) * COLOURS_ACROSS + Math.floorMod(cellZ, COLOURS_ACROSS)];
	}

	public static List<Integer> palette() {
		List<Integer> all = new java.util.ArrayList<>(COLOURS.length);
		for (int c : COLOURS) {
			all.add(c);
		}
		return List.copyOf(all);
	}

	public static String kingdom(CivWorldState state, long seed) {
		int first = new SplittableRandom(seed).nextInt(KINGDOMS.size());
		for (int i = 0; i < KINGDOMS.size(); i++) {
			String name = KINGDOMS.get((first + i) % KINGDOMS.size());
			if (state.kingdoms.stream().noneMatch(k -> k.name.equals(name))) {
				return name;
			}
		}
		return KINGDOMS.get(first);
	}

	public static String settlement(long seed) {
		return SETTLEMENTS.get(new SplittableRandom(seed).nextInt(SETTLEMENTS.size()));
	}
}
