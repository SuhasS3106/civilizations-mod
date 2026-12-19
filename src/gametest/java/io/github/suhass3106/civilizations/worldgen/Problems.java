package io.github.suhass3106.civilizations.worldgen;

import java.util.function.Consumer;

final class Problems implements Consumer<String> {
	private int count;
	private String first;

	@Override
	public void accept(String problem) {
		if (count++ == 0) {
			first = problem;
		}
	}

	int count() {
		return count;
	}

	String first() {
		return first;
	}

	void report(CheckContext context, String subject) {
		if (count > 0) {
			context.fail(subject + ": " + count + " problems, first: " + first);
		} else {
			context.note(subject + " is correct");
		}
	}
}
