package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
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
	void aThreadOfAPoolDoesNotKeepTheGameOpen() throws Exception {
		try (ExecutorService pool = Background.pool("civilizations-test", 1, Thread.MIN_PRIORITY)) {
			Thread worker = pool.submit(Thread::currentThread).get();
			assertEquals("civilizations-test-1", worker.getName());
			assertEquals(Thread.MIN_PRIORITY, worker.getPriority());
			assertTrue(worker.isDaemon());
		}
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
