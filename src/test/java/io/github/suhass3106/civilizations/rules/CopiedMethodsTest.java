package io.github.suhass3106.civilizations.rules;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.rules.SourceTree.Method;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CopiedMethodsTest {
	private static final int SMALLEST_COPY = 8;
	private static final String ADVICE = """
		A new copy of a method. Call the method that exists. docs/owners.md shows the owner.
		If no class owns it, make one owner and move both users to it in this change.""";

	static List<String> copies(List<Method> methods) {
		return methods.stream()
			.filter(method -> method.nodes() >= SMALLEST_COPY)
			.collect(Collectors.groupingBy(Method::shape)).values().stream()
			.filter(group -> group.stream().map(Method::owner).distinct().count() > 1)
			.map(group -> group.stream().map(method -> method.owner() + "#" + method.name()).distinct().sorted()
				.collect(Collectors.joining(Baseline.MEMBERS)))
			.sorted()
			.toList();
	}

	@Test
	void noNewCopies() {
		List<Method> methods = SourceTree.methods(SourceTree.MAIN, SourceTree.CLIENT);
		assertTrue(methods.size() > 5_000, "found only " + methods.size() + " methods");
		Baseline.check("copied-methods.txt", copies(methods), ADVICE);
	}
}
