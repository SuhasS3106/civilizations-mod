package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.DoorClosing;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;

public final class PassDoorGoal extends OpenDoorGoal {
	public PassDoorGoal(Mob mob) {
		super(mob, true);
	}

	@Override
	public void stop() {
		if (hasDoor) {
			DoorClosing.remember(mob.level(), doorPos);
		}
	}
}
