package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.military.Garrisons;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@Inject(method = "sendBlockUpdated", at = @At("HEAD"))
	private void civilizations$openWays(BlockPos pos, BlockState before, BlockState after, int flags,
			CallbackInfo callback) {
		if (before.getBlock() != after.getBlock() && before.blocksMotion() != after.blocksMotion()) {
			Garrisons.blockChanged((ServerLevel) (Object) this, pos);
		}
	}
}
