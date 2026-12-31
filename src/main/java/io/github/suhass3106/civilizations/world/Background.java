package io.github.suhass3106.civilizations.world;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.util.thread.BlockableEventLoop;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Background {
	private static final Logger LOGGER = LoggerFactory.getLogger(Background.class);

	private Background() {
	}

	static ExecutorService pool(String name, int threads, int priority) {
		AtomicInteger counter = new AtomicInteger();
		return Executors.newFixedThreadPool(threads, task -> {
			Thread thread = new Thread(task, name + "-" + counter.incrementAndGet());
			thread.setDaemon(true);
			thread.setPriority(priority);
			return thread;
		});
	}

	public static <T> void compute(String what, Executor worker, BlockableEventLoop<?> server, Supplier<T> work,
			Consumer<T> then, T afterFailure) {
		submit(what, worker, () -> {
			T result = result(what, work, afterFailure);
			answer(what, server, () -> then.accept(result));
		});
	}

	public static void answer(String what, BlockableEventLoop<?> server, Runnable task) {
		submit(what, server::executeIfPossible, task);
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
