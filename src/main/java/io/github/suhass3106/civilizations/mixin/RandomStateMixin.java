package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import io.github.suhass3106.civilizations.worldgen.PlannedRandomState;
import net.minecraft.world.level.levelgen.RandomState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RandomState.class)
public abstract class RandomStateMixin implements PlannedRandomState {
	@Unique
	private volatile @Nullable PlannedLevel civilizations$planned;

	@Override
	public @Nullable PlannedLevel civ$planned() {
		return civilizations$planned;
	}

	@Override
	public void civ$plan(PlannedLevel planned) {
		civilizations$planned = planned;
	}
}
