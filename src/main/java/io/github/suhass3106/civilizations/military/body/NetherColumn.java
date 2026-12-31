package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class NetherColumn {
	static final int INTERVAL = 5;
	private static final double SPEED = 0.3;
	private static final double LOST = 16;
	private static final double DEFENCE = 10;
	private static final double LEAST_REACH = 2;
	private static final double MOST_REACH = 4;

	private NetherColumn() {
	}

	static void steer(SoldierBody body, Vec3 place, Soldier soldier, Predicate<LivingEntity> isEnemy) {
		if (!(body.level() instanceof ServerLevel nether)) {
			return;
		}
		soldier.attackCooldown = Math.max(0, soldier.attackCooldown - INTERVAL);
		Optional<LivingEntity> attacker = Optional.ofNullable(body.getLastHurtByMob())
			.filter(enemy -> enemy.isAlive() && enemy.level() == nether && enemy.distanceTo(body) < DEFENCE)
			.filter(isEnemy);
		if (attacker.isPresent()) {
			fight(nether, body, attacker.get(), soldier);
		} else if (body.position().distanceTo(place) > LOST
				&& new LevelGround(nether).canStand(Vectors.of(place))) {
			body.setPos(place);
		} else {
			body.walkTo(place, SPEED);
		}
	}

	private static void fight(ServerLevel nether, SoldierBody body, LivingEntity enemy, Soldier soldier) {
		double reach = Math.clamp(soldier.combat.reach(), LEAST_REACH, MOST_REACH);
		if (body.distanceTo(enemy) > reach) {
			body.walkTo(enemy.position(), SPEED);
			return;
		}
		body.walkTo(body.position(), SPEED);
		if (soldier.attackCooldown == 0) {
			body.hit(nether, enemy);
			soldier.attackCooldown = soldier.combat.attackInterval();
		}
	}
}
