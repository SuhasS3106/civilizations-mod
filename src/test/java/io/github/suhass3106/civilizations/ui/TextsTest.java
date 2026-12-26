package io.github.suhass3106.civilizations.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import io.github.suhass3106.civilizations.client.screen.BuildingNames;
import io.github.suhass3106.civilizations.client.screen.section.GoodLabels;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class TextsTest {
	private static final Path LANG_FILE = Path.of("src/main/resources/assets/civilizations/lang/en_us.json");
	private static final Path DATA_DIR = Path.of("src/main/resources/data/civilizations");
	private static final List<Path> JAVA_ROOTS = List.of(Path.of("src/main/java"), Path.of("src/client/java"));
	private static final Pattern FULL_KEY = Pattern.compile("\"(civilizations\\.[a-z0-9_.]+)\"");
	private static final Pattern TRANSLATABLE_START = Pattern.compile(
		"Component\\.translatable(?:WithFallback)?\\(");
	private static final Pattern LITERAL_START = Pattern.compile("Component\\.literal\\(");
	private static final Pattern STRING_LITERAL = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"");
	private static final Pattern WORD = Pattern.compile("[A-Za-z]{3,}");
	private static final Pattern FORMAT_SPEC = Pattern.compile("%(?:(\\d+)\\$)?([%sd])|%.");
	private static final Pattern CONTRACTIONS = Pattern.compile(
		"(?i)\\b(don't|can't|won't|isn't|aren't|wasn't|weren't|hasn't|haven't|doesn't|didn't|"
			+ "couldn't|wouldn't|shouldn't|it's|that's|there's|what's|you're|we're|they're|i'm)\\b");
	private static final int BUTTON_MAX = 24;

	private static String scanParenContents(String source, int openParenIndex) {
		int depth = 1;
		boolean inString = false;
		boolean escape = false;
		int i = openParenIndex + 1;
		while (i < source.length() && depth > 0) {
			char c = source.charAt(i);
			if (escape) {
				escape = false;
			} else if (c == '\\' && inString) {
				escape = true;
			} else if (c == '"') {
				inString = !inString;
			} else if (!inString) {
				if (c == '(') {
					depth++;
				} else if (c == ')') {
					depth--;
				}
			}
			i++;
		}
		return source.substring(openParenIndex + 1, Math.max(openParenIndex + 1, i - 1));
	}

	private static List<String> splitTopLevelArgs(String args) {
		List<String> parts = new ArrayList<>();
		if (args.isBlank()) {
			return parts;
		}
		int depth = 0;
		boolean inString = false;
		boolean escape = false;
		int start = 0;
		for (int i = 0; i < args.length(); i++) {
			char c = args.charAt(i);
			if (escape) {
				escape = false;
			} else if (c == '\\' && inString) {
				escape = true;
			} else if (c == '"') {
				inString = !inString;
			} else if (!inString) {
				if (c == '(' || c == '[' || c == '{') {
					depth++;
				} else if (c == ')' || c == ']' || c == '}') {
					depth--;
				} else if (c == ',' && depth == 0) {
					parts.add(args.substring(start, i).trim());
					start = i + 1;
				}
			}
		}
		parts.add(args.substring(start).trim());
		return parts;
	}

	private static Map<String, String> loadLang() throws IOException {
		JsonObject obj = JsonParser.parseString(Files.readString(LANG_FILE)).getAsJsonObject();
		Map<String, String> map = new HashMap<>();
		for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
			map.put(entry.getKey(), entry.getValue().getAsString());
		}
		return map;
	}

	private static List<Path> javaFiles() throws IOException {
		List<Path> files = new ArrayList<>();
		for (Path root : JAVA_ROOTS) {
			if (!Files.exists(root)) {
				continue;
			}
			try (Stream<Path> walk = Files.walk(root)) {
				walk.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
			}
		}
		return files;
	}

	private static List<String> jsonIds(String folder) throws IOException {
		List<String> ids = new ArrayList<>();
		try (Stream<Path> list = Files.list(DATA_DIR.resolve(folder))) {
			list.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
				String name = p.getFileName().toString();
				ids.add(name.substring(0, name.length() - ".json".length()));
			});
		}
		return ids;
	}

	@Test
	void eachDataIdHasAName() throws IOException {
		Map<String, String> lang = loadLang();
		List<String> missing = new ArrayList<>();
		for (String id : jsonIds("civ_building")) {
			String key = "civilizations.building." + id;
			if (!lang.containsKey(key)) {
				missing.add(key);
			}
		}
		for (String id : jsonIds("civ_unit")) {
			String key = "civilizations.unit.civilizations." + id;
			if (!lang.containsKey(key)) {
				missing.add(key);
			}
		}
		for (String id : jsonIds("civ_strategy")) {
			String key = "civilizations.strategy." + id;
			if (!lang.containsKey(key)) {
				missing.add(key);
			}
		}
		for (String id : jsonIds("civ_era")) {
			String key = "civilizations.era." + id;
			if (!lang.containsKey(key)) {
				missing.add(key);
			}
		}
		try (Stream<Path> list = Files.list(DATA_DIR.resolve("civ_topic"))) {
			for (Path file : list.filter(p -> p.toString().endsWith(".json")).toList()) {
				JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				for (JsonElement element : root.getAsJsonArray("topics")) {
					String id = element.getAsJsonObject().get("id").getAsString();
					String key = "civilizations.topic." + id;
					if (!lang.containsKey(key)) {
						missing.add(key);
					}
				}
			}
		}
		for (String good : List.of(Goods.COINS, Goods.WOOD, Goods.ORE, Goods.METAL, Goods.POWDER, Goods.COAL,
				Goods.OIL, Goods.STEEL, Goods.FUEL, Goods.ELECTRONICS, Goods.WOOL, Goods.FABRIC, Goods.WATER,
				Goods.LIGHT_AMMUNITION, Goods.HEAVY_AMMUNITION, Goods.ENERGY, GoodLabels.FOOD)) {
			String shortId = good.substring(good.indexOf(':') + 1);
			String key = "civilizations.good." + shortId;
			if (!lang.containsKey(key)) {
				missing.add(key);
			}
		}
		assertEquals(List.of(), missing);
	}

	@Test
	void eachKeyInTheCodeExists() throws IOException {
		Map<String, String> lang = loadLang();
		List<String> missing = new ArrayList<>();
		for (Path file : javaFiles()) {
			String source = Files.readString(file);
			Matcher matcher = FULL_KEY.matcher(source);
			while (matcher.find()) {
				String key = matcher.group(1);
				if (!key.endsWith(".") && !lang.containsKey(key)) {
					missing.add(file.getFileName() + ": " + key);
				}
			}
		}
		assertEquals(List.of(), missing);
	}

	@Test
	void noFixedEnglishTexts() throws IOException {
		List<String> found = new ArrayList<>();
		for (Path file : javaFiles()) {
			String source = Files.readString(file);
			Matcher call = LITERAL_START.matcher(source);
			while (call.find()) {
				String args = scanParenContents(source, call.end() - 1);
				Matcher str = STRING_LITERAL.matcher(args);
				while (str.find()) {
					String text = str.group(1);
					if (WORD.matcher(text).find()) {
						found.add(file.getFileName() + ": \"" + text + "\"");
					}
				}
			}
		}
		assertEquals(List.of(), found);
	}

	@Test
	void placeholdersAgree() throws IOException {
		Map<String, String> lang = loadLang();
		List<String> problems = new ArrayList<>();
		Map<String, Integer> expectedArgs = new HashMap<>();
		for (Map.Entry<String, String> entry : lang.entrySet()) {
			String value = entry.getValue();
			Matcher m = FORMAT_SPEC.matcher(value);
			int positional = 0;
			int maxIndex = 0;
			while (m.find()) {
				String whole = m.group(0);
				if (whole.equals("%%")) {
					continue;
				}
				if (m.group(2) == null) {
					problems.add("bad specifier in " + entry.getKey() + ": " + whole);
					continue;
				}
				if (m.group(1) != null) {
					maxIndex = Math.max(maxIndex, Integer.parseInt(m.group(1)));
				} else {
					positional++;
				}
			}
			expectedArgs.put(entry.getKey(), Math.max(positional, maxIndex));
		}
		for (Path file : javaFiles()) {
			String source = Files.readString(file);
			Matcher call = TRANSLATABLE_START.matcher(source);
			while (call.find()) {
				String inner = scanParenContents(source, call.end() - 1);
				List<String> args = splitTopLevelArgs(inner);
				if (args.isEmpty()) {
					continue;
				}
				String first = args.get(0);
				if (!(first.startsWith("\"") && first.endsWith("\""))) {
					continue;
				}
				String key = first.substring(1, first.length() - 1);
				if (!expectedArgs.containsKey(key)) {
					continue;
				}
				int needed = expectedArgs.get(key);
				boolean isFallback = source.substring(call.start(), call.end()).contains("WithFallback");
				int supplied = args.size() - 1 - (isFallback ? 1 : 0);
				if (supplied != needed) {
					problems.add(file.getFileName() + ": " + key + " expects " + needed + " args, got " + supplied);
				}
			}
		}
		assertEquals(List.of(), problems);
	}

	@Test
	void noTextIsEmptyOrTwice() throws IOException {
		String raw = Files.readString(LANG_FILE);
		Set<String> seen = new HashSet<>();
		List<String> duplicates = new ArrayList<>();
		List<String> empty = new ArrayList<>();
		try (JsonReader reader = new JsonReader(new StringReader(raw))) {
			reader.beginObject();
			while (reader.peek() != JsonToken.END_OBJECT) {
				String key = reader.nextName();
				String value = reader.nextString();
				if (!seen.add(key)) {
					duplicates.add(key);
				}
				if (value.isBlank()) {
					empty.add(key);
				}
			}
			reader.endObject();
		}
		assertEquals(List.of(), duplicates);
		assertEquals(List.of(), empty);
	}

	@Test
	void textsAreSimpleEnglish() throws IOException {
		Map<String, String> lang = loadLang();
		List<String> violations = new ArrayList<>();
		for (Map.Entry<String, String> entry : lang.entrySet()) {
			if (CONTRACTIONS.matcher(entry.getValue()).find()) {
				violations.add("contraction in " + entry.getKey() + ": " + entry.getValue());
			}
			if (entry.getKey().matches(".*\\.(button|action)(\\.|$)")
					&& entry.getValue().length() > BUTTON_MAX) {
				violations.add("long button/action " + entry.getKey() + ": " + entry.getValue().length());
			}
		}
		assertEquals(List.of(), violations);
	}

	@Test
	void unknownIdShowsAReadableName() {
		assertEquals("Stone mill", BuildingNames.readable("pack:stone_mill"));
		assertEquals("Stone mill", BuildingNames.of("pack:stone_mill").getString());
		assertEquals("Stone mill", GoodLabels.readable("pack:stone_mill"));
		assertEquals("Stone mill", ReadableIds.of("pack:stone_mill"));
		assertEquals("Stone mill", ReadableIds.unit("pack:stone_mill").getString());
	}
}
