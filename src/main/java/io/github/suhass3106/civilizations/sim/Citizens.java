package io.github.suhass3106.civilizations.sim;

import java.util.Comparator;
import java.util.List;

public final class Citizens {
	private Citizens() {
	}

	public static Citizen move(Citizen citizen, Village from, Village to) {
		from.citizens.remove(citizen);
		Citizen moved = citizen.movedTo(to);
		to.citizens.add(moved);
		return moved;
	}

	public static List<Citizen> moveIdle(Village from, Village to, long limit) {
		return from.citizens.stream()
			.filter(citizen -> citizen.livingAdult() && citizen.job == Job.IDLE)
			.sorted(Comparator.comparingInt(citizen -> citizen.id))
			.limit(Math.max(0, limit))
			.toList().stream()
			.map(citizen -> move(citizen, from, to))
			.toList();
	}
}
