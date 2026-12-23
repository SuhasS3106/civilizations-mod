package io.github.suhass3106.chunkprofiler;

import com.sun.management.OperatingSystemMXBean;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChunkProfiler implements ModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger(ChunkProfiler.class);
	private static final OperatingSystemMXBean SYSTEM =
		(OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
	private static final int LANES = Integer.getInteger("chunkProfiler.lanes", 2);
	private static final String PHASES = System.getProperty("chunkProfiler.phases", ".*");
	private static final int LANE_SPACING = 6000;
	private static final int WARM_UP_X = 60000;

	private final List<String> report = new ArrayList<>();
	private final Queue<Phase> phases = new ArrayDeque<>();
	private StackReport stacks;
	private Phase active;
	private long startWall;
	private long startCpu;

	@Override
	public void onInitialize() {
		phases.add(new StripPhase("warm up", WARM_UP_X, 0));
		for (int lane = 0; lane < LANES; lane++) {
			phases.add(new StripPhase("strip", 0, (lane + 1) * LANE_SPACING));
		}
		for (int lane = 0; lane < (LANES + 1) / 2; lane++) {
			phases.add(new FlightPhase("flight", 0, -(lane + 1) * LANE_SPACING));
		}
		phases.removeIf(phase -> !phase.name().matches(PHASES));
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
	}

	private void tick(MinecraftServer server) {
		if (active == null) {
			start(server);
		}
		if (active != null && active.advance(server)) {
			finish(server);
		}
	}

	private void start(MinecraftServer server) {
		active = phases.poll();
		if (active == null) {
			return;
		}
		if (stacks == null && active.measured()) {
			stacks = StackReport.start();
		}
		active.begin(server);
		startWall = System.nanoTime();
		startCpu = SYSTEM.getProcessCpuTime();
	}

	private void finish(MinecraftServer server) {
		double wallMs = (System.nanoTime() - startWall) / 1e6;
		double cpuMs = (SYSTEM.getProcessCpuTime() - startCpu) / 1e6;
		String row = String.format(Locale.ROOT, "%s\t%d\t%.0f\t%.0f", active.name(), active.chunks(), wallMs, cpuMs);
		LOGGER.info("phase {}", row);
		if (active.measured()) {
			report.add(row);
		}
		active.end(server);
		active = null;
		if (phases.isEmpty()) {
			report.add("");
			report.addAll(stacks.finish());
			write();
			server.halt(false);
		}
	}

	private void write() {
		Path file = Path.of(System.getProperty("chunkProfiler.report"));
		try {
			Files.createDirectories(file.getParent());
			Files.write(file, report);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
