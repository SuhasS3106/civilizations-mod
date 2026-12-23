package io.github.suhass3106.chunkprofiler;

import java.util.concurrent.locks.LockSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

final class StripPhase implements Phase {
	private static final int RADIUS = 12;
	private static final int BATCHES = 2;
	private static final long IDLE_NANOS = 50_000L;

	private final String name;
	private final int chunkX;
	private final int chunkZ;
	private int batch;

	StripPhase(String name, int x, int z) {
		this.name = name;
		this.chunkX = x >> 4;
		this.chunkZ = z >> 4;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public int chunks() {
		return (2 * RADIUS + 1) * (2 * RADIUS + 1) * BATCHES;
	}

	@Override
	public void begin(MinecraftServer server) {
	}

	@Override
	public boolean advance(MinecraftServer server) {
		ServerChunkCache source = server.overworld().getChunkSource();
		ChunkPos centre = new ChunkPos(chunkX + batch * (2 * RADIUS + 1), chunkZ);
		source.addTicketWithRadius(TicketType.FORCED, centre, RADIUS);
		ChunkPos.rangeClosed(centre, RADIUS).forEach(pos -> {
			while (source.getChunkNow(pos.x(), pos.z()) == null) {
				if (!source.pollTask()) {
					LockSupport.parkNanos(IDLE_NANOS);
				}
			}
		});
		source.removeTicketWithRadius(TicketType.FORCED, centre, RADIUS);
		batch++;
		return batch == BATCHES;
	}

	@Override
	public void end(MinecraftServer server) {
	}
}
