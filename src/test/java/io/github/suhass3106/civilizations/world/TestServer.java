package io.github.suhass3106.civilizations.world;

import java.util.concurrent.RejectedExecutionException;
import net.minecraft.util.thread.BlockableEventLoop;

final class TestServer extends BlockableEventLoop<Runnable> {
	boolean stopped;

	TestServer() {
		super("test server", true);
	}

	void tick() {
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
