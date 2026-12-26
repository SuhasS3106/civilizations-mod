package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.military.bench.AttackLog;
import io.github.suhass3106.civilizations.military.bench.BenchScript;
import io.github.suhass3106.civilizations.military.bench.BenchScript.Scene;
import io.github.suhass3106.civilizations.military.bench.TickSections;
import io.github.suhass3106.civilizations.military.bench.TickSections.Section;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import java.io.IOException;
import java.lang.management.CompilationMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BattleBenchCheck {
	private static final int KINGDOMS = 20;
	private static final int GENERATED_RADIUS = 112;
	private static final int FIELD_HALF_DEPTH = 18;
	private static final int FIELD_HALF_LENGTH = (int) BenchScript.HALF_LENGTH + 2;
	private static final int FIELD_HEIGHT = 12;
	private static final int SETTLE_TICKS = 200;
	private static final int WARMUP_TICKS = 200;
	private static final int MEASURE_TICKS = Integer.getInteger("civilizations.battleBench.ticks", 12_000);
	private static final int TICKS_PER_SECOND = 20;
	private static final double SOLDIERS_P95_MS = 13.0;
	private static final double BLASTS_P95_MS = 2.0;
	private static final double TOTAL_P95_MS = 30.0;
	private static final double LONGEST_TICK_MS = 100.0;
	private static final double BYTES_PER_SECOND = 100_000.0;
	private static final double CITIZEN_RANGE = 128.0;
	private static final int CITIZEN_CHECK_INTERVAL = 20;
	private static final double SLOW_TICK_MS = 50.0;
	private static final double NANOSECONDS_PER_MILLISECOND = 1_000_000.0;
	private static final Set<Section> SOLDIERS =
		EnumSet.of(Section.MOVEMENT, Section.THINKING, Section.HITS, Section.ARROWS);

	private final CheckContext context;
	private final int size;
	private final Scene scene;
	private final Runnable done;
	private final TickSections sections = new TickSections(System::nanoTime);
	private final AttackLog log = new AttackLog();
	private final long[] totals = new long[WARMUP_TICKS + MEASURE_TICKS];
	private final int[] arrows = new int[MEASURE_TICKS];
	private final List<String> problems = new ArrayList<>();
	private final List<String> slowTicks = new ArrayList<>();
	private long collectedBefore;
	private long compiledBefore;
	private long loadedClassesBefore;
	private int longBattleTicks;
	private int fewestCitizens = Integer.MAX_VALUE;
	private SentBytes sent;
	private ServerPlayer player;
	private BenchScript script;
	private Vec3 centre;
	private long tickStart;
	private long bytesBefore;
	private int tick = -SETTLE_TICKS;
	private boolean finished;

	private BattleBenchCheck(CheckContext context, int size, Scene scene, Runnable done) {
		this.context = context;
		this.size = size;
		this.scene = scene;
		this.done = done;
	}

	static void register() {
		for (int size : new int[] {0, 80, 120, 160, 200, 240, 300}) {
			register("battleBodies" + size, size, Scene.BODIES);
		}
		register("battleBlasts240", 240, Scene.BLASTS);
		register("battleCitizens240", 240, Scene.CITIZENS);
	}

	private static void register(String name, int size, Scene scene) {
		WorldgenCheck.registerNamedBench(name, (context, done) -> start(context, size, scene, done));
	}

	private static void start(CheckContext context, int size, Scene scene, Runnable done) {
		BattleBenchCheck bench = new BattleBenchCheck(context, size, scene, done);
		bench.setup();
		ServerTickEvents.START_SERVER_TICK.register(bench::beforeTick);
		ServerTickEvents.END_SERVER_TICK.register(server -> bench.afterTick());
	}

	private void setup() {
		ServerLevel level = context.level();
		SettlementSite capital = SettlementChecks.site(context, true, 0, 0);
		context.generate(capital.x(), capital.z(), GENERATED_RADIUS);
		BenchSupport.foundKingdoms(level, KINGDOMS);
		clearField(level, new BlockPos(capital.x(), capital.surfaceY(), capital.z()));
		centre = new Vec3(capital.x() + 0.5, capital.surfaceY() + 1, capital.z() + 0.5);
		sent = new SentBytes(level.registryAccess());
		player = BenchSupport.player(level, centre.x, centre.y + FIELD_HEIGHT, centre.z, sent);
		player.setGameMode(GameType.SPECTATOR);
		script = new BenchScript(level, centre, size, scene, sections, log);
		level.getServer().tickRateManager().requestGameToSprint(SETTLE_TICKS + WARMUP_TICKS + MEASURE_TICKS);
	}

	private static void clearField(ServerLevel level, BlockPos ground) {
		for (int x = -FIELD_HALF_DEPTH; x <= FIELD_HALF_DEPTH; x++) {
			for (int z = -FIELD_HALF_LENGTH; z <= FIELD_HALF_LENGTH; z++) {
				for (int y = FIELD_HEIGHT; y > 0; y--) {
					level.setBlock(ground.offset(x, y, z), Blocks.AIR.defaultBlockState(),
						Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
				level.setBlock(ground.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	private void beforeTick(MinecraftServer server) {
		if (finished) {
			return;
		}
		tickStart = System.nanoTime();
		if (sent.takeBatchFinished()) {
			player.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(64.0F));
		}
		if (tick == 0) {
			script.start();
		}
		if (tick >= 0) {
			script.tick();
		}
		if (tick == WARMUP_TICKS) {
			sections.clear();
			bytesBefore = sent.total();
		}
	}

	private void afterTick() {
		if (finished || tickStart == 0) {
			return;
		}
		if (tick >= 0) {
			totals[tick] = System.nanoTime() - tickStart;
			recordSlowTick();
			sections.endTick();
			if (tick % CITIZEN_CHECK_INTERVAL == 0) {
				protectCitizens();
			}
		}
		if (tick >= WARMUP_TICKS) {
			arrows[tick - WARMUP_TICKS] = script.arrows();
		}
		tick++;
		if (tick == totals.length) {
			finished = true;
			report();
		}
	}

	private void recordSlowTick() {
		long collected = collectorMilliseconds();
		long compiled = compilerMilliseconds();
		long loadedClasses = ManagementFactory.getClassLoadingMXBean().getTotalLoadedClassCount();
		double total = totals[tick] / NANOSECONDS_PER_MILLISECOND;
		double allSections = sections.current(EnumSet.allOf(Section.class));
		double battle = tick < WARMUP_TICKS ? total : allSections;
		if (battle > LONGEST_TICK_MS) {
			longBattleTicks++;
		}
		if (total > SLOW_TICK_MS) {
			double movement = sections.current(EnumSet.of(Section.MOVEMENT));
			double thinking = sections.current(EnumSet.of(Section.THINKING));
			double hits = sections.current(EnumSet.of(Section.HITS));
			double arrowsMs = sections.current(EnumSet.of(Section.ARROWS));
			double explode = script.lastExplodeNs() / NANOSECONDS_PER_MILLISECOND;
			double rays = script.lastRaysNs() / NANOSECONDS_PER_MILLISECOND;
			double world = Math.max(0.0, total - allSections);
			String slowest = slowestPart(movement, thinking, hits, arrowsMs, explode, rays, world);
			slowTicks.add(String.format(Locale.ROOT,
				"slow tick %d: %.1f ms (slowest=%s), movement=%.1f, thinking=%.1f, hits=%.1f, arrows=%.1f, "
					+ "explode=%.1f, rays=%.1f, world=%.1f, gc=%d ms, jit=%d ms, +classes=%d, %d kingdoms",
				tick, total, slowest, movement, thinking, hits, arrowsMs, explode, rays, world,
				collected - collectedBefore, compiled - compiledBefore, loadedClasses - loadedClassesBefore,
				BenchSupport.kingdoms(context.level())));
		}
		collectedBefore = collected;
		compiledBefore = compiled;
		loadedClassesBefore = loadedClasses;
	}

	private static String slowestPart(double movement, double thinking, double hits, double arrowsMs,
			double explode, double rays, double world) {
		String name = "world";
		double best = world;
		if (movement > best) {
			name = "movement";
			best = movement;
		}
		if (thinking > best) {
			name = "thinking";
			best = thinking;
		}
		if (hits > best) {
			name = "hits";
			best = hits;
		}
		if (arrowsMs > best) {
			name = "arrows";
			best = arrowsMs;
		}
		if (explode > best) {
			name = "explode";
			best = explode;
		}
		if (rays > best) {
			name = "rays";
			best = rays;
		}
		return String.format(Locale.ROOT, "%s:%.1fms", name, best);
	}

	private static long collectorMilliseconds() {
		return ManagementFactory.getGarbageCollectorMXBeans().stream()
			.mapToLong(GarbageCollectorMXBean::getCollectionTime).sum();
	}

	private static long compilerMilliseconds() {
		CompilationMXBean bean = ManagementFactory.getCompilationMXBean();
		return bean != null && bean.isCompilationTimeMonitoringSupported() ? bean.getTotalCompilationTime() : 0L;
	}

	private List<CitizenEntity> citizensNear() {
		return context.level().getEntitiesOfClass(CitizenEntity.class,
			AABB.ofSize(centre, CITIZEN_RANGE * 2, CITIZEN_RANGE * 2, CITIZEN_RANGE * 2),
			citizen -> citizen.getClass() == CitizenEntity.class);
	}

	private void protectCitizens() {
		List<CitizenEntity> citizens = citizensNear();
		citizens.forEach(citizen -> citizen.setInvulnerable(true));
		fewestCitizens = Math.min(fewestCitizens, citizens.size());
	}

	private void limit(String name, double value, double limit) {
		if (value > limit) {
			problems.add(String.format(Locale.ROOT, "%s is %.2f, limit %.2f", name, value, limit));
		}
	}

	private void report() {
		long[] measured = Arrays.copyOfRange(totals, WARMUP_TICKS, totals.length);
		double bytesPerSecond = (sent.total() - bytesBefore) / ((double) MEASURE_TICKS / TICKS_PER_SECOND);
		limit("soldiers p95 ms", sections.percentile(SOLDIERS, 95), SOLDIERS_P95_MS);
		limit("blasts p95 ms", sections.percentile(EnumSet.of(Section.BLASTS), 95), BLASTS_P95_MS);
		limit("total p95 ms", TickSections.percentile(measured, 95), TOTAL_P95_MS);
		limit("battle ticks above 100 ms", longBattleTicks, 1);
		limit("bytes each second", bytesPerSecond, BYTES_PER_SECOND);
		int living = script.fewestLiving();
		if (living != size) {
			problems.add("living soldiers: " + living + " of " + size);
		}
		if (size > 0 && (log.size() == 0 || script.replaced() == 0)) {
			problems.add("no fight: " + log.size() + " attacks, " + script.replaced() + " dead");
		}
		for (Section section : Section.values()) {
			context.note(line(section.name().toLowerCase(Locale.ROOT), sections, EnumSet.of(section)));
		}
		context.note(line("all soldiers", sections, SOLDIERS));
		context.note(String.format(Locale.ROOT, "total tick p50=%.2f p95=%.2f max=%.2f ms, first %d ticks max=%.2f ms",
			TickSections.percentile(measured, 50), TickSections.percentile(measured, 95),
			TickSections.percentile(measured, 100), WARMUP_TICKS,
			TickSections.percentile(Arrays.copyOf(totals, WARMUP_TICKS), 100)));
		context.note(String.format(Locale.ROOT,
			"%d ticks, %d attacks, %d dead, arrows mean %.1f max %d, %.0f bytes each second (%d packets not counted)",
			MEASURE_TICKS, log.size(), script.replaced(), Arrays.stream(arrows).average().orElse(0),
			Arrays.stream(arrows).max().orElse(0), bytesPerSecond, sent.failures()));
		Runtime runtime = Runtime.getRuntime();
		slowTicks.forEach(context::note);
		context.note(String.format(Locale.ROOT, "%d kingdoms, fewest other citizens %d, at the end %d, %d MB used, processor %s",
			BenchSupport.kingdoms(context.level()), fewestCitizens, citizensNear().size(), (runtime.totalMemory() - runtime.freeMemory()) >> 20,
			System.getenv("PROCESSOR_IDENTIFIER")));
		writeLog();
		script.stop();
		context.level().getServer().getPlayerList().remove(player);
		sent.close();
		if (problems.isEmpty()) {
			context.report().add("PASS " + context.name());
		} else if (scene == Scene.CITIZENS) {
			problems.forEach(problem -> context.note("above the limit: " + problem));
		} else {
			problems.forEach(context::fail);
		}
		done.run();
	}

	private static String line(String name, TickSections sections, Set<Section> selected) {
		return String.format(Locale.ROOT, "%s p50=%.2f p95=%.2f max=%.2f ms", name, sections.percentile(selected, 50),
			sections.percentile(selected, 95), sections.percentile(selected, 100));
	}

	private void writeLog() {
		Path report = Path.of(System.getProperty("civilizations.worldgenCheck.report"));
		try {
			log.write(report.resolveSibling("../battle-bench/" + context.name() + ".csv").normalize());
		} catch (IOException e) {
			problems.add("The attack log was not written: " + e);
		}
	}
}
