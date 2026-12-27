package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SlowWork {
	private static final Logger LOGGER = LoggerFactory.getLogger(CivilizationsMod.MOD_ID);
	private static final long LIMIT_MS = 50;
	private static final String SERVER_THREAD = "Server thread";
	private static final SlowWork LOG = new SlowWork(System::nanoTime, LOGGER::info);

	@FunctionalInterface
	public interface Work<T, E extends Exception> {
		T run() throws E;
	}

	private final LongSupplier clock;
	private final Consumer<String> report;

	SlowWork(LongSupplier clock, Consumer<String> report) {
		this.clock = clock;
		this.report = report;
	}

	public static <T, E extends Exception> T onTheServerThread(String name, Work<T, E> work) throws E {
		return Thread.currentThread().getName().equals(SERVER_THREAD) ? LOG.time(name, work) : work.run();
	}

	<T, E extends Exception> T time(String name, Work<T, E> work) throws E {
		long start = clock.getAsLong();
		try {
			return work.run();
		} finally {
			long milliseconds = TimeUnit.NANOSECONDS.toMillis(clock.getAsLong() - start);
			if (milliseconds >= LIMIT_MS) {
				report.accept("Slow work on the server thread: " + name + " " + milliseconds + " ms");
			}
		}
	}
}
