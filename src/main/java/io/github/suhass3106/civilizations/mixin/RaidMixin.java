package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.village.RaidOutcomes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Raid.class)
public abstract class RaidMixin {
	@Unique
	private boolean civilizations$victoryReported;

	@Inject(method = "tick", at = @At("TAIL"))
	private void civilizations$reportVictory(ServerLevel level, CallbackInfo callback) {
		Raid raid = (Raid) (Object) this;
		if (raid.isVictory() && !civilizations$victoryReported) {
			civilizations$victoryReported = true;
			RaidOutcomes.victory(level, raid.getCenter());
		}
	}
}
