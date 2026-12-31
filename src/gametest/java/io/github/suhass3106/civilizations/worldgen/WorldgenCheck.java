package io.github.suhass3106.civilizations.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

public final class WorldgenCheck implements ModInitializer {
	private static final Map<String, Consumer<CheckContext>> CHECKS = new LinkedHashMap<>();
	private static final Map<String, BiConsumer<CheckContext, Runnable>> BENCHES = new LinkedHashMap<>();
	private static final Set<String> ONLY_BY_NAME = new HashSet<>();
	private static final String EVERYTHING = ".*";
	private static boolean ran;

	public static void register(String name, Consumer<CheckContext> check) {
		CHECKS.put(name, check);
	}

	static void registerBench(String name, BiConsumer<CheckContext, Runnable> bench) {
		BENCHES.put(name, bench);
	}

	static void registerNamedBench(String name, BiConsumer<CheckContext, Runnable> bench) {
		registerBench(name, bench);
		ONLY_BY_NAME.add(name);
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
			DepositChecks.register();
			ClaimChecks.register();
			FlagChecks.register();
			KingdomChecks.register();
			RoyalScreenChecks.register();
			ForecastChecks.register();
			HeightChecks.register();
			RiverChecks.register();
			RailChecks.register();
			registerBench(LivingCheck.NAME, LivingCheck::start);
			registerBench(TickBenchCheck.NAME, TickBenchCheck::start);
			registerNamedBench(VehicleFireCheck.NAME, VehicleFireCheck::start);
			BattleBenchCheck.register();
			BattlePairsCheck.register();
			FleetPairsCheck.register();
			FlightCheck.register();
			ManyPlayersCheck.register();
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
		String filter = System.getProperty("civilizations.worldgenCheck.filter", EVERYTHING);
		CHECKS.forEach((name, check) -> {
			if (name.matches(filter)) {
				run(new CheckContext(server.overworld(), name, report), check);
			}
		});
		Runnable done = () -> {
			write(Path.of(System.getProperty("civilizations.worldgenCheck.report")), report);
			server.halt(false);
		};
		List<String> selected = BENCHES.keySet().stream().filter(name -> name.matches(filter))
			.filter(name -> !filter.equals(EVERYTHING) || !ONLY_BY_NAME.contains(name)).toList();
		runBenches(server, selected, report, done);
	}

	private static void runBenches(MinecraftServer server, List<String> names, List<String> report, Runnable done) {
		if (names.isEmpty()) {
			done.run();
			return;
		}
		String name = names.getFirst();
		List<String> unfinished = new ArrayList<>(report);
		unfinished.add("FAIL " + name + ": not complete");
		write(Path.of(System.getProperty("civilizations.worldgenCheck.report")), unfinished);
		BENCHES.get(name).accept(new CheckContext(server.overworld(), name, report),
			() -> runBenches(server, names.subList(1, names.size()), report, done));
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
