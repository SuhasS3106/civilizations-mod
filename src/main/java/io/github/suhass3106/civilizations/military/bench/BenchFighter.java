package io.github.suhass3106.civilizations.military.bench;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

interface BenchFighter {
	LivingEntity body();

	void goTo(Vec3 place);

	void guard(boolean raised);

	void shootAt(ServerLevel level, LivingEntity target);

	void strike(ServerLevel level, LivingEntity target);

	void leave();
}
