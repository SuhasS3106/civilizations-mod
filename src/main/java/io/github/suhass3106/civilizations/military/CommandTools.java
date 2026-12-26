package io.github.suhass3106.civilizations.military;

public final class CommandTools {
	private CommandTools() {
	}

	public static String toolForEra(String eraId) {
		return switch (eraId) {
			case "medieval", "early" -> "horn";
			case "gunpowder", "musket" -> "horn_and_flags";
			case "industrial", "rifle" -> "field_telephone";
			case "modern", "world_war" -> "radio";
			default -> "data_link";
		};
	}
}
