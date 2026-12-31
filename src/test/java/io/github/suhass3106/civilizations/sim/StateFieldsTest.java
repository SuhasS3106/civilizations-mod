package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class StateFieldsTest {
	private static final Path SOURCES = Path.of("src/main/java");
	private static final Path SIM = SOURCES.resolve("io/github/suhass3106/civilizations/sim");
	private static final Pattern COPY = Pattern.compile("public \\w+ copy\\(\\)\\s*\\{");
	private static final Pattern CALL = Pattern.compile("\\b(\\w+)\\(");
	private static final Map<String, Set<String>> NOT_COMPARED = Map.of(
		"Army", Set.of("bodied", "waitsAtSea"),
		"Craft", Set.of("playerSeats", "partShields", "steered", "bodied", "burnedAt", "boostedWay", "charge",
			"startPlace"),
		"MilitaryState", Set.of("storm", "townEvents", "brainsForTests", "armiesOfTheLastTest"),
		"Soldier", Set.of("combat", "rides"),
		"Squad", Set.of("aboard", "rides"),
		"RailEdge", Set.of("splines", "jointsOnLanes"),
		"TrainState", Set.of("driverNotch"),
		"ExploredChunks", Set.of("revision"));
	private static final Map<String, Set<String>> NOT_COPIED = Map.of(
		"MilitaryState", Set.of("townEvents"),
		"TrainState", Set.of("driverNotch"),
		"ExploredChunks", Set.of("revision"));

	static List<Path> classesWithACopy() throws IOException {
		try (Stream<Path> files = Files.walk(SIM)) {
			return files.filter(file -> file.toString().endsWith(".java"))
				.filter(file -> COPY.matcher(read(file)).find()).sorted().toList();
		}
	}

	private static String read(Path file) {
		try {
			return Files.readString(file);
		} catch (IOException broken) {
			throw new IllegalStateException(file.toString(), broken);
		}
	}

	private static String name(Path file) {
		return file.getFileName().toString().replace(".java", "");
	}

	private static Class<?> type(Path file) throws ClassNotFoundException {
		String path = SOURCES.relativize(file).toString().replace(".java", "");
		return Class.forName(path.replace('\\', '.').replace('/', '.'));
	}

	private static String body(String source, String method) {
		Matcher start = Pattern.compile("\\b" + method + "\\([^)]*\\)\\s*\\{").matcher(source);
		StringBuilder bodies = new StringBuilder();
		while (start.find()) {
			int depth = 1;
			int end = start.end();
			while (depth > 0) {
				char next = source.charAt(end++);
				depth += next == '{' ? 1 : next == '}' ? -1 : 0;
			}
			bodies.append(source, start.end(), end);
		}
		return bodies.toString();
	}

	private static String withCalledMethods(String source, String method) {
		String own = body(source, method);
		StringBuilder all = new StringBuilder(own);
		CALL.matcher(own).results().map(call -> call.group(1)).distinct().filter(called -> !called.equals(method))
			.forEach(called -> all.append(body(source, called)));
		return all.toString();
	}

	private static Set<String> forgotten(Class<?> type, String body) {
		Set<String> forgotten = new TreeSet<>();
		Arrays.stream(type.getDeclaredFields())
			.filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
			.map(Field::getName)
			.filter(field -> !Pattern.compile("\\b" + field + "\\b").matcher(body).find())
			.forEach(forgotten::add);
		return forgotten;
	}

	@ParameterizedTest
	@MethodSource("classesWithACopy")
	void eachFieldIsCopied(Path file) throws ClassNotFoundException {
		Class<?> type = type(file);
		if (!type.isRecord()) {
			assertEquals(new TreeSet<>(NOT_COPIED.getOrDefault(name(file), Set.of())),
				forgotten(type, withCalledMethods(read(file), "copy")));
		}
	}

	@ParameterizedTest
	@MethodSource("classesWithACopy")
	void eachFieldIsCompared(Path file) throws ClassNotFoundException {
		Class<?> type = type(file);
		if (!type.isRecord()) {
			String source = read(file);
			assertEquals(new TreeSet<>(NOT_COMPARED.getOrDefault(name(file), Set.of())),
				forgotten(type, body(source, "equals") + body(source, "sameContent")));
		}
	}

	@Test
	void theTestSeesTheClasses() throws IOException {
		assertTrue(classesWithACopy().size() >= 20);
	}
}
