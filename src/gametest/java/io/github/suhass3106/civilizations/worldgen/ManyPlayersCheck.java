package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.military.bench.ManyPlayersBench;
import io.github.suhass3106.civilizations.military.bench.ManyPlayersBench.RunResult;
import io.github.suhass3106.civilizations.military.bench.ManyPlayersBench.Summary;
import io.github.suhass3106.civilizations.military.bench.TickSections;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

final class ManyPlayersCheck {
	static final String NAME = "manyPlayers";
	private static final int GENERATED_RADIUS = 80;
	private static final int ARENA_HALF = 24;
	private static final int ARENA_HEIGHT = 12;

	private enum Phase {
		WARMUP, PEACE, BATTLE, DONE
	}

	private final CheckContext context;
	private final Runnable done;
	private final ManyPlayersBench bench = new ManyPlayersBench();
	private final List<ServerPlayer> players = new ArrayList<>();
	private final List<SentBytes> sentBytes = new ArrayList<>();
	private final List<RunResult> results = new ArrayList<>();
	private final long[] runSamples = new long[ManyPlayersBench.RUN_TICKS];
	private Phase phase = Phase.WARMUP;
	private int tickInPhase;
	private int runIndex;
	private long tickStartNs;
	private long worldEndNs;
	private long peaceBytesStart;
	private double peaceKbPerPlayerSec;
	private long runBytesStart;

	private ManyPlayersCheck(CheckContext context, Runnable done) {
		this.context = context;
		this.done = done;
	}

	static void register() {
		WorldgenCheck.registerNamedBench(NAME, ManyPlayersCheck::start);
	}

	static void start(CheckContext context, Runnable done) {
		ManyPlayersCheck check = new ManyPlayersCheck(context, done);
		check.setup();
		ServerTickEvents.START_SERVER_TICK.register(check::beforeTick);
		ServerTickEvents.END_LEVEL_TICK.register(level -> check.worldEndNs = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> check.afterTick());
	}

	private void setup() {
		ServerLevel level = context.level();
		int ax = 0;
		int az = 0;
		int bx = ManyPlayersBench.NEAR_APART_BLOCKS;
		int bz = 0;
		context.generate(ax, az, GENERATED_RADIUS);
		context.generate(bx, bz, GENERATED_RADIUS);
		int ay = Math.max(64, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ax, az));
		int by = Math.max(64, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz));
		flattenArena(level, new BlockPos(ax, ay, az));
		flattenArena(level, new BlockPos(bx, by, bz));
		bench.setupKingdoms(CivServer.get(level.getServer()).state(),
			new Vec3d(ax + 0.5, ay + 1.0, az + 0.5),
			new Vec3d(bx + 0.5, by + 1.0, bz + 0.5));
		for (int i = 0; i < ManyPlayersBench.PLAYERS; i++) {
			SentBytes counter = new SentBytes(level.registryAccess());
			sentBytes.add(counter);
			boolean firstSite = i < ManyPlayersBench.PLAYERS / 2;
			double px = (firstSite ? ax : bx) + 0.5 + (i % 4 - 1.5) * 4.0;
			double py = (firstSite ? ay : by) + 1.0;
			double pz = (firstSite ? az : bz) + 12.0;
			ServerPlayer player = BenchSupport.player(level, px, py, pz, counter);
			player.setGameMode(GameType.SURVIVAL);
			players.add(player);
		}
		bench.assignPlayers(CivServer.get(level.getServer()).state(), players);
		CivServer.get(level.getServer()).viewSync().open(players.get(0));
		CivServer.get(level.getServer()).viewSync().open(players.get(4));
		int totalTicks = ManyPlayersBench.WARMUP_TICKS + ManyPlayersBench.PEACE_TICKS
			+ ManyPlayersBench.RUNS * ManyPlayersBench.RUN_TICKS + 200;
		level.getServer().tickRateManager().requestGameToSprint(totalTicks);
	}

	private static void flattenArena(ServerLevel level, BlockPos centre) {
		for (int x = -ARENA_HALF; x <= ARENA_HALF; x++) {
			for (int z = -ARENA_HALF; z <= ARENA_HALF; z++) {
				for (int y = ARENA_HEIGHT; y > 0; y--) {
					level.setBlock(centre.offset(x, y, z), Blocks.AIR.defaultBlockState(),
						Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
				level.setBlock(centre.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	private void beforeTick(MinecraftServer server) {
		if (phase == Phase.DONE) {
			return;
		}
		tickStartNs = System.nanoTime();
		for (int i = 0; i < players.size(); i++) {
			if (sentBytes.get(i).takeBatchFinished()) {
				players.get(i).connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(64.0F));
			}
		}
		if (phase == Phase.BATTLE) {
			bench.keepBattlesRunning(context.level());
		}
	}

	private void afterTick() {
		if (phase == Phase.DONE || tickStartNs == 0 || worldEndNs == 0) {
			return;
		}
		long endNs = System.nanoTime();
		switch (phase) {
			case WARMUP -> {
				tickInPhase++;
				if (tickInPhase >= ManyPlayersBench.WARMUP_TICKS) {
					phase = Phase.PEACE;
					tickInPhase = 0;
					peaceBytesStart = totalSentBytes();
				}
			}
			case PEACE -> {
				tickInPhase++;
				if (tickInPhase >= ManyPlayersBench.PEACE_TICKS) {
					long delta = totalSentBytes() - peaceBytesStart;
					peaceKbPerPlayerSec = ManyPlayersBench.kbPerPlayerSec(
						delta, ManyPlayersBench.PLAYERS, ManyPlayersBench.PEACE_TICKS);
					phase = Phase.BATTLE;
					tickInPhase = 0;
					runIndex = 0;
					bench.keepBattlesRunning(context.level());
					runBytesStart = totalSentBytes();
				}
			}
			case BATTLE -> {
				runSamples[tickInPhase] = Math.max(0L, endNs - worldEndNs);
				tickInPhase++;
				if (tickInPhase >= ManyPlayersBench.RUN_TICKS) {
					long delta = totalSentBytes() - runBytesStart;
					double p50 = TickSections.percentile(runSamples, 50);
					double p95 = TickSections.percentile(runSamples, 95);
					double max = TickSections.percentile(runSamples, 100);
					double kbPerSec = ManyPlayersBench.kbPerPlayerSec(
						delta, ManyPlayersBench.PLAYERS, ManyPlayersBench.RUN_TICKS);
					results.add(new RunResult(runIndex + 1, p50, p95, max, kbPerSec));
					runIndex++;
					tickInPhase = 0;
					if (runIndex >= ManyPlayersBench.RUNS) {
						finish();
					} else {
						runBytesStart = totalSentBytes();
					}
				}
			}
			case DONE -> {
			}
		}
	}

	private long totalSentBytes() {
		long sum = 0;
		for (SentBytes counter : sentBytes) {
			sum += counter.total();
		}
		return sum;
	}

	private void finish() {
		phase = Phase.DONE;
		long savedBytes = ManyPlayersBench.measureCompressedSaveBytes(
			CivServer.get(context.level().getServer()).state());
		for (ServerPlayer player : players) {
			context.level().getServer().getPlayerList().remove(player);
		}
		Summary summary = new Summary(results, peaceKbPerPlayerSec, savedBytes);
		StringBuilder report = new StringBuilder();
		report.append(String.format(Locale.ROOT,
			"ManyPlayersBench: mod p50=%.3f ms, p95=%.3f ms (limit %.1f), max=%.3f ms (limit %.1f), "
				+ "battle=%.2f kB/player/s (limit %.1f), peace=%.2f kB/player/s (limit %.1f), save=%d bytes",
			summary.overallP50Ms(), summary.overallP95Ms(), ManyPlayersBench.LIMIT_P95_MS,
			summary.overallMaxMs(), ManyPlayersBench.LIMIT_MAX_MS,
			summary.overallBattleKbPerPlayerSec(), ManyPlayersBench.LIMIT_BATTLE_KB_PER_SEC,
			summary.peaceKbPerPlayerSec(), ManyPlayersBench.LIMIT_PEACE_KB_PER_SEC,
			summary.compressedSaveBytes()));
		for (RunResult run : summary.runs()) {
			report.append(String.format(Locale.ROOT,
				"%n  Run %d: p50=%.3f ms, p95=%.3f ms, max=%.3f ms, battle=%.2f kB/player/s",
				run.run(), run.p50Ms(), run.p95Ms(), run.maxMs(), run.battleKbPerPlayerSec()));
		}
		List<String> over = summary.overLimit();
		if (!over.isEmpty()) {
			report.append("\n  Over limit: ").append(String.join("; ", over));
		}
		context.report().add("PASS " + NAME + ": " + report);
		done.run();
	}
}
