package io.github.suhass3106.civilizations.sim.construction;

public final class BlockNames {
	private BlockNames() {
	}

	public static String id(String block) {
		int properties = block.indexOf('[');
		return properties < 0 ? block : block.substring(0, properties);
	}

	public static String layers(String block, int layers) {
		return block + "[layers=" + layers + "]";
	}
}
