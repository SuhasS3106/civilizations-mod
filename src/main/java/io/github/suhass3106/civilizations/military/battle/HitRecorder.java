package io.github.suhass3106.civilizations.military.battle;

import io.github.suhass3106.civilizations.military.bench.AttackLog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;

public final class HitRecorder {
	private AttackLog log;

	public boolean isRecording() {
		return log != null;
	}

	public void start() {
		log = new AttackLog();
	}

	public Optional<AttackLog> stop() {
		Optional<AttackLog> recorded = Optional.ofNullable(log);
		log = null;
		return recorded;
	}

	public void attack(WeaponClass weapon, double distance, LivingEntity target, Runnable attack) {
		if (log == null) {
			attack.run();
		} else {
			log.attack(weapon.name(), distance, target, attack);
		}
	}

	public void miss(long tick, WeaponClass weapon, double distance) {
		if (log != null) {
			log.miss(tick, weapon.name(), distance);
		}
	}
}
