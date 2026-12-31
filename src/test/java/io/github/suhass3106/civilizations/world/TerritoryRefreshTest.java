package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.LandChange;
import io.github.suhass3106.civilizations.sim.kingdom.LandNews;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.world.FakePlan;
import io.github.suhass3106.civilizations.sim.world.FakeSampler;
import io.github.suhass3106.civilizations.sim.world.Land;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.Test;

class TerritoryRefreshTest {
	private final Queue<Runnable> work = new ArrayDeque<>();
	private final TestServer server = new TestServer();
	private final CivWorldState state = new CivWorldState();
	private final Kingdom planter = Kingdoms.create(state, "Planter", 0x123456);
	private final TerritoryService service = new TerritoryService();
	private final List<LandChange> changes = new ArrayList<>();

	TerritoryRefreshTest() {
		service.setTestPlan(new FakePlan(5L, new FakeSampler().land((x, z) -> Land.OTHER)));
		service.onChange(changes::add);
		land();
	}

	private Territory land() {
		return service.current(state).orElseThrow();
	}

	private Optional<Integer> kingdomAt(int chunkX, int chunkZ) {
		return land().holderAt(chunkX, chunkZ).map(Territory.Holder::kingdomId);
	}

	private void plantTown(int chunkX, int chunkZ) {
		int id = state.villages.size() + 1;
		Village village = new Village(id, "Town " + id, new Pos(chunkX * 16 + 8, 64, chunkZ * 16 + 8), id);
		state.villages.add(village);
		Kingdoms.addVillage(state, planter, village);
	}

	private void refresh() {
		service.refresh(state, work::add, server);
	}

	private void runAll() {
		while (!work.isEmpty()) {
			work.remove().run();
			server.tick();
		}
	}

	@Test
	void theOldLandStaysUntilTheNewLandIsReady() {
		plantTown(25, 0);
		refresh();
		assertEquals(Optional.empty(), kingdomAt(25, 0));
		runAll();
		assertEquals(Optional.of(planter.id), kingdomAt(25, 0));
	}

	@Test
	void noChangeGivesNoWork() {
		refresh();
		assertTrue(work.isEmpty());
		plantTown(25, 0);
		refresh();
		runAll();
		refresh();
		assertTrue(work.isEmpty());
	}

	@Test
	void aSecondChangeDuringTheWorkIsNotLost() {
		plantTown(25, 0);
		refresh();
		plantTown(200, 0);
		refresh();
		assertEquals(1, work.size());
		runAll();
		assertEquals(Optional.of(planter.id), kingdomAt(25, 0));
		assertEquals(Optional.of(planter.id), kingdomAt(200, 0));
	}

	@Test
	void theListenersGetTheChange() {
		Territory before = land();
		plantTown(25, 0);
		refresh();
		assertEquals(List.of(), changes);
		runAll();
		assertEquals(1, changes.size());
		assertSame(before, changes.getFirst().before());
		assertSame(land(), changes.getFirst().after());
	}

	@Test
	void theReportIsWrittenOneTimeEachDay() {
		service.writeReport(state, work::add, server);
		service.writeReport(state, work::add, server);
		assertEquals(1, work.size());
		assertSame(LandNews.NONE, service.news());
		runAll();
		LandNews first = service.news();
		assertNotSame(LandNews.NONE, first);
		state.lastTick += Time.DAY;
		service.writeReport(state, work::add, server);
		assertSame(first, service.news());
		runAll();
		assertNotSame(first, service.news());
	}

	@Test
	void aStoppedWorkerGivesNoAnswer() {
		Executor stopped = task -> {
			throw new RejectedExecutionException("stopped");
		};
		plantTown(25, 0);
		assertDoesNotThrow(() -> service.refresh(state, stopped, server));
		assertEquals(Optional.empty(), kingdomAt(25, 0));
	}

	@Test
	void anAnswerForADifferentWorldIsNotUsed() {
		plantTown(25, 0);
		refresh();
		service.setTestPlan(new FakePlan(6L, new FakeSampler().land((x, z) -> Land.OCEAN)));
		Territory now = land();
		runAll();
		assertSame(now, land());
		assertEquals(List.of(), changes);
	}
}
