package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.suhass3106.civilizations.save.GroupedCommit;
import io.github.suhass3106.civilizations.save.PackedChunk;
import io.github.suhass3106.civilizations.save.PackedStorage;
import io.github.suhass3106.civilizations.save.RegionCommit;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import net.minecraft.util.profiling.jfr.JvmProfiler;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.RegionBitmap;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionFileVersion;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RegionFile.class)
public abstract class RegionFileMixin implements GroupedCommit, PackedStorage {
	@Shadow
	@Final
	private FileChannel file;
	@Shadow
	@Final
	private RegionStorageInfo info;
	@Shadow
	@Final
	private RegionFileVersion version;
	@Unique
	private RegionCommit civilizations$pending;
	@Unique
	private boolean civilizations$externalWritten;

	@Shadow
	private void writeHeader() throws IOException {
		throw new AssertionError();
	}

	@Shadow
	protected abstract void write(ChunkPos pos, ByteBuffer data) throws IOException;

	@WrapOperation(method = "<init>(Lnet/minecraft/world/level/chunk/storage/RegionStorageInfo;Ljava/nio/file/Path;Ljava/nio/file/Path;Lnet/minecraft/world/level/chunk/storage/RegionFileVersion;Z)V",
		at = @At(value = "INVOKE", ordinal = 0,
			target = "Ljava/nio/channels/FileChannel;open(Ljava/nio/file/Path;[Ljava/nio/file/OpenOption;)Ljava/nio/channels/FileChannel;"))
	private FileChannel civilizations$openForGroupedCommits(Path path, OpenOption[] options,
			Operation<FileChannel> open) {
		civilizations$pending = new RegionCommit();
		return open.call(path, Arrays.stream(options).filter(option -> option != StandardOpenOption.DSYNC)
			.toArray(OpenOption[]::new));
	}

	@WrapOperation(method = {"write", "clear"}, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/chunk/storage/RegionFile;writeHeader()V"))
	private void civilizations$delayHeader(RegionFile region, Operation<Void> write) {
		if (civilizations$pending == null) {
			write.call(region);
		} else {
			civilizations$pending.headerChanged();
		}
	}

	@WrapOperation(method = {"write", "clear"}, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/chunk/storage/RegionBitmap;free(II)V"))
	private void civilizations$delayFree(RegionBitmap sectors, int position, int size, Operation<Void> free) {
		if (civilizations$pending == null) {
			free.call(sectors, position, size);
		} else {
			civilizations$pending.afterHeader(() -> free.call(sectors, position, size));
		}
	}

	@WrapOperation(method = "write", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/chunk/storage/RegionFile$CommitOp;run()V"))
	private void civilizations$delayExternalFile(@Coerce Object change, Operation<Void> run) {
		if (civilizations$pending == null) {
			run.call(change);
		} else {
			civilizations$pending.afterHeader(() -> run.call(change));
		}
	}

	@WrapOperation(method = "clear", at = @At(value = "INVOKE",
		target = "Ljava/nio/file/Files;deleteIfExists(Ljava/nio/file/Path;)Z"))
	private boolean civilizations$delayDelete(Path external, Operation<Boolean> delete) {
		if (civilizations$pending == null) {
			return delete.call(external);
		}
		civilizations$pending.afterHeader(() -> Files.deleteIfExists(external));
		return false;
	}

	@Inject(method = "writeToExternalFile", at = @At("HEAD"))
	private void civilizations$noteExternalFile(Path path, ByteBuffer data, CallbackInfoReturnable<?> callback) {
		civilizations$externalWritten = true;
	}

	@Inject(method = "write", at = @At("RETURN"))
	private void civilizations$commitAfterWrite(ChunkPos pos, ByteBuffer data, CallbackInfo callback) throws IOException {
		boolean external = civilizations$externalWritten;
		civilizations$externalWritten = false;
		civilizations$commitIf(external);
	}

	@Inject(method = "clear", at = @At("RETURN"))
	private void civilizations$commitAfterClear(ChunkPos pos, CallbackInfo callback) throws IOException {
		civilizations$commitIf(false);
	}

	@Unique
	private void civilizations$commitIf(boolean needed) throws IOException {
		if (civilizations$pending != null && (needed || civilizations$pending.full())) {
			civilizations$commit();
		}
	}

	@Inject(method = "flush", at = @At("HEAD"))
	private void civilizations$commitOnFlush(CallbackInfo callback) throws IOException {
		civilizations$commit();
	}

	@Inject(method = "close", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/chunk/storage/RegionFile;padToFullSector()V"))
	private void civilizations$commitOnClose(CallbackInfo callback) throws IOException {
		civilizations$commit();
	}

	@Override
	public boolean civilizations$write(ChunkPos pos, PackedChunk chunk) throws IOException {
		if (chunk.version() != version) {
			return false;
		}
		ByteBuffer packed = chunk.finish();
		JvmProfiler.INSTANCE.onRegionFileWrite(info, pos, version, packed.getInt(0));
		write(pos, packed);
		return true;
	}

	@Override
	public synchronized boolean civilizations$hasChanges() {
		return civilizations$pending != null && civilizations$pending.hasChanges();
	}

	@Override
	public synchronized void civilizations$commit() throws IOException {
		if (civilizations$pending != null) {
			civilizations$pending.commit(file, this::writeHeader);
		}
	}
}
