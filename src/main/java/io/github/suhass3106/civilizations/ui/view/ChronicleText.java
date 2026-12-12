package io.github.suhass3106.civilizations.ui.view;

import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChronicleText {
	private static final Pattern ID = Pattern.compile("civilizations:[a-z_]+");

	private ChronicleText() {
	}

	public static String format(String entry, Function<String, String> nameOf) {
		return ID.matcher(entry).replaceAll(match -> Matcher.quoteReplacement(nameOf.apply(match.group())));
	}
}
