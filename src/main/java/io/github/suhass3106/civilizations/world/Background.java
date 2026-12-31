package io.github.suhass3106.civilizations.world;

import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Background {
	private static final Logger LOGGER = LoggerFactory.getLogger(Background.class);

	private Background() {
	}

	public static <T> void compute(String what, Executor worker, Executor answers, Supplier<T> work,
			Consumer<T> then, T afterFailure) {
		submit(what, worker, () -> {
			T result = result(what, work, afterFailure);
			submit(what, answers, () -> then.accept(result));
		});
	}

	private static <T> T result(String what, Supplier<T> work, T afterFailure) {
		try {
			return work.get();
		} catch (Throwable broken) {
			LOGGER.error("{} failed", what, broken);
			return afterFailure;
		}
	}

	private static void submit(String what, Executor executor, Runnable task) {
		try {
			executor.execute(task);
		} catch (RejectedExecutionException stopped) {
			LOGGER.debug("{} is stopped", what);
		}
	}
}
