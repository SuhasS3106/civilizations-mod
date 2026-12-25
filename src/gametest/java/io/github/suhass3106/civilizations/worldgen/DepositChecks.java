package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.DepositTiles;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

final class DepositChecks {
	private static final int SQUARE_CHUNKS = Deposits.SQUARE_TILES * Deposits.TILE_CHUNKS;
	private static final long WAIT_LIMIT_MS = 60_000;
	private static final long CALL_LIMIT_MS = 20;

	private DepositChecks() {
	}

	static void register() {
		WorldgenCheck.register("depositsOfARealWorldReachTheMap", DepositChecks::reachTheMap);
	}

	private static void reachTheMap(CheckContext context) {
		CivServer civ = CivServer.get(context.level().getServer());
		Deposits deposits = WorldPlan.of(context.level()).orElseThrow().deposits();
		Area area = new Area(0, 0, SQUARE_CHUNKS);
		DepositTiles tiles = new DepositTiles();
		long start = System.nanoTime();
		tiles.in(civ, context.level(), area);
		long firstCall = millisSince(start);
		Set<Deposit> expected = Set.copyOf(square(deposits));
		while (!Set.copyOf(tiles.in(civ, context.level(), area)).equals(expected) && millisSince(start) < WAIT_LIMIT_MS) {
			LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
		}
		List<Deposit> found = tiles.in(civ, context.level(), area);
		long coal = found.stream().filter(deposit -> deposit.kind() == Kind.COAL).count();
		long oil = found.stream().filter(deposit -> deposit.kind() == Kind.OIL).count();
		context.note("first call " + firstCall + " ms, all tiles after " + millisSince(start) + " ms, coal " + coal + ", oil "
			+ oil);
		if (!Set.copyOf(found).equals(expected)) {
			context.fail("the map has " + found.size() + " deposits and the world has " + expected.size());
		}
		if (oil == 0 || firstCall > CALL_LIMIT_MS) {
			context.fail("oil " + oil + ", first call " + firstCall + " ms");
		}
	}

	private static List<Deposit> square(Deposits deposits) {
		List<Deposit> found = new ArrayList<>();
		for (int x = 0; x < Deposits.SQUARE_TILES; x++) {
			for (int z = 0; z < Deposits.SQUARE_TILES; z++) {
				found.addAll(deposits.inTile(x, z));
			}
		}
		return found;
	}

	private static long millisSince(long start) {
		return (System.nanoTime() - start) / 1_000_000;
	}
}
