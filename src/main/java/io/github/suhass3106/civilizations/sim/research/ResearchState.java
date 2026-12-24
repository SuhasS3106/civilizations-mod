package io.github.suhass3106.civilizations.sim.research;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public final class ResearchState {
	public final Set<String> finished = new TreeSet<>();
	public String active = "";
	public long remainingTicks;
	public final List<String> queue = new ArrayList<>();
	public final Set<Integer> speededBy = new TreeSet<>();
	public final Set<String> halfDone = new TreeSet<>();
	public String waitingFor = "";

	public ResearchState copy() {
		ResearchState r = new ResearchState();
		r.finished.addAll(finished);
		r.active = active;
		r.remainingTicks = remainingTicks;
		r.queue.addAll(queue);
		r.speededBy.addAll(speededBy);
		r.halfDone.addAll(halfDone);
		r.waitingFor = waitingFor;
		return r;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof ResearchState r
			&& finished.equals(r.finished)
			&& active.equals(r.active)
			&& remainingTicks == r.remainingTicks
			&& queue.equals(r.queue)
			&& speededBy.equals(r.speededBy)
			&& halfDone.equals(r.halfDone)
			&& waitingFor.equals(r.waitingFor);
	}

	@Override
	public int hashCode() {
		return Objects.hash(finished, active, remainingTicks, queue, speededBy, halfDone, waitingFor);
	}
}
