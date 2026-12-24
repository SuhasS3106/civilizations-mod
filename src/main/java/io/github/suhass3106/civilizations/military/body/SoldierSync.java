package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import net.minecraft.world.phys.Vec3;

final class SoldierSync {
	private static final float LEAST_HEALTH = 0.01F;

	private final SoldierBody body;
	private final Soldier soldier;
	private float health;
	private float lastDamage;
	private Vec3 position;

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
		position = body.position();
	}

	boolean write() {
		if (body.equipmentChanged()) {
			soldier.combat = Equipment.values(body);
			body.equipmentIsKnown();
		}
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
		if (!position.equals(body.position())) {
			position = body.position();
			soldier.position = LevelGround.vector(position);
			changed = true;
		}
		return changed;
	}
}
