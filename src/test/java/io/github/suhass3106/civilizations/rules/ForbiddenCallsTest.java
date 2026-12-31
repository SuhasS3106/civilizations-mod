package io.github.suhass3106.civilizations.rules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import io.github.suhass3106.civilizations.rules.bad.AsksForAChunk;
import io.github.suhass3106.civilizations.rules.bad.MeasuresADistance;
import io.github.suhass3106.civilizations.rules.bad.StartsWork;
import io.github.suhass3106.civilizations.rules.bad.sim.ReadsTheClock;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ForbiddenCallsTest {
	private static final String ROOT = "io.github.suhass3106.civilizations.";
	private static final Set<String> CHUNK_CALLS =
		Set.of("getChunkNow", "hasChunk", "hasChunkAt", "hasChunksAt", "isLoaded");

	private static final ArchRule THE_CORE_READS_NO_CLOCK = noClasses()
		.that().resideInAPackage("..sim..").and().doNotHaveFullyQualifiedName(ROOT + "sim.Simulation")
		.should().accessTargetWhere(calls("java.lang.System", "nanoTime", "currentTimeMillis"))
		.because("the speed of the computer must not change the world, see docs/owners.md");

	private static final ArchRule ONLY_BACKGROUND_STARTS_WORK = noClasses()
		.that().doNotHaveFullyQualifiedName(ROOT + "world.Background").and().resideOutsideOfPackage("..mixin..")
		.should().accessTargetWhere(calls("java.util.concurrent.CompletableFuture", "supplyAsync", "runAsync")
			.or(target("start a pool", access -> access.getTargetOwner().getName().equals("java.util.concurrent.Executors"))))
		.because("work that fails must give a message, use world.Background, see docs/owners.md");

	private static final ArchRule ONLY_VECTORS_MEASURE_DISTANCE = noClasses()
		.that().doNotHaveFullyQualifiedName(ROOT + "sim.rail.Vec3d").and().doNotHaveFullyQualifiedName(ROOT + "sim.Pos")
		.should().accessTargetWhere(calls("java.lang.Math", "sqrt", "hypot"))
		.because("use the distance methods of Vec3d or Pos, see docs/owners.md");

	private static final ArchRule ONLY_LOADED_LAND_ASKS_FOR_CHUNKS = noClasses()
		.that().doNotHaveFullyQualifiedName(ROOT + "world.LoadedLand")
		.should().accessTargetWhere(target("ask Minecraft for a loaded chunk", access ->
			access.getTargetOwner().getName().startsWith("net.minecraft.") && CHUNK_CALLS.contains(access.getName())))
		.because("use world.LoadedLand, see docs/owners.md");

	private static JavaClasses mod;

	private static DescribedPredicate<JavaAccess<?>> calls(String owner, String... names) {
		Set<String> forbidden = Set.of(names);
		return target("call " + owner + " " + String.join(" or ", names), access ->
			access.getTargetOwner().getName().equals(owner) && forbidden.contains(access.getName()));
	}

	private static DescribedPredicate<JavaAccess<?>> target(String description,
			java.util.function.Predicate<JavaAccess<?>> test) {
		return DescribedPredicate.describe(description, test);
	}

	static Stream<Arguments> rules() {
		return Stream.of(
			Arguments.of(THE_CORE_READS_NO_CLOCK, ReadsTheClock.class),
			Arguments.of(ONLY_BACKGROUND_STARTS_WORK, StartsWork.class),
			Arguments.of(ONLY_VECTORS_MEASURE_DISTANCE, MeasuresADistance.class),
			Arguments.of(ONLY_LOADED_LAND_ASKS_FOR_CHUNKS, AsksForAChunk.class));
	}

	@BeforeAll
	static void readTheMod() {
		mod = new ClassFileImporter().importPaths(Path.of("build/classes/java/main"), Path.of("build/classes/java/client"));
		assertTrue(mod.size() > 1_000, "found only " + mod.size() + " classes");
		assertTrue(mod.contain(ROOT + "client.theme.Theme"), "the client classes are missing");
	}

	@ParameterizedTest
	@MethodSource("rules")
	void noNewForbiddenCall(ArchRule rule, Class<?> bad) {
		FreezingArchRule.freeze(rule).check(mod);
	}

	@ParameterizedTest
	@MethodSource("rules")
	void theRuleFindsABadClass(ArchRule rule, Class<?> bad) {
		assertThrows(AssertionError.class, () -> rule.check(new ClassFileImporter().importClasses(bad)));
	}

	@Test
	void aNewCallFailsAlsoWhenOldCallsAreFrozen() {
		ArchRule frozen = FreezingArchRule.freeze(ONLY_VECTORS_MEASURE_DISTANCE);
		assertDoesNotThrow(() -> frozen.check(mod));
		JavaClasses withABadClass = new ClassFileImporter().importPaths(Path.of("build/classes/java/main"),
			Path.of("build/classes/java/client"), Path.of("build/classes/java/test/io/github/suhass3106/civilizations/rules/bad"));
		assertThrows(AssertionError.class, () -> frozen.check(withABadClass));
	}
}
