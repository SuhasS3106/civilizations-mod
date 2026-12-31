package io.github.suhass3106.civilizations.rules.bad;

import java.util.concurrent.CompletableFuture;

public final class StartsWork {
	public CompletableFuture<Integer> start() {
		return CompletableFuture.supplyAsync(() -> 1);
	}
}
