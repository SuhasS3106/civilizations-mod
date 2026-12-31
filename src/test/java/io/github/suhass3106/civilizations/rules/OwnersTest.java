package io.github.suhass3106.civilizations.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class OwnersTest {
	private static final Pattern CODE = Pattern.compile("`([^`]+)`");

	static List<String> owners(List<String> lines) {
		List<String> found = new ArrayList<>();
		lines.stream().filter(line -> line.startsWith("| ") && line.contains("`")).forEach(line -> {
			String[] owner = {""};
			CODE.matcher(line.split("\\|")[2]).results().map(match -> match.group(1)).forEach(name -> {
				if (name.contains("/") || Character.isUpperCase(name.charAt(0))) {
					owner[0] = name;
					found.add(name);
				} else {
					found.add(owner[0] + "#" + name);
				}
			});
		});
		return found;
	}

	@Test
	void eachOwnerInTheListExists() throws IOException {
		Set<String> known = SourceTree.methods(SourceTree.MAIN, SourceTree.CLIENT).stream()
			.map(method -> method.owner() + "#" + method.name()).collect(Collectors.toSet());
		SourceTree.files(SourceTree.MAIN, SourceTree.CLIENT).forEach(file -> known.add(file.owner()));
		List<String> owners = owners(Files.readAllLines(Path.of("docs/owners.md")));
		assertTrue(owners.size() > 40, "found only " + owners.size() + " owners");
		assertEquals(List.of(), owners.stream().filter(owner -> !known.contains(owner)).toList(),
			"docs/owners.md names a class or a method that does not exist");
	}

	@Test
	void onlyTheColumnOfTheOwnersIsRead() {
		assertEquals(List.of("sim/Pos", "sim/Pos#column", "sim/Time"), owners(List.of(
			"| Question | Owner | Do not write |",
			"| Which `column`? | `sim/Pos` `column`, `sim/Time` | `24000` |",
			"A line with `code`.")));
	}

	@Test
	void anOwnerCanBeInTheFirstPackage() {
		assertEquals(List.of("CivIds", "CivIds#of"), owners(List.of("| Which ID? | `CivIds` `of` | A private `id` |")));
	}
}
