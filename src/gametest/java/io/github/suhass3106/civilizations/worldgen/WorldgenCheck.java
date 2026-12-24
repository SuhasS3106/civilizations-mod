package io.github.suhass3106.civilizations.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

public final class WorldgenCheck implements ModInitializer {
	private static final Map<String, Consumer<CheckContext>> CHECKS = new LinkedHashMap<>();
	private static boolean ran;

	public static void register(String name, Consumer<CheckContext> check) {
		CHECKS.put(name, check);
	}

	@Override
	public void onInitialize() {
		if (Boolean.getBoolean("civilizations.worldgenCheck")) {
			PadChecks.register();
			SettlementChecks.register();
			CoastChecks.register();
			RoadChecks.register();
			StartChecks.register();
			TerritoryChecks.register();
			ClaimChecks.register();
			FlagChecks.register();
			KingdomChecks.register();
			RoyalScreenChecks.register();
			ForecastChecks.register();
			HeightChecks.register();
			RiverChecks.register();
			ServerTickEvents.END_SERVER_TICK.register(server -> {
				if (!ran) {
					ran = true;
					run(server);
				}
			});
		}
	}

	private static void run(MinecraftServer server) {
		List<String> report = new ArrayList<>();
		String filter = System.getProperty("civilizations.worldgenCheck.filter", ".*");
		CHECKS.forEach((name, check) -> {
			if (name.matches(filter)) {
				run(new CheckContext(server.overworld(), name, report), check);
			}
		});
		Runnable done = () -> {
			write(Path.of(System.getProperty("civilizations.worldgenCheck.report")), report);
			server.halt(false);
		};
		Runnable runBench = () -> {
			if (TickBenchCheck.NAME.matches(filter)) {
				TickBenchCheck.start(new CheckContext(server.overworld(), TickBenchCheck.NAME, report), done);
			} else {
				done.run();
			}
		};
		if (LivingCheck.NAME.matches(filter)) {
			LivingCheck.start(new CheckContext(server.overworld(), LivingCheck.NAME, report), runBench);
		} else {
			runBench.run();
		}
	}

	private static void run(CheckContext context, Consumer<CheckContext> check) {
		int before = context.report().size();
		long start = System.nanoTime();
		try {
			check.accept(context);
		} catch (RuntimeException e) {
			context.fail(e.toString());
		}
		boolean passed = context.report().stream().skip(before).noneMatch(line -> line.startsWith("FAIL"));
		if (passed) {
			context.report().add("PASS " + context.name() + " (" + (System.nanoTime() - start) / 1_000_000 + " ms)");
		}
	}

	private static void write(Path file, List<String> report) {
		try {
			Files.createDirectories(file.getParent());
			Files.write(file, report);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
