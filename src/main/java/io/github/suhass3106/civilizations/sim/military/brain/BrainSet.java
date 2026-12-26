package io.github.suhass3106.civilizations.sim.military.brain;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

public final class BrainSet {
	public static final BrainSet EMPTY = new BrainSet(Map.of());
	public static final double LONGEST_TRAINED_REACH = 40;

	public interface Files {
		Optional<InputStream> open(String name) throws IOException;
	}

	private final Map<String, Brain> brains;

	private BrainSet(Map<String, Brain> brains) {
		this.brains = Map.copyOf(brains);
	}

	public static BrainSet load(Files files, Consumer<String> log) {
		Map<String, Brain> found = new HashMap<>();
		for (BrainKind kind : BrainKind.values()) {
			for (BrainLevel level : BrainLevel.values()) {
				String name = kind.file(level);
				try {
					found.put(name, new Brain(level, read(files, name, level)));
				} catch (IOException | IllegalArgumentException problem) {
					log.accept("The brain " + name + " is not correct, its soldiers use the rules: " + problem.getMessage());
				}
			}
		}
		return new BrainSet(found);
	}

	private static Network read(Files files, String name, BrainLevel level) throws IOException {
		try (InputStream stream = files.open(name).orElseThrow(() -> new IOException("the file is missing"));
				DataInputStream input = new DataInputStream(new BufferedInputStream(stream))) {
			Network network = Network.read(input);
			if (!Arrays.equals(network.layers(), level.layers(Brain.OUTPUTS))) {
				throw new IOException("the layers are " + Arrays.toString(network.layers()));
			}
			return network;
		}
	}

	public Optional<Brain> of(BrainKind kind, BrainLevel level) {
		return Optional.ofNullable(brains.get(kind.file(level)));
	}
}
