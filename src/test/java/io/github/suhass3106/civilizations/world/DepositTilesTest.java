package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.FakeSampler;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.Test;

class DepositTilesTest {
	private static final long SEED = 5;
	private static final Area AREA = new Area(-40, -8, 72);

	private final FakeSampler sampler = new FakeSampler();
	private final Deposits deposits = new Deposits(SEED, sampler, new SettlementSites(SEED, sampler));
	private final DepositTiles tiles = new DepositTiles();
	private final Queue<Runnable> tasks = new ArrayDeque<>();

	private Set<Deposit> expected() {
		List<Deposit> found = new ArrayList<>();
		for (int x = -2; x <= 0; x++) {
			for (int z = -1; z <= 1; z++) {
				found.addAll(deposits.inTile(x, z));
			}
		}
		return Set.copyOf(found);
	}

	@Test
	void eachTileIsCalculatedOneTimeAwayFromTheCaller() {
		assertEquals(List.of(), tiles.in(deposits, AREA, tasks::add));
		tiles.in(deposits, AREA, tasks::add);
		assertEquals(9, tasks.size());
		while (!tasks.isEmpty()) {
			tasks.remove().run();
		}
		assertEquals(expected(), Set.copyOf(tiles.in(deposits, AREA, tasks::add)));
		assertEquals(0, tasks.size());
	}

	@Test
	void aStoppedExecutorDoesNotBlockTheTileForever() {
		tiles.in(deposits, AREA, task -> {
			throw new RejectedExecutionException();
		});
		tiles.in(deposits, AREA, tasks::add);
		assertEquals(9, tasks.size());
	}
}
