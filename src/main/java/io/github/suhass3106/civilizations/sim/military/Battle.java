package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.military.battle.Ground;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public final class Battle {
	public static final long NEVER = -1;

	public final int id;
	public final List<BattleSide> sides = new ArrayList<>();
	public final Vec3d place;
	public final long startStep;
	public final long seed;
	public boolean near;
	public long doneStep;
	public long placedStep;
	public long quietSteps;
	public long lastHurtTick;
	public Ground ground = Ground.OPEN;
	public double frontWidth;
	public double gap;
	public double closingSpeed;
	public final List<SoldierId> dead = new ArrayList<>();
	public final List<SoldierId> missing = new ArrayList<>();
	public final Set<Integer> knownTo = new TreeSet<>();
	public final List<HelpRequest> requests = new ArrayList<>();

	public Battle(int id, BattleSide first, BattleSide second, Vec3d place, long startStep, long seed) {
		this.id = id;
		this.sides.add(first);
		this.sides.add(second);
		this.place = place;
		this.startStep = startStep;
		this.doneStep = startStep;
		this.placedStep = startStep;
		this.lastHurtTick = startStep * 20L;
		this.seed = seed;
	}

	public Battle copy() {
		Battle b = new Battle(id, sides.get(0), sides.get(1), place, startStep, seed);
		b.near = near;
		b.doneStep = doneStep;
		b.placedStep = placedStep;
		b.quietSteps = quietSteps;
		b.lastHurtTick = lastHurtTick;
		b.ground = ground;
		b.frontWidth = frontWidth;
		b.gap = gap;
		b.closingSpeed = closingSpeed;
		b.dead.addAll(dead);
		b.missing.addAll(missing);
		b.knownTo.addAll(knownTo);
		b.requests.addAll(requests);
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
			&& near == b.near
			&& doneStep == b.doneStep
			&& placedStep == b.placedStep
			&& quietSteps == b.quietSteps
			&& lastHurtTick == b.lastHurtTick
			&& ground == b.ground
			&& frontWidth == b.frontWidth
			&& gap == b.gap
			&& closingSpeed == b.closingSpeed
			&& dead.equals(b.dead)
			&& missing.equals(b.missing)
			&& knownTo.equals(b.knownTo)
			&& requests.equals(b.requests);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, sides, place, startStep, seed, near, doneStep, placedStep, quietSteps, lastHurtTick, ground, frontWidth,
			gap, closingSpeed, dead, missing, knownTo, requests);
	}
}
