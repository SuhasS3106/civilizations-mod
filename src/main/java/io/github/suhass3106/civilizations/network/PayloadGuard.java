package io.github.suhass3106.civilizations.network;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PayloadGuard {
	private static final Logger LOG = LoggerFactory.getLogger(PayloadGuard.class);
	public static final int MAX_PER_SECOND = 20;
	public static final int MAX_TEXT_LENGTH = 128;
	private static final long LOG_INTERVAL_MILLIS = 60_000L;

	private record Window(long second, int count) {
	}

	private final Map<UUID, Window> rates = new ConcurrentHashMap<>();
	private final Map<UUID, Long> lastLogged = new ConcurrentHashMap<>();
	private final int maxPerSecond;

	public PayloadGuard() {
		this(MAX_PER_SECOND);
	}

	public PayloadGuard(int maxPerSecond) {
		this.maxPerSecond = maxPerSecond;
	}

	public boolean allowRate(UUID playerId, long nowMillis) {
		long sec = nowMillis / 1000L;
		rates.values().removeIf(window -> window.second() != sec);
		Window updated = rates.compute(playerId, (id, prev) ->
			prev == null || prev.second() != sec ? new Window(sec, 1) : new Window(sec, prev.count() + 1));
		if (updated.count() > maxPerSecond) {
			logThrottled(playerId, "payload rate limit exceeded", nowMillis);
			return false;
		}
		return true;
	}

	public static boolean isFinite(double value) {
		return Double.isFinite(value) && Math.abs(value) <= 30_000_000.0;
	}

	public static boolean isTextAllowed(String text) {
		return text != null && text.length() <= MAX_TEXT_LENGTH;
	}

	public void logThrottled(UUID playerId, String reason, long nowMillis) {
		long prev = lastLogged.getOrDefault(playerId, 0L);
		if (nowMillis - prev >= LOG_INTERVAL_MILLIS) {
			lastLogged.values().removeIf(last -> nowMillis - last >= LOG_INTERVAL_MILLIS);
			lastLogged.put(playerId, nowMillis);
			LOG.warn("Rejected payload from {}: {}", playerId, reason);
		}
	}

	int rememberedPlayers() {
		return Math.max(rates.size(), lastLogged.size());
	}
}
