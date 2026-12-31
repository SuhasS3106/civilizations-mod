package io.github.suhass3106.civilizations.rules.bad.sim;

import java.util.function.LongSupplier;

public final class ReadsTheClock {
	public final LongSupplier clock = System::nanoTime;
}
