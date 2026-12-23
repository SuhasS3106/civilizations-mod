package io.github.suhass3106.civilizations.save;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.chunk.storage.RegionFileVersion;

public final class PackedChunk {
	private static final int LENGTH_BYTES = Integer.BYTES;
	private static final int INITIAL_BYTES = 8096;

	private final CompoundTag source;
	private final RegionFileVersion version;
	private final FutureTask<ByteBuffer> packing;

	private PackedChunk(CompoundTag source, RegionFileVersion version) {
		this.source = source;
		this.version = version;
		this.packing = new FutureTask<>(() -> pack(source, version));
	}

	public static PackedChunk start(CompoundTag source, Executor executor) {
		PackedChunk packed = new PackedChunk(source, RegionFileVersion.getSelected());
		executor.execute(packed.packing);
		return packed;
	}

	public boolean isFor(CompoundTag data) {
		return source == data;
	}

	public RegionFileVersion version() {
		return version;
	}

	public ByteBuffer finish() throws IOException {
		packing.run();
		try {
			return packing.get();
		} catch (ExecutionException failed) {
			throw new IOException("Failed to pack a chunk", failed.getCause());
		} catch (InterruptedException stopped) {
			Thread.currentThread().interrupt();
			throw new IOException("Interrupted while a chunk was packed", stopped);
		}
	}

	private static ByteBuffer pack(CompoundTag source, RegionFileVersion version) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream(INITIAL_BYTES);
		bytes.write(new byte[LENGTH_BYTES]);
		bytes.write(version.getId());
		try (DataOutputStream output = new DataOutputStream(version.wrap(bytes))) {
			NbtIo.write(source, output);
		}
		ByteBuffer packed = ByteBuffer.wrap(bytes.toByteArray());
		packed.putInt(0, packed.remaining() - LENGTH_BYTES);
		return packed;
	}
}
