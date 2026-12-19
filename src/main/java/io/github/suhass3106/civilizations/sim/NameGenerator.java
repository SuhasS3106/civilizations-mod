package io.github.suhass3106.civilizations.sim;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.SplittableRandom;

public final class NameGenerator {
	private static final List<String> NAMES = load("medieval");

	private final long seed;

	public NameGenerator(long seed) {
		this.seed = seed;
	}

	public String forCitizen(int citizenId) {
		return NAMES.get(new SplittableRandom(seed * 31 + citizenId).nextInt(NAMES.size()));
	}

	public static List<String> load(String list) {
		String resource = "/data/civilizations/names/" + list + ".txt";
		try (InputStream in = NameGenerator.class.getResourceAsStream(resource)) {
			if (in == null) {
				throw new IllegalStateException("missing " + resource);
			}
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
				List<String> names = reader.lines().map(String::strip).filter(s -> !s.isEmpty()).toList();
				if (names.isEmpty()) {
					throw new IllegalStateException("empty " + resource);
				}
				return names;
			}
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
