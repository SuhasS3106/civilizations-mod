package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class SeatRequests {
	public static final int LASTS = 200;
	public static final int PAUSE = 100;

	public record Request(UUID from, UUID to, int craft, String seat, long tick) {
		public int ticksLeft(long now) {
			return (int) Math.max(0, LASTS - (now - tick));
		}
	}

	private final Map<UUID, Request> pendingByTarget = new HashMap<>();
	private final Map<UUID, Long> lastAsk = new HashMap<>();

	public boolean ask(UUID from, UUID to, int craft, String seat, long tick) {
		prune(tick);
		if (from.equals(to) || pendingByTarget.containsKey(to) || hasOutgoing(from)) {
			return false;
		}
		Long previous = lastAsk.get(from);
		if (previous != null && tick - previous < PAUSE) {
			return false;
		}
		pendingByTarget.put(to, new Request(from, to, craft, seat, tick));
		lastAsk.put(from, tick);
		return true;
	}

	public Optional<Request> pending(UUID to, long tick) {
		prune(tick);
		return Optional.ofNullable(pendingByTarget.get(to));
	}

	public Optional<Request> answer(UUID to, boolean yes, long tick) {
		prune(tick);
		Request request = pendingByTarget.remove(to);
		if (request == null || !yes) {
			return Optional.empty();
		}
		return Optional.of(request);
	}

	public void drop(UUID player) {
		pendingByTarget.remove(player);
		pendingByTarget.values().removeIf(request -> request.from().equals(player));
	}

	public void clear() {
		pendingByTarget.clear();
		lastAsk.clear();
	}

	private boolean hasOutgoing(UUID from) {
		for (Request request : pendingByTarget.values()) {
			if (request.from().equals(from)) {
				return true;
			}
		}
		return false;
	}

	private void prune(long tick) {
		Iterator<Map.Entry<UUID, Request>> iterator = pendingByTarget.entrySet().iterator();
		while (iterator.hasNext()) {
			if (tick - iterator.next().getValue().tick() > LASTS) {
				iterator.remove();
			}
		}
	}
}
