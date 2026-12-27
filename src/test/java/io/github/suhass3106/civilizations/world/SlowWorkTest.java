package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SlowWorkTest {
	private final List<String> reports = new ArrayList<>();
	private long now;
	private final SlowWork work = new SlowWork(() -> now, reports::add);

	private String lasts(long milliseconds) {
		now += milliseconds * 1_000_000;
		return "done";
	}

	@Test
	void onlySlowWorkIsReported() {
		assertEquals("done", work.time("save", () -> lasts(49)));
		assertEquals(List.of(), reports);
		assertEquals("done", work.time("save", () -> lasts(50)));
		assertEquals(List.of("Slow work on the server thread: save 50 ms"), reports);
	}
}
