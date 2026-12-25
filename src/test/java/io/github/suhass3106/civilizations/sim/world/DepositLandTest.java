package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DepositLandTest {
	private static final Set<Kind> ALL = Set.of(Kind.values());
	private static final List<DepositType> TYPES =
		List.of(new DepositType(Kind.COAL, "gunpowder"), new DepositType(Kind.OIL, "machine"));

	private final FakeSampler sampler = new FakeSampler().land((x, z) -> Land.ROCKY);
	private final Deposits deposits = new Deposits(5, sampler, new SettlementSites(5, sampler));

	private Deposit coal() {
		for (int x = 0; x < 40; x++) {
			List<Deposit> found = deposits.inTile(x, 0);
			if (found.size() == 1 && found.getFirst().kind() == Kind.COAL) {
				return found.getFirst();
			}
		}
		throw new AssertionError("no coal");
	}

	@Test
	void landIsTheSquareAroundTheDeposit() {
		Deposit coal = coal();
		Set<Long> chunks = DepositLand.chunks(coal);
		assertEquals(25, chunks.size());
		assertTrue(chunks.contains(new ChunkKey(coal.chunkX() + 2, coal.chunkZ() - 2).packed()));
		assertFalse(chunks.contains(new ChunkKey(coal.chunkX() + 3, coal.chunkZ()).packed()));
	}

	@Test
	void eachChunkOfTheLandFindsTheDeposit() {
		Deposit coal = coal();
		for (int x = -DepositLand.RADIUS; x <= DepositLand.RADIUS; x++) {
			assertEquals(Optional.of(DepositLand.district(coal)),
				DepositLand.near(deposits, ALL, coal.chunkX() + x, coal.chunkZ() + x));
		}
		assertEquals(Resource.COAL, DepositLand.district(coal).resource());
	}

	@Test
	void hiddenKindIsNotFound() {
		Deposit coal = coal();
		assertEquals(Optional.empty(), DepositLand.near(deposits, Set.of(Kind.OIL), coal.chunkX(), coal.chunkZ()));
	}

	@Test
	void nearestDepositWins() {
		Deposit near = new Deposit("d:0:0:0", Kind.COAL, 5, 5);
		Deposit far = new Deposit("d:0:0:1", Kind.OIL, 7, 5);
		assertEquals(Optional.of(DepositLand.district(near)), DepositLand.nearest(List.of(far, near), ALL, 5, 5));
		assertEquals(Optional.of(DepositLand.district(far)), DepositLand.nearest(List.of(far, near), ALL, 7, 5));
	}

	@Test
	void gunpowderKingdomSeesCoalButNotOil() {
		assertEquals(Set.of(Kind.COAL), DepositType.visible(TYPES, "gunpowder", TestCatalogs.real()::era));
		assertEquals(Set.of(), DepositType.visible(TYPES, "medieval", TestCatalogs.real()::era));
	}
}
