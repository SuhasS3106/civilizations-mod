package io.github.suhass3106.civilizations.sim.world;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DistrictKey {
	private static final Pattern RESOURCE = Pattern.compile("r:(-?\\d+):(-?\\d+):(\\d+)");

	public record ResourceId(int tileX, int tileZ, int index) {
	}

	private DistrictKey() {
	}

	public static String settlement(SiteKey key) {
		return key.text();
	}

	public static String resource(int tileX, int tileZ, int index) {
		return "r:" + tileX + ":" + tileZ + ":" + index;
	}

	public static String planted(int villageId) {
		return "v:" + villageId;
	}

	public static boolean isPlanted(String key) {
		return key != null && key.startsWith("v:");
	}

	public static int plantedVillage(String key) {
		return Integer.parseInt(key.substring(2));
	}

	public static boolean isResource(String key) {
		return key != null && key.startsWith("r:");
	}

	public static boolean isDeposit(String key) {
		return key != null && key.startsWith("d:");
	}

	public static boolean isClaimable(String key) {
		return isResource(key) || isDeposit(key);
	}

	public static Optional<ResourceId> parseResource(String key) {
		if (key == null) {
			return Optional.empty();
		}
		Matcher matcher = RESOURCE.matcher(key);
		if (!matcher.matches()) {
			return Optional.empty();
		}
		return Optional.of(new ResourceId(
			Integer.parseInt(matcher.group(1)),
			Integer.parseInt(matcher.group(2)),
			Integer.parseInt(matcher.group(3))
		));
	}
}
