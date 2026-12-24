package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Battle {
	public final int id;
	public final List<BattleSide> sides = new ArrayList<>();
	public final Vec3d place;
	public final long startStep;
	public final long seed;
	public boolean near;

	public Battle(int id, BattleSide first, BattleSide second, Vec3d place, long startStep, long seed) {
		this.id = id;
		this.sides.add(first);
		this.sides.add(second);
		this.place = place;
		this.startStep = startStep;
		this.seed = seed;
	}

	public Battle copy() {
		Battle b = new Battle(id, sides.get(0), sides.get(1), place, startStep, seed);
		b.near = near;
		return b;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Battle b
			&& id == b.id
			&& sides.equals(b.sides)
			&& place.equals(b.place)
			&& startStep == b.startStep
			&& seed == b.seed
			&& near == b.near;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, sides, place, startStep, seed, near);
	}
}
