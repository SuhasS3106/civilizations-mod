package io.github.suhass3106.civilizations.mixin;

import java.util.SequencedMap;
import net.minecraft.world.level.chunk.storage.IOWorker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IOWorker.class)
public abstract class DiscardPendingWritesMixin {
	@Shadow
	@SuppressWarnings("rawtypes")
	private SequencedMap pendingWrites;

	@Inject(method = "close", at = @At("HEAD"))
	private void civilizationsGametest$discardPendingWrites(CallbackInfo callback) {
		pendingWrites.clear();
	}
}
