package io.github.suhass3106.civilizations.sim.world;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record SiteKey(int cellX, int cellZ, int index) {
	private static final Pattern TEXT = Pattern.compile("s:(-?\\d+):(-?\\d+):(\\d+)");

	public String text() {
		return "s:" + cellX + ":" + cellZ + ":" + index;
	}

	public static SiteKey parse(String text) {
		Matcher matcher = TEXT.matcher(text);
		if (!matcher.matches()) {
			throw new IllegalArgumentException("not a site key: " + text);
		}
		return new SiteKey(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
			Integer.parseInt(matcher.group(3)));
	}
}
