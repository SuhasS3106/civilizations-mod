package io.github.suhass3106.civilizations.rules;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class RulesSelfTest {
	private static final String FLAT = "double flat(Vec3d a, Vec3d b) { return a.subtract(b).horizontalLength(); }";
	private static final String FAR = "boolean far(double x) { double y = x * 2; return y > 32; }";

	private static List<String> copies(String first, String second) {
		return CopiedMethodsTest.copies(Stream.concat(
			SourceTree.methods("A.java", "class A { " + first + " }").stream(),
			SourceTree.methods("B.java", "class B { " + second + " }").stream()).toList());
	}

	private static String failure(List<String> frozen, List<String> found) {
		return assertThrows(AssertionError.class, () -> Baseline.compare("list.txt", frozen, found, "Use the owner."))
			.getMessage();
	}

	@Test
	void aCopyWithOtherVariableNamesIsFound() {
		assertEquals(List.of("A#flat = B#distance"), copies(FLAT,
			"double distance(Vec3d first, Vec3d second) { return first.subtract(second).horizontalLength(); }"));
	}

	@Test
	void aDifferentCallIsNotACopy() {
		assertEquals(List.of(), copies(FLAT, FLAT.replace("horizontalLength", "length")));
	}

	@Test
	void aDifferentNumberIsNotACopy() {
		assertEquals(List.of("A#far = B#far"), copies(FAR, FAR.replace("y", "wide")));
		assertEquals(List.of(), copies(FAR, FAR.replace("32", "48")));
	}

	@Test
	void anOverrideIsNotACopy() {
		assertEquals(List.of(), copies("@Override " + FLAT, "@Override " + FLAT));
	}

	@Test
	void aShortMethodIsNotACopy() {
		assertEquals(List.of(), copies("int id() { return id; }", "int id() { return id; }"));
	}

	@Test
	void anEqualListPasses() {
		assertDoesNotThrow(() -> Baseline.compare("list.txt", List.of("a", "b"), List.of("a", "b"), "Use the owner."));
	}

	@Test
	void aNewLineFailsTheBaseline() {
		String message = failure(List.of("a"), List.of("a", "b"));
		assertTrue(message.contains("Use the owner.") && message.contains("\nb"), message);
	}

	@Test
	void aGroupWithFewerCopiesIsNotANewCopy() {
		String message = failure(List.of("A#x = B#x = C#x"), List.of("A#x = B#x"));
		assertFalse(message.contains("Use the owner."), message);
		assertTrue(message.contains("Make these lines") && message.contains("\nA#x = B#x = C#x -> A#x = B#x"), message);
	}

	@Test
	void aGroupWithADifferentCopyIsNew() {
		String message = failure(List.of("A#x = B#x"), List.of("A#x = C#x"));
		assertTrue(message.contains("Use the owner.") && message.contains("\nA#x = C#x"), message);
	}

	@Test
	void aLineThatIsGoneFailsTheBaseline() {
		String message = failure(List.of("a", "b"), List.of("a"));
		assertTrue(message.contains("Delete these lines from config/architecture/list.txt") && message.contains("\nb"),
			message);
	}
}
