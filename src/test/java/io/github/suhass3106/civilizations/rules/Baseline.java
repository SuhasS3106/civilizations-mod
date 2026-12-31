package io.github.suhass3106.civilizations.rules;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class Baseline {
	private static final String FOLDER = "config/architecture/";

	private Baseline() {
	}

	static void check(String fileName, List<String> found, String advice) {
		compare(fileName, read(fileName), found, advice);
	}

	static void compare(String fileName, List<String> frozen, List<String> found, String advice) {
		List<String> added = without(found, frozen);
		if (!added.isEmpty()) {
			throw new AssertionError(advice + "\n" + String.join("\n", added));
		}
		List<String> gone = without(frozen, found);
		if (!gone.isEmpty()) {
			throw new AssertionError("Delete these lines from " + FOLDER + fileName + ":\n" + String.join("\n", gone));
		}
	}

	private static List<String> without(List<String> lines, List<String> others) {
		List<String> left = new ArrayList<>(lines);
		others.forEach(left::remove);
		return left;
	}

	private static List<String> read(String fileName) {
		try {
			return Files.readAllLines(Path.of(FOLDER + fileName)).stream().filter(line -> !line.isBlank()).toList();
		} catch (IOException broken) {
			throw new UncheckedIOException(broken);
		}
	}
}
