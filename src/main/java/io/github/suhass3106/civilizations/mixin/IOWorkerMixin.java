package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.suhass3106.civilizations.save.GroupedCommit;
import io.github.suhass3106.civilizations.save.PackedChunk;
import io.github.suhass3106.civilizations.save.PackedStorage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.SequencedMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Util;
import net.minecraft.util.thread.PriorityConsecutiveExecutor;
import net.minecraft.util.thread.StrictQueue;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.IOWorker;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IOWorker.class)
public abstract class IOWorkerMixin {
	@Unique
	private static final long COMMIT_DELAY_SECONDS = 5;
	@Unique
	private static final int COMMIT_PRIORITY = 1;

	@Shadow
	@Final
	private static Logger LOGGER;
	@Shadow
	@Final
	private AtomicBoolean shutdownRequested;
	@Shadow
	@Final
	private PriorityConsecutiveExecutor consecutiveExecutor;
	@Shadow
	@Final
	private RegionFileStorage storage;
	@Shadow
	@Final
	@SuppressWarnings("rawtypes")
	private SequencedMap pendingWrites;
	@Unique
	private final Map<ChunkPos, PackedChunk> civilizations$packed = new HashMap<>();
	@Unique
	private boolean civilizations$commitScheduled;

	@ModifyVariable(method = "store(Lnet/minecraft/world/level/ChunkPos;Ljava/util/function/Supplier;)Ljava/util/concurrent/CompletableFuture;",
		at = @At("HEAD"), argsOnly = true)
	private Supplier<CompoundTag> civilizations$packEarly(Supplier<CompoundTag> supplier, ChunkPos pos) {
		return () -> {
			CompoundTag data = supplier.get();
			if (data == null) {
				civilizations$packed.remove(pos);
			} else {
				civilizations$packed.put(pos, PackedChunk.start(data, Util.backgroundExecutor()));
			}
			return data;
		};
	}

	@WrapOperation(method = "runStore", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/chunk/storage/RegionFileStorage;write(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/nbt/CompoundTag;)V"))
	private void civilizations$writePacked(RegionFileStorage target, ChunkPos pos, CompoundTag data,
			Operation<Void> write) throws IOException {
		PackedChunk packed = civilizations$packed.remove(pos);
		boolean written = packed != null && packed.isFor(data)
			&& ((PackedStorage) (Object) target).civilizations$write(pos, packed);
		if (!written) {
			write.call(target, pos, data);
		}
	}

	@Inject(method = "storePendingChunk", at = @At("TAIL"))
	private void civilizations$commitTheBurstLater(CallbackInfo callback) {
		if (civilizations$commitScheduled || !pendingWrites.isEmpty()
				|| !((GroupedCommit) (Object) storage).civilizations$hasChanges()) {
			return;
		}
		civilizations$commitScheduled = true;
		CompletableFuture.delayedExecutor(COMMIT_DELAY_SECONDS, TimeUnit.SECONDS, Util.ioPool()).execute(() -> {
			if (!shutdownRequested.get()) {
				consecutiveExecutor.schedule(
					new StrictQueue.RunnableWithPriority(COMMIT_PRIORITY, this::civilizations$commitChanges));
			}
		});
	}

	@Unique
	private void civilizations$commitChanges() {
		civilizations$commitScheduled = false;
		try {
			((GroupedCommit) (Object) storage).civilizations$commit();
		} catch (IOException failed) {
			LOGGER.error("Failed to commit chunks of {}", storage.info(), failed);
		}
	}
}
