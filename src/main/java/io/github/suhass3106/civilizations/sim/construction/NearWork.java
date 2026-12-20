package io.github.suhass3106.civilizations.sim.construction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

public final class NearWork {
	public static final int NOBODY = -1;
	private static final int MAX_CLAIMS_PER_CALL = 64;

	public record Claim(int citizenId, long since, long firstSince, boolean reached) {
		public Claim(int citizenId, long since, boolean reached) {
			this(citizenId, since, since, reached);
		}
	}

	private final List<Claim> claims = new ArrayList<>();

	public List<Claim> claims() {
		return List.copyOf(claims);
	}

	public Map<Integer, Integer> assign(List<Integer> idleBuilders, int backlogSize, long tick,
			IntPredicate alreadyDone) {
		Map<Integer, Integer> result = new LinkedHashMap<>();
		List<Integer> idle = idleBuilders.stream().sorted().collect(java.util.stream.Collectors.toCollection(ArrayList::new));
		for (int added = 0; added < MAX_CLAIMS_PER_CALL && claims.size() < backlogSize; added++) {
			int index = claims.size();
			if (alreadyDone.test(index)) {
				claims.add(new Claim(NOBODY, tick, true));
			} else if (!idle.isEmpty()) {
				int citizen = idle.remove(0);
				claims.add(new Claim(citizen, tick, false));
				result.put(citizen, index);
			} else {
				break;
			}
		}
		return result;
	}

	public void reached(int citizenId) {
		for (int i = claims.size() - 1; i >= 0; i--) {
			Claim c = claims.get(i);
			if (c.citizenId() == citizenId) {
				claims.set(i, new Claim(c.citizenId(), c.since(), c.firstSince(), true));
				return;
			}
		}
	}

	public void extendGrace(int citizenId, long tick, int graceTicks, int maxTotalTicks) {
		for (int i = claims.size() - 1; i >= 0; i--) {
			Claim c = claims.get(i);
			if (c.citizenId() == citizenId) {
				if (c.reached()) {
					return;
				}
				long capSince = c.firstSince() + Math.max(0, maxTotalTicks - graceTicks);
				long refreshed = Math.max(c.since(), Math.min(tick, capSince));
				claims.set(i, new Claim(c.citizenId(), refreshed, c.firstSince(), false));
				return;
			}
		}
	}

	public int ready(long tick, int graceTicks) {
		int n = 0;
		while (n < claims.size() && (claims.get(n).reached() || tick - claims.get(n).since() >= graceTicks)) {
			n++;
		}
		return n;
	}

	public List<Integer> applied(int n) {
		List<Integer> ids = new ArrayList<>();
		for (int i = 0; i < n && !claims.isEmpty(); i++) {
			int id = claims.remove(0).citizenId();
			if (id != NOBODY) {
				ids.add(id);
			}
		}
		return ids;
	}

	public void release(int citizenId) {
		for (int i = 0; i < claims.size(); i++) {
			Claim c = claims.get(i);
			if (c.citizenId() == citizenId) {
				claims.set(i, new Claim(NOBODY, c.since(), c.firstSince(), true));
			}
		}
	}

	public static int graceTicks(int backlogSize, int catchUpThreshold, int normalGrace, int catchUpGrace) {
		return backlogSize > catchUpThreshold ? catchUpGrace : normalGrace;
	}
}
