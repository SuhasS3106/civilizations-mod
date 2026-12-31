package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.Test;

class BackgroundTest {
	private static final Executor DIRECT = Runnable::run;
	private static final Executor STOPPED = task -> {
		throw new RejectedExecutionException("stopped");
	};

	private final List<String> answers = new ArrayList<>();

	private static String broken() {
		throw new IllegalStateException("no plan");
	}

	@Test
	void theResultGoesToTheAnswer() {
		Background.compute("The search", DIRECT, DIRECT, () -> "road", answers::add, "none");
		assertEquals(List.of("road"), answers);
	}

	@Test
	void aFailureGivesTheAnswerForAFailure() {
		Background.compute("The search", DIRECT, DIRECT, BackgroundTest::broken, answers::add, "none");
		assertEquals(List.of("none"), answers);
	}

	@Test
	void aStoppedWorkerGivesNoAnswerAndNoError() {
		assertDoesNotThrow(() ->
			Background.compute("The search", STOPPED, DIRECT, () -> "road", answers::add, "none"));
		assertEquals(List.of(), answers);
	}

	@Test
	void aStoppedServerGivesNoError() {
		assertDoesNotThrow(() ->
			Background.compute("The search", DIRECT, STOPPED, () -> "road", answers::add, "none"));
		assertEquals(List.of(), answers);
	}

	@Test
	void aFailureInTheAnswerIsNotAFailureOfTheWork() {
		assertThrows(IllegalStateException.class, () ->
			Background.compute("The search", DIRECT, DIRECT, () -> "road", answer -> {
				answers.add(answer);
				throw new IllegalStateException("the answer is broken");
			}, "none"));
		assertEquals(List.of("road"), answers);
	}
}
