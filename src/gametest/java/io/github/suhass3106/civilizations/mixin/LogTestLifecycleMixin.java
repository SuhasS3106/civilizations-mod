package io.github.suhass3106.civilizations.mixin;

import com.mojang.logging.LogUtils;
import net.minecraft.gametest.framework.GameTestInfo;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameTestInfo.class)
public abstract class LogTestLifecycleMixin {
	@Inject(method = "startExecution", at = @At("HEAD"))
	private void civilizationsGametest$logBegin(int delay, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<GameTestInfo> callback) {
		LogUtils.getLogger().info("TESTBEGIN {}", ((GameTestInfo) (Object) this).id());
	}

	@Inject(method = "startTest", at = @At("HEAD"))
	private void civilizationsGametest$logStart(CallbackInfo callback) {
		LogUtils.getLogger().info("TESTSTART {}", ((GameTestInfo) (Object) this).id());
	}

	@Inject(method = "finish", at = @At("HEAD"))
	private void civilizationsGametest$logEnd(CallbackInfo callback) {
		Logger logger = LogUtils.getLogger();
		logger.info("TESTEND {}", ((GameTestInfo) (Object) this).id());
	}
}
