package io.github.suhass3106.civilizations.save;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.IOWorker;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;

public final class RegionCommitGameTest {
	private static final ChunkPos FIRST = new ChunkPos(1, 1);
	private static final ChunkPos SECOND = new ChunkPos(2, 1);
	private static final RegionStorageInfo INFO = new RegionStorageInfo("test", Level.OVERWORLD, "chunk");
	private static final int SMALL = 9_000;
	private static final int OVERSIZED = 2_000_000;

	@FunctionalInterface
	private interface Scenario {
		void run(Path folder, RegionFileStorage storage) throws IOException;
	}

	private static RegionFileStorage open(Path folder) {
		return new RegionFileStorage(INFO, folder, true);
	}

	private static CompoundTag chunk(int seed, int bytes) {
		byte[] noise = new byte[bytes];
		new Random(seed).nextBytes(noise);
		CompoundTag tag = new CompoundTag();
		tag.putInt("seed", seed);
		tag.putByteArray("noise", noise);
		return tag;
	}

	private static CompoundTag afterCrash(Path folder, ChunkPos pos) throws IOException {
		Path copy = Files.createTempDirectory("civilizations-region-crash");
		try {
			try (Stream<Path> files = Files.list(folder)) {
				for (Path file : files.toList()) {
					Files.copy(file, copy.resolve(file.getFileName()));
				}
			}
			try (RegionFileStorage crashed = open(copy)) {
				return crashed.read(pos);
			}
		} finally {
			delete(copy);
		}
	}

	private static void delete(Path folder) throws IOException {
		try (Stream<Path> files = Files.walk(folder)) {
			for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
				Files.delete(file);
			}
		}
	}

	private static void inTempFolder(GameTestHelper context, Scenario scenario) throws IOException {
		Path folder = Files.createTempDirectory("civilizations-region");
		try {
			try (RegionFileStorage storage = open(folder)) {
				scenario.run(folder, storage);
			}
		} finally {
			delete(folder);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theHeaderWaitsForTheCommit(GameTestHelper context) throws IOException {
		inTempFolder(context, (folder, storage) -> {
			storage.write(FIRST, chunk(1, SMALL));
			storage.flush();
			storage.write(FIRST, chunk(2, SMALL));
			context.assertValueEqual(storage.read(FIRST), chunk(2, SMALL), "chunk in the running game");
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(1, SMALL), "chunk after a crash before the commit");
			storage.flush();
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(2, SMALL), "chunk after a crash after the commit");
		});
	}

	@GameTest(setupTicks = 0)
	public void oldDataStaysUntilTheCommit(GameTestHelper context) throws IOException {
		inTempFolder(context, (folder, storage) -> {
			storage.write(FIRST, chunk(1, SMALL));
			storage.flush();
			storage.write(FIRST, chunk(2, SMALL));
			storage.write(SECOND, chunk(3, SMALL));
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(1, SMALL), "chunk after a crash before the commit");
		});
	}

	@GameTest(setupTicks = 0)
	public void aRemovedChunkStaysUntilTheCommit(GameTestHelper context) throws IOException {
		inTempFolder(context, (folder, storage) -> {
			storage.write(FIRST, chunk(1, SMALL));
			storage.flush();
			storage.write(FIRST, null);
			context.assertTrue(storage.read(FIRST) == null, "the chunk is gone in the running game");
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(1, SMALL), "chunk after a crash before the commit");
			storage.flush();
			context.assertTrue(afterCrash(folder, FIRST) == null, "the chunk is gone after the commit");
		});
	}

	@GameTest(setupTicks = 0)
	public void anOversizedChunkStaysUntilTheCommit(GameTestHelper context) throws IOException {
		inTempFolder(context, (folder, storage) -> {
			storage.write(FIRST, chunk(1, OVERSIZED));
			storage.flush();
			storage.write(FIRST, chunk(2, SMALL));
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(1, OVERSIZED), "chunk after a crash before the commit");
			storage.flush();
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(2, SMALL), "chunk after a crash after the commit");
		});
	}

	@GameTest(setupTicks = 0)
	public void anOversizedChunkIsReadableAtOnce(GameTestHelper context) throws IOException {
		inTempFolder(context, (folder, storage) -> {
			storage.write(FIRST, chunk(1, OVERSIZED));
			context.assertValueEqual(storage.read(FIRST), chunk(1, OVERSIZED), "first chunk in the running game");
			storage.write(FIRST, chunk(2, OVERSIZED));
			context.assertValueEqual(storage.read(FIRST), chunk(2, OVERSIZED), "second chunk in the running game");
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(2, OVERSIZED), "chunk after a crash");
		});
	}

	@GameTest(setupTicks = 0)
	public void aLongBurstCommitsOnTheWay(GameTestHelper context) throws IOException {
		inTempFolder(context, (folder, storage) -> {
			List<ChunkPos> burst = ChunkPos.rangeClosed(new ChunkPos(0, 0), new ChunkPos(31, 9)).toList();
			for (ChunkPos pos : burst) {
				storage.write(pos, chunk(pos.x() * 100 + pos.z(), 100));
			}
			context.assertTrue(afterCrash(folder, burst.getFirst()) != null, "the first chunk of the burst is on disk");
			context.assertTrue(afterCrash(folder, burst.getLast()) == null, "the last chunk of the burst waits");
		});
	}

	@GameTest(setupTicks = 0)
	public void theLastWriteOfEachChunkReachesTheDisk(GameTestHelper context) throws IOException {
		Path folder = Files.createTempDirectory("civilizations-region");
		List<ChunkPos> burst = ChunkPos.rangeClosed(new ChunkPos(-20, -20), new ChunkPos(20, 20)).toList();
		try {
			try (SimpleRegionStorage storage = new SimpleRegionStorage(INFO, folder,
				context.getLevel().getServer().getFixerUpper(), true, DataFixTypes.CHUNK)) {
				burst.forEach(pos -> storage.write(pos, chunk(1, 500)));
				burst.forEach(pos -> storage.write(pos, chunk(pos.x() * 100 + pos.z(), 500)));
				storage.write(FIRST, IOWorker.STORE_EMPTY);
				storage.write(SECOND, chunk(7, OVERSIZED));
				storage.synchronize(true).join();
			}
			try (RegionFileStorage reopened = open(folder)) {
				for (ChunkPos pos : burst) {
					CompoundTag read = reopened.read(pos);
					if (pos.equals(FIRST)) {
						context.assertTrue(read == null, "the removed chunk is gone");
					} else {
						CompoundTag expected = pos.equals(SECOND)
							? chunk(7, OVERSIZED) : chunk(pos.x() * 100 + pos.z(), 500);
						context.assertTrue(expected.equals(read), "the last write of " + pos + " is on disk");
					}
				}
			}
		} finally {
			delete(folder);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void closeCommits(GameTestHelper context) throws IOException {
		Path folder = Files.createTempDirectory("civilizations-region");
		try {
			try (RegionFileStorage storage = open(folder)) {
				storage.write(FIRST, chunk(1, SMALL));
			}
			context.assertValueEqual(afterCrash(folder, FIRST), chunk(1, SMALL), "chunk after the close");
		} finally {
			delete(folder);
		}
		context.succeed();
	}
}
