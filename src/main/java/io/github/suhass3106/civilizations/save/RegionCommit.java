package io.github.suhass3106.civilizations.save;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

public final class RegionCommit {
	public static final int MAX_CHANGES = 256;

	@FunctionalInterface
	public interface Step {
		void run() throws IOException;
	}

	private final List<Step> afterHeader = new ArrayList<>();
	private int changes;

	public void headerChanged() {
		changes++;
	}

	public void afterHeader(Step step) {
		afterHeader.add(step);
	}

	public boolean hasChanges() {
		return changes > 0;
	}

	public boolean full() {
		return changes >= MAX_CHANGES;
	}

	public void commit(FileChannel file, Step writeHeader) throws IOException {
		if (!hasChanges()) {
			return;
		}
		file.force(false);
		writeHeader.run();
		file.force(false);
		changes = 0;
		List<Step> steps = List.copyOf(afterHeader);
		afterHeader.clear();
		for (Step step : steps) {
			step.run();
		}
	}
}
