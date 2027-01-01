package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Objects;

public final class Soldier {
	public final SoldierId id;
	public String unitId;
	public double healthPart = 1;
	public Vec3d position = Vec3d.ZERO;
	public double experience;
	public SoldierState state = SoldierState.READY;
	public int ammunition;
	public int protectionTicks;
	public double lastDamage;
	public int attackCooldown;
	public double horseHealthPart = 1;
	public CombatValues combat = CombatValues.UNARMED;
	public boolean rides;

	public Soldier(SoldierId id, String unitId) {
		this.id = id;
		this.unitId = unitId;
	}

	public boolean isAlive() {
		return state != SoldierState.DEAD && state != SoldierState.MISSING;
	}

	public Soldier copy() {
		return withId(id);
	}

	Soldier withId(SoldierId newId) {
		Soldier s = new Soldier(newId, unitId);
		s.healthPart = healthPart;
		s.position = position;
		s.experience = experience;
		s.state = state;
		s.ammunition = ammunition;
		s.protectionTicks = protectionTicks;
		s.lastDamage = lastDamage;
		s.attackCooldown = attackCooldown;
		s.horseHealthPart = horseHealthPart;
		s.combat = combat;
		s.rides = rides;
		return s;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Soldier s
			&& id.equals(s.id)
			&& unitId.equals(s.unitId)
			&& healthPart == s.healthPart
			&& position.equals(s.position)
			&& experience == s.experience
			&& state == s.state
			&& ammunition == s.ammunition
			&& protectionTicks == s.protectionTicks
			&& lastDamage == s.lastDamage
			&& attackCooldown == s.attackCooldown
			&& horseHealthPart == s.horseHealthPart;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, unitId, healthPart, position, experience, state, ammunition, protectionTicks, lastDamage,
			attackCooldown, horseHealthPart);
	}
}
