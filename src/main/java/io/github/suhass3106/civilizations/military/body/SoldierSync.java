package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import java.util.Optional;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class SoldierSync {
	private static final float LEAST_HEALTH = 0.01F;

	private final SoldierBody body;
	private final Soldier soldier;
	private float health;
	private float lastDamage;
	private Vec3 position;
	private Optional<SoldierHorse> horse = Optional.empty();

	SoldierSync(SoldierBody body, Soldier soldier) {
		this.body = body;
		this.soldier = soldier;
	}

	void start() {
		body.setHealth(Math.max(LEAST_HEALTH, (float) (soldier.healthPart * body.getMaxHealth())));
		body.protect(soldier.protectionTicks, (float) soldier.lastDamage);
		body.driver().startCooldown(soldier.attackCooldown);
		soldier.combat = Equipment.values(body);
		body.equipmentIsKnown();
		health = body.getHealth();
		lastDamage = body.lastDamage();
		position = body.getRootVehicle().position();
	}

	void ride(SoldierHorse newHorse) {
		horse = Optional.of(newHorse);
	}

	void removeHorse() {
		horse.ifPresent(SoldierHorse::discard);
	}

	boolean write() {
		if (body.equipmentChanged()) {
			soldier.combat = Equipment.values(body);
			body.equipmentIsKnown();
		}
		boolean inTheOverworld = body.level().dimension() == Level.OVERWORLD;
		soldier.rides = inTheOverworld ? body.getVehicle() instanceof SoldierHorse : soldier.rides;
		boolean changed = soldier.protectionTicks != body.invulnerableTime;
		soldier.protectionTicks = body.invulnerableTime;
		if (health != body.getHealth()) {
			health = body.getHealth();
			soldier.healthPart = health / body.getMaxHealth();
			changed = true;
		}
		if (lastDamage != body.lastDamage()) {
			lastDamage = body.lastDamage();
			soldier.lastDamage = lastDamage;
			changed = true;
		}
		if (horse.isPresent() && soldier.horseHealthPart != horse.get().healthPart()) {
			soldier.horseHealthPart = horse.get().healthPart();
			changed = true;
		}
		Vec3 now = body.getRootVehicle().position();
		if (inTheOverworld && !position.equals(now)) {
			position = now;
			soldier.position = LevelGround.vector(position);
			changed = true;
		}
		return changed;
	}
}
