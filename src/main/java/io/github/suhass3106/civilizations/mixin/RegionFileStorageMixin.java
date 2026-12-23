package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.save.GroupedCommit;
import io.github.suhass3106.civilizations.save.PackedChunk;
import io.github.suhass3106.civilizations.save.PackedStorage;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.SharedConstants;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RegionFileStorage.class)
public abstract class RegionFileStorageMixin implements GroupedCommit, PackedStorage {
	@Shadow
	@Final
	private Long2ObjectLinkedOpenHashMap<RegionFile> regionCache;

	@Shadow
	private RegionFile getRegionFile(ChunkPos pos) throws IOException {
		throw new AssertionError();
	}

	@Inject(method = "flush", at = @At("HEAD"))
	private void civilizations$commitOnFlush(CallbackInfo callback) throws IOException {
		civilizations$commit();
	}

	@Override
	public boolean civilizations$write(ChunkPos pos, PackedChunk chunk) throws IOException {
		return SharedConstants.DEBUG_DONT_SAVE_WORLD
			|| ((PackedStorage) (Object) getRegionFile(pos)).civilizations$write(pos, chunk);
	}

	@Override
	public boolean civilizations$hasChanges() {
		return regionCache.values().stream().anyMatch(region -> ((GroupedCommit) (Object) region).civilizations$hasChanges());
	}

	@Override
	public void civilizations$commit() throws IOException {
		List<GroupedCommit> changed = regionCache.values().stream()
			.map(region -> (GroupedCommit) (Object) region)
			.filter(GroupedCommit::civilizations$hasChanges).toList();
		if (changed.size() == 1) {
			changed.getFirst().civilizations$commit();
		} else if (!changed.isEmpty()) {
			civilizations$commitTogether(changed);
		}
	}

	@Unique
	private static void civilizations$commitTogether(List<GroupedCommit> regions) throws IOException {
		try {
			CompletableFuture.allOf(regions.stream()
				.map(region -> CompletableFuture.runAsync(() -> civilizations$commitUnchecked(region), Util.ioPool()))
				.toArray(CompletableFuture[]::new)).join();
		} catch (CompletionException failed) {
			throw new IOException("Failed to commit region files", failed.getCause());
		}
	}

	@Unique
	private static void civilizations$commitUnchecked(GroupedCommit region) {
		try {
			region.civilizations$commit();
		} catch (IOException failed) {
			throw new UncheckedIOException(failed);
		}
	}
}
