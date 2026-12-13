package io.github.suhass3106.civilizations.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ThemeLintTest {
	private static final Path THEMES = Path.of("src/main/resources/assets/civilizations/themes");
	private static final Path CLIENT = Path.of("src/client/java/io/github/suhass3106/civilizations/client");
	private static final Pattern LITERAL_COLOUR = Pattern.compile("0x[0-9A-Fa-f]{6,8}|\"#[0-9A-Fa-f]{6,8}\"");
	private static final Pattern TOKEN_USE = Pattern.compile("colour\\(\"([a-z_]+)\"\\)");
	private static final Pattern TOKEN_DEF = Pattern.compile("\"([a-z_]+)\"\\s*:\\s*\"#");
	private static final Set<String> REQUIRED = Set.of("ink", "ink_muted", "positive", "negative", "accent",
		"surface");

	private static List<Path> screenSources() throws IOException {
		List<Path> files = new ArrayList<>();
		for (String dir : List.of("screen", "toast")) {
			Path root = CLIENT.resolve(dir);
			if (Files.isDirectory(root)) {
				try (Stream<Path> walk = Files.walk(root)) {
					walk.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
				}
			}
		}
		return files;
	}

	@Test
	void screensHaveNoLiteralColours() throws IOException {
		List<String> offenders = new ArrayList<>();
		for (Path file : screenSources()) {
			if (LITERAL_COLOUR.matcher(Files.readString(file)).find()) {
				offenders.add(file.toString());
			}
		}
		assertEquals(List.of(), offenders);
	}

	@Test
	void everyThemeDefinesTheRequiredTokens() throws IOException {
		try (Stream<Path> themes = Files.list(THEMES)) {
			for (Path theme : themes.filter(p -> p.toString().endsWith(".json")).toList()) {
				assertTrue(defined(Files.readString(theme)).containsAll(REQUIRED), theme.toString());
			}
		}
	}

	@Test
	void everyUsedTokenIsDefined() throws IOException {
		Set<String> defined = defined(Files.readString(THEMES.resolve("medieval.json")));
		Set<String> used = new TreeSet<>();
		for (Path file : screenSources()) {
			Matcher m = TOKEN_USE.matcher(Files.readString(file));
			while (m.find()) {
				used.add(m.group(1));
			}
		}
		assertTrue(defined.containsAll(used), used.toString());
	}

	private static Set<String> defined(String json) {
		Set<String> names = new TreeSet<>();
		Matcher m = TOKEN_DEF.matcher(json);
		while (m.find()) {
			names.add(m.group(1));
		}
		return names;
	}
}
