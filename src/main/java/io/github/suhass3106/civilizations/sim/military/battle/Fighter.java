package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Horses;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult.Outcome;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Mount;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class Fighter {
	record Task(HelpRequest.Target target, Squad enemy) {
	}

	static final int ALIVE = Integer.MAX_VALUE;
	private static final double HITS_ON_THE_HORSE = 0.5;

	final Squad squad;
	final Soldier soldier;
	final Craft craft;
	final UnitType craftType;
	Zone zone;
	final Dice dice;
	final Optional<WeaponType> shot;
	private int clock;
	int diedAt = ALIVE;
	double lostTicks;
	Optional<Mount> mount = Optional.empty();
	Optional<WeaponType> bayonet = Optional.empty();
	Optional<WeaponType> thrown = Optional.empty();
	Task task;
	boolean visits;

	private Fighter(Squad squad, Soldier soldier, Craft craft, UnitType craftType, Zone zone, Dice dice,
			Optional<WeaponType> shot) {
		this.squad = squad;
		this.soldier = soldier;
		this.craft = craft;
		this.craftType = craftType;
		this.zone = zone;
		this.dice = dice;
		this.shot = shot;
	}

	static Fighter soldier(Squad squad, Soldier soldier, Dice dice, Optional<WeaponType> shot) {
		return new Fighter(squad, soldier, null, null, shot.isPresent() ? Zone.SUPPORT : Zone.FRONT, dice, shot);
	}

	static Fighter craft(Squad squad, Craft craft, UnitType type, Dice dice) {
		Zone zone = switch (type.domain()) {
			case LAND -> Zone.FRONT;
			case AIR -> Zone.AIR;
			case SEA -> Zone.SEA;
		};
		return new Fighter(squad, null, craft, type, zone, dice, Optional.empty());
	}

	boolean isCraft() {
		return craft != null;
	}

	boolean rides() {
		return mount.isPresent() && soldier.horseHealthPart > 0;
	}

	boolean aliveAt(int tick) {
		return diedAt >= tick;
	}

	HitResult takeBullet(double damage, int tick, boolean shieldRaised) {
		return take(new Hit(damage, true, tick), shieldRaised, true);
	}

	HitResult take(Hit hit, boolean shieldRaised) {
		return take(hit, shieldRaised, false);
	}

	HitResult take(Hit hit, boolean shieldRaised, boolean burst) {
		CombatValues combat = soldier.combat;
		rest(hit.tickInStep());
		boolean onTheHorse = rides() && dice.chance(HITS_ON_THE_HORSE);
		Hit effective = burst && soldier.protectionTicks > HitRules.PROTECTED_ABOVE
			? new Hit(soldier.lastDamage + hit.damage(), hit.fromTheFront(), hit.tickInStep()) : hit;
		HitResult result = HitRules.apply(effective, onTheHorse ? CombatValues.UNARMED : combat, soldier.lastDamage,
			soldier.protectionTicks, shieldRaised);
		soldier.lastDamage = result.lastDamage();
		soldier.protectionTicks = result.protectionTicks();
		if (onTheHorse) {
			Horses.hurt(soldier, mount.get(), result.healthLost());
			return result;
		}
		soldier.healthPart = Math.max(0, soldier.healthPart - result.healthLost() / combat.maxHealth());
		if (soldier.healthPart == 0) {
			diedAt = hit.tickInStep();
		}
		return result;
	}

	void rest(int tick) {
		if (isCraft()) {
			CraftParts.rest(craft, tick - clock);
		} else {
			soldier.protectionTicks = Math.max(0, soldier.protectionTicks - (tick - clock));
		}
		clock = tick;
	}

	boolean canBeHurtBy(double damage) {
		return !isCraft() || craftType.parts().values().stream()
			.anyMatch(part -> damage > part.thresholdOn(CraftParts.FRONT));
	}

	void takeOnAPart(double damage, int tick, double roll) {
		List<String> parts = craftType.parts().entrySet().stream()
			.filter(part -> damage > part.getValue().thresholdOn(CraftParts.FRONT))
			.map(Map.Entry::getKey)
			.sorted()
			.toList();
		if (parts.isEmpty()) {
			return;
		}
		String part = parts.get((int) (roll * parts.size()));
		rest(tick);
		if (CraftParts.hit(craft, craftType, part, CraftParts.FRONT, damage).outcome() == Outcome.DESTROYED) {
			diedAt = tick;
		}
	}
}
