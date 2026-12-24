package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.world.RetryTracking;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.MultipleTestTracker;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameTestServer.class)
public abstract class CountLastAttemptMixin {
	@Shadow
	private MultipleTestTracker testTracker;

	@Inject(method = "startTests", at = @At("TAIL"))
	private void civilizationsGametest$trackRetries(ServerLevel level, CallbackInfo callback) {
		testTracker.addListener(new RetryTracking(testTracker, level.getRespawnData().pos()));
	}
}
