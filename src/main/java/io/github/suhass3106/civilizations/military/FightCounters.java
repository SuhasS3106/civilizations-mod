package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.sim.military.mind.FailedGoals;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

public final class FightCounters {
	public static final double MOST_IDLE = 0.05;
	public static final double MOST_BLOCKED = 0.05;
	public static final int LONGEST_BLOCK = 40;
	public static final double MOST_WASTED = 0.15;
	private static final double FULL = 1.001;
	private static final int MOVE_WINDOW = 20;
	private static final double MOVED = 0.5;
	private static final double TELEPORT = 2;
	private static final int QUEUE_TICKS = 40;
	private static final int QUEUE = 3;

	public record Sample(Vec3d position, boolean canReachAnEnemy, OptionalInt target, double share, boolean hasPlace,
			boolean walks, boolean inReach, boolean forced) {
	}

	private record Search(Vec3d from, Vec3d to) {
	}

	private static final class Track {
		private final List<Vec3d> way = new ArrayList<>();
		private final FailedGoals<Search> failed = new FailedGoals<>();
		private int blockedNow;
	}

	private final Map<Integer, Track> tracks = new HashMap<>();
	private long tick;
	private int samples;
	private int idle;
	private int blocked;
	private int longestBlock;
	private int hits;
	private int wastedHits;
	private int tooManyClaims;
	private int sameFailedPaths;
	private int queueNow;
	private int queues;
	private int hitsOnFriends;
	private int teleports;
	private int falseReports;

	public void tick(Map<Integer, Sample> soldiers, Set<Integer> atANarrowPlace) {
		tick++;
		Map<Integer, Double> claims = new HashMap<>();
		int waiting = 0;
		for (Map.Entry<Integer, Sample> entry : soldiers.entrySet()) {
			Track track = tracks.computeIfAbsent(entry.getKey(), id -> new Track());
			boolean isBlocked = sample(track, entry.getValue());
			waiting += isBlocked && atANarrowPlace.contains(entry.getKey()) ? 1 : 0;
			entry.getValue().target().ifPresent(target ->
				claims.merge(target, entry.getValue().share(), Double::sum));
		}
		tooManyClaims += claims.values().stream().anyMatch(shares -> shares > FULL) ? 1 : 0;
		queueNow = waiting >= QUEUE ? queueNow + 1 : 0;
		queues += queueNow == QUEUE_TICKS ? 1 : 0;
	}

	private boolean sample(Track track, Sample sample) {
		samples++;
		Vec3d last = track.way.isEmpty() ? sample.position() : track.way.getLast();
		teleports += !sample.forced() && last.subtract(sample.position()).horizontalLength() > TELEPORT ? 1 : 0;
		track.way.add(sample.position());
		if (track.way.size() > MOVE_WINDOW) {
			track.way.removeFirst();
		}
		boolean stands = track.way.size() == MOVE_WINDOW
			&& track.way.getFirst().subtract(sample.position()).length() < MOVED;
		boolean isBlocked = sample.walks() && stands && !sample.inReach();
		boolean hasWork = sample.target().isPresent() || sample.hasPlace() || sample.walks();
		idle += sample.canReachAnEnemy() && !hasWork && stands ? 1 : 0;
		blocked += isBlocked ? 1 : 0;
		track.blockedNow = isBlocked ? track.blockedNow + 1 : 0;
		longestBlock = Math.max(longestBlock, track.blockedNow);
		return isBlocked;
	}

	public void hit(boolean wasted) {
		hits++;
		wastedHits += wasted ? 1 : 0;
	}

	public void hitOnFriend() {
		hitsOnFriends++;
	}

	public void falseReport() {
		falseReports++;
	}

	public void failedSearch(int soldier, Vec3d from, Vec3d to) {
		FailedGoals<Search> failed = tracks.computeIfAbsent(soldier, id -> new Track()).failed;
		Search search = new Search(from, to);
		sameFailedPaths += failed.mayTry(search, to, false, tick) ? 0 : 1;
		failed.fail(search, from, to, tick);
	}

	public void blockChanged(Vec3d block) {
		tracks.values().forEach(track -> track.failed.blockChanged(block));
	}

	public double idlePart() {
		return part(idle, samples);
	}

	public double blockedPart() {
		return part(blocked, samples);
	}

	public double wastedPart() {
		return part(wastedHits, hits);
	}

	private static double part(int count, int all) {
		return all == 0 ? 0 : (double) count / all;
	}

	public Set<String> overTheLimit() {
		Set<String> signs = new HashSet<>();
		check(signs, "idle", idlePart() > MOST_IDLE);
		check(signs, "blocked", blockedPart() > MOST_BLOCKED);
		check(signs, "longest block", longestBlock > LONGEST_BLOCK);
		check(signs, "wasted hits", wastedPart() > MOST_WASTED);
		check(signs, "too many claims", tooManyClaims > 0);
		check(signs, "same failed path", sameFailedPaths > 0);
		check(signs, "queue", queues > 0);
		check(signs, "teleport", teleports > 0);
		check(signs, "false report", falseReports > 0);
		return signs;
	}

	private static void check(Set<String> signs, String name, boolean over) {
		if (over) {
			signs.add(name);
		}
	}

	@Override
	public String toString() {
		return String.format(Locale.ROOT,
			"%d ticks, idle %.1f%%, blocked %.1f%%, longest block %d, hits %d, wasted %.1f%%, too many claims %d,"
				+ " same failed path %d, queues %d, hits on friends %d, teleports %d, false reports %d",
			tick, idlePart() * 100, blockedPart() * 100, longestBlock, hits, wastedPart() * 100, tooManyClaims,
			sameFailedPaths, queues, hitsOnFriends, teleports, falseReports);
	}
}
