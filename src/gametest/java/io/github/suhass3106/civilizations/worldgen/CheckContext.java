package io.github.suhass3106.civilizations.worldgen;

import java.util.List;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public record CheckContext(ServerLevel level, String name, List<String> report) {
	public ServerLevel natural() {
		return dimension("natural");
	}

	public ServerLevel pads() {
		return dimension("pads");
	}

	private ServerLevel dimension(String path) {
		ServerLevel dimension = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
			Identifier.fromNamespaceAndPath("civilizations-gametest", path)));
		if (dimension == null) {
			throw new IllegalStateException("The dimension " + path + " is missing");
		}
		return dimension;
	}

	public void generate(int x, int z, int radius) {
		generate(level, x, z, radius);
	}

	public void generate(ServerLevel target, int x, int z, int radius) {
		generate(target, chunks(x, z, radius));
	}

	public static List<ChunkPos> chunks(int x, int z, int radius) {
		return ChunkPos.rangeClosed(chunkAt(x - radius, z - radius), chunkAt(x + radius, z + radius)).toList();
	}

	public void generate(ServerLevel target, List<ChunkPos> chunks) {
		generate(target, chunks, ChunkStatus.FULL);
	}

	public void generate(ServerLevel target, List<ChunkPos> chunks, ChunkStatus status) {
		chunks.forEach(chunk -> target.getChunkSource().getChunkFuture(chunk.x(), chunk.z(), status, true));
		chunks.forEach(chunk -> target.getChunkSource().getChunk(chunk.x(), chunk.z(), status, true));
	}

	private static ChunkPos chunkAt(int x, int z) {
		return new ChunkPos(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
	}

	public void fail(String text) {
		report.add("FAIL " + name + ": " + text);
	}

	public void note(String text) {
		report.add("NOTE " + name + ": " + text);
	}
}
