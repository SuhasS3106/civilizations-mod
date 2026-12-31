package io.github.suhass3106.civilizations.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreeScanner;
import io.github.suhass3106.civilizations.rules.SourceTree.SourceFile;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.lang.model.element.Modifier;
import org.junit.jupiter.api.Test;

class SourceRulesTest {
	private static final long DAY = 24_000;
	private static final String OWNER_OF_TIME = "sim/Time";
	private static final Pattern COLLECTION = Pattern.compile("(java\\.util\\.(concurrent\\.)?)?\\w*(Map|Set|List|Deque|Queue)");
	private static final Pattern FACTORY = Pattern.compile("ConcurrentHashMap\\.newKeySet|Collections\\.synchronized\\w+");

	private static List<String> dayLiterals(SourceFile file) {
		List<String> found = new ArrayList<>();
		new TreeScanner<Void, Void>() {
			@Override
			public Void visitLiteral(LiteralTree literal, Void none) {
				if (literal.getValue() instanceof Number number && number.doubleValue() == DAY) {
					found.add(file.owner());
				}
				return null;
			}
		}.scan(file.unit(), null);
		return found;
	}

	private static List<String> staticCollections(SourceFile file) {
		List<String> found = new ArrayList<>();
		new TreeScanner<Void, Void>() {
			@Override
			public Void visitVariable(VariableTree variable, Void none) {
				if (variable.getModifiers().getFlags().contains(Modifier.STATIC) && isCollection(variable.getInitializer())) {
					found.add(file.owner() + "#" + variable.getName());
				}
				return super.visitVariable(variable, none);
			}
		}.scan(file.unit(), null);
		return found;
	}

	private static boolean isCollection(ExpressionTree value) {
		return switch (value) {
			case NewClassTree created -> COLLECTION.matcher(plain(created.getIdentifier())).matches();
			case MethodInvocationTree call -> FACTORY.matcher(call.getMethodSelect().toString()).matches();
			case null, default -> false;
		};
	}

	private static String plain(Tree type) {
		return (type instanceof ParameterizedTypeTree generic ? generic.getType() : type).toString();
	}

	private static List<SourceFile> sources() {
		return SourceTree.files(SourceTree.MAIN, SourceTree.CLIENT);
	}

	@Test
	void onlyTimeKnowsTheLengthOfADay() {
		Baseline.check("day-literals.txt",
			sources().stream().filter(file -> !file.owner().equals(OWNER_OF_TIME))
				.flatMap(file -> dayLiterals(file).stream()).sorted().toList(),
			"A new number 24000. Use sim.Time.DAY. docs/owners.md shows the owners.");
	}

	@Test
	void noStaticFieldKeepsTheDataOfAWorld() {
		Baseline.check("static-collections.txt",
			sources().stream().flatMap(file -> staticCollections(file).stream()).sorted().toList(),
			"A new static collection. It stays when the world closes. Put it into CivServer, which is new for each world.");
	}

	@Test
	void eachFormOfTheNumberIsFound() {
		SourceFile file = SourceTree.file("A.java",
			"class A { int a = 24000; long b = 24_000L; double c = 24000.0; int d = 2400; String e = \"24000\"; }");
		assertEquals(List.of("A", "A", "A"), dayLiterals(file));
	}

	@Test
	void changeableStaticCollectionsAreFound() {
		SourceFile file = SourceTree.file("A.java", """
			class A {
				static final Map<String, String> MAP = new HashMap<>();
				static final Set<String> KEYS = ConcurrentHashMap.newKeySet();
				static final Map<String, String> SAFE = Collections.synchronizedMap(new WeakHashMap<>());
				static final List<String> FIXED = List.of("a");
				final List<String> own = new ArrayList<>();
				static final Object LOCK = new Object();
				static Object late;
			}""");
		assertEquals(List.of("A#MAP", "A#KEYS", "A#SAFE"), staticCollections(file));
		assertEquals(0, Stream.of(file).flatMap(one -> dayLiterals(one).stream()).count());
	}
}
