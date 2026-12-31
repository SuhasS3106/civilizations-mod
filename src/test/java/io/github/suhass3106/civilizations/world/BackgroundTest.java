package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.util.thread.BlockableEventLoop;
import org.junit.jupiter.api.Test;

class BackgroundTest {
	private static final Executor DIRECT = Runnable::run;
	private static final Executor STOPPED = task -> {
		throw new RejectedExecutionException("stopped");
	};

	private final List<String> answers = new ArrayList<>();
	private final TestServer server = new TestServer();

	private static String broken() {
		throw new IllegalStateException("no plan");
	}

	@Test
	void theResultGoesToTheAnswer() {
		Background.compute("The search", DIRECT, server, () -> "road", answers::add, "none");
		assertEquals(List.of(), answers);
		server.tick();
		assertEquals(List.of("road"), answers);
	}

	@Test
	void aFailureGivesTheAnswerForAFailure() {
		Background.compute("The search", DIRECT, server, BackgroundTest::broken, answers::add, "none");
		server.tick();
		assertEquals(List.of("none"), answers);
	}

	@Test
	void aStoppedWorkerGivesNoAnswerAndNoError() {
		assertDoesNotThrow(() ->
			Background.compute("The search", STOPPED, server, () -> "road", answers::add, "none"));
		server.tick();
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
	void aStoppedServerGetsNoAnswer() {
		server.stopped = true;
		assertDoesNotThrow(() ->
			Background.compute("The search", DIRECT, server, () -> "road", answers::add, "none"));
		server.tick();
		assertEquals(List.of(), answers);
	}

	@Test
	void aFailureInTheAnswerIsNotAFailureOfTheWork() {
		Background.compute("The search", DIRECT, server, () -> "road", answer -> {
			answers.add(answer);
			throw new IllegalStateException("the answer is broken");
		}, "none");
		assertDoesNotThrow(server::tick);
		assertEquals(List.of("road"), answers);
	}

	private static final class TestServer extends BlockableEventLoop<Runnable> {
		private boolean stopped;

		private TestServer() {
			super("test server", true);
		}

		private void tick() {
			runAllTasks();
		}

		@Override
		public Runnable wrapRunnable(Runnable task) {
			return task;
		}

		@Override
		protected boolean shouldRun(Runnable task) {
			return true;
		}

		@Override
		protected Thread getRunningThread() {
			return Thread.currentThread();
		}

		@Override
		public boolean scheduleExecutables() {
			return !stopped;
		}

		@Override
		public void executeIfPossible(Runnable task) {
			if (stopped) {
				throw new RejectedExecutionException("Server already shutting down");
			}
			super.executeIfPossible(task);
		}
	}
}
