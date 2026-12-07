package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CoreIsolationTest {
	private static final Path SIM = Path.of("src/main/java/io/github/suhass3106/civilizations/sim");

	@Test
	void simCoreHasNoMinecraftImports() throws IOException {
		assertTrue(Files.isDirectory(SIM));
		List<String> offenders;
		try (Stream<Path> files = Files.walk(SIM)) {
			offenders = files.filter(p -> p.toString().endsWith(".java"))
				.filter(CoreIsolationTest::importsGame)
				.map(Path::toString)
				.toList();
		}
		assertEquals(List.of(), offenders);
	}

	private static boolean importsGame(Path file) {
		try {
			String text = Files.readString(file);
			return text.contains("import net.minecraft")
				|| text.contains("import com.mojang")
				|| text.contains("import net.fabricmc");
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
