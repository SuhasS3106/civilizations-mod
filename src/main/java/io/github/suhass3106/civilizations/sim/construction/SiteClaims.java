package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public final class SiteClaims {
	public static final int RETRY_TICKS = 100;

	private record Attempt(int citizen, Pos pos) {
	}

	private final Map<Integer, WorkItem> claims = new TreeMap<>();
	private final Set<Integer> reached = new HashSet<>();
	private final Map<Integer, Pos> lastWork = new HashMap<>();
	private final Map<Attempt, Long> retryAt = new HashMap<>();
	private final Map<Pos, Long> heldUntil = new HashMap<>();
	private final Map<Pos, Integer> failures = new HashMap<>();

	public void claim(int citizen, WorkItem work) {
		claims.put(citizen, work);
		reached.remove(citizen);
	}

	public Optional<WorkItem> claimOf(int citizen) {
		return Optional.ofNullable(claims.get(citizen));
	}

	public Map<Integer, WorkItem> claims() {
		return Map.copyOf(claims);
	}

	public void reached(int citizen) {
		if (claims.containsKey(citizen)) {
			reached.add(citizen);
		}
	}

	public Map<Integer, WorkItem> reached() {
		Map<Integer, WorkItem> result = new TreeMap<>(claims);
		result.keySet().retainAll(reached);
		return result;
	}

	public void finish(int citizen) {
		WorkItem work = release(citizen);
		if (work != null) {
			lastWork.put(citizen, work.pos());
			failures.remove(work.pos());
			heldUntil.remove(work.pos());
			retryAt.keySet().removeIf(attempt -> attempt.pos().equals(work.pos()));
		}
	}

	public WorkItem release(int citizen) {
		reached.remove(citizen);
		return claims.remove(citizen);
	}

	public void giveUp(int citizen, long tick) {
		WorkItem work = release(citizen);
		if (work != null) {
			failures.merge(work.pos(), 1, Integer::sum);
			retryAt.put(new Attempt(citizen, work.pos()), tick + RETRY_TICKS);
		}
	}

	public void postpone(int citizen, long untilTick) {
		WorkItem work = release(citizen);
		if (work != null) {
			retryAt.put(new Attempt(citizen, work.pos()), untilTick);
		}
	}

	public void hold(WorkItem work, long untilTick) {
		heldUntil.put(work.pos(), untilTick);
	}

	public boolean available(WorkItem work, int citizen, long tick) {
		return heldUntil.getOrDefault(work.pos(), Long.MIN_VALUE) <= tick
			&& retryAt.getOrDefault(new Attempt(citizen, work.pos()), Long.MIN_VALUE) <= tick
			&& claims.values().stream().noneMatch(claimed -> claimed.pos().equals(work.pos()));
	}

	public int failures(WorkItem work) {
		return failures.getOrDefault(work.pos(), 0);
	}

	public Optional<Pos> lastWork(int citizen) {
		return Optional.ofNullable(lastWork.get(citizen));
	}

	public List<Integer> releaseMissing(Collection<WorkItem> backlog) {
		List<Integer> stale = claims.entrySet().stream()
			.filter(claim -> !backlog.contains(claim.getValue()))
			.map(Map.Entry::getKey)
			.toList();
		stale.forEach(this::release);
		return stale;
	}
}
