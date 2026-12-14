package io.github.suhass3106.civilizations.mixin;

import com.mojang.logging.LogUtils;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameTestInfo.class)
public abstract class LogTestLifecycleMixin {
	@Unique
	private static final int WAIT_LOG_INTERVAL = 200;

	@Shadow
	private boolean chunksLoaded;

	@Unique
	private int civilizationsGametest$waited;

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
		GameTestInfo info = (GameTestInfo) (Object) this;
		io.github.suhass3106.civilizations.world.TestCleanup.run(info);
		Logger logger = LogUtils.getLogger();
		logger.info("TESTEND {}", info.id());
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void civilizationsGametest$logWaiting(GameTestRunner runner, CallbackInfo callback) {
		GameTestInfo info = (GameTestInfo) (Object) this;
		if (chunksLoaded || info.isDone() || info.getTestInstanceBlockEntity() == null) {
			return;
		}
		civilizationsGametest$waited++;
		if (civilizationsGametest$waited % WAIT_LOG_INTERVAL != 1) {
			return;
		}
		var level = info.getLevel();
		String chunks = info.getTestInstanceBlockEntity().getStructureBoundingBox().intersectingChunks()
			.map(pos -> pos.x() + "," + pos.z() + ":"
				+ (level.getChunkSource().getChunkNow(pos.x(), pos.z()) != null ? "loaded" : "absent")
				+ (level.areEntitiesLoaded(ChunkPos.pack(pos.x(), pos.z())) ? "+entities" : "-entities")
				+ (level.getForceLoadedChunks().contains(ChunkPos.pack(pos.x(), pos.z())) ? "+forced" : ""))
			.collect(Collectors.joining(" "));
		LogUtils.getLogger().info("TESTWAIT {} waited={} chunks=[{}]", info.id(), civilizationsGametest$waited, chunks);
	}
}
