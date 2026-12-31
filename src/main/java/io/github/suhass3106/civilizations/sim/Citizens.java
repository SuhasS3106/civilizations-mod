package io.github.suhass3106.civilizations.sim;

public final class Citizens {
	private Citizens() {
	}

	public static Citizen move(Citizen citizen, Village from, Village to) {
		from.citizens.remove(citizen);
		Citizen moved = citizen.movedTo(to);
		to.citizens.add(moved);
		return moved;
	}
}
