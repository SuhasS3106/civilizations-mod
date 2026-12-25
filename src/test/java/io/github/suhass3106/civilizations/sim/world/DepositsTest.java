package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DepositsTest {
	private static Deposits deposits(long seed, FakeSampler sampler) {
		return new Deposits(seed, sampler, new SettlementSites(seed, sampler));
	}

	private static List<Deposit> square(Deposits deposits, int squareX, int squareZ) {
		List<Deposit> found = new ArrayList<>();
		for (int x = 0; x < Deposits.SQUARE_TILES; x++) {
			for (int z = 0; z < Deposits.SQUARE_TILES; z++) {
				found.addAll(deposits.inTile(squareX * Deposits.SQUARE_TILES + x, squareZ * Deposits.SQUARE_TILES + z));
			}
		}
		return found;
	}

	private static long count(List<Deposit> deposits, Kind kind) {
		return deposits.stream().filter(deposit -> deposit.kind() == kind).count();
	}

	@Test
	void eachSquareOf6By6CellsHasOil() {
		FakeSampler noOilBiome = new FakeSampler().biome((x, z) -> "minecraft:taiga");
		for (long seed = 1; seed <= 3; seed++) {
			Deposits deposits = deposits(seed, noOilBiome);
			for (int x = -1; x <= 1; x++) {
				assertEquals(1, count(square(deposits, x, x), Kind.OIL));
			}
		}
	}

	@Test
	void oilIsRarerThanCoal() {
		for (long seed = 1; seed <= 3; seed++) {
			List<Deposit> found = square(deposits(seed, new FakeSampler()), 0, 0);
			assertTrue(count(found, Kind.OIL) < count(found, Kind.COAL));
		}
	}

	@Test
	void rocksHaveMoreCoal() {
		long plains = count(square(deposits(1, new FakeSampler()), 0, 0), Kind.COAL);
		long rocks = count(square(deposits(1, new FakeSampler().land((x, z) -> Land.ROCKY)), 0, 0), Kind.COAL);
		assertTrue(rocks > 3 * plains);
	}

	@Test
	void deepSeaHasNoCoal() {
		FakeSampler sea = new FakeSampler().land((x, z) -> Land.OCEAN).height((x, z) -> 20);
		assertEquals(0, count(square(deposits(1, sea), 0, 0), Kind.COAL));
	}

	@Test
	void keyAndChunkFindTheSameDeposit() {
		Deposits deposits = deposits(5, new FakeSampler());
		Deposits again = deposits(5, new FakeSampler());
		for (Deposit deposit : square(deposits, -1, 0)) {
			assertEquals(Optional.of(deposit), again.byKey(deposit.key()));
			assertEquals(Optional.of(deposit), again.at(deposit.chunkX(), deposit.chunkZ()));
		}
	}

	@Test
	void keyIsNotAResourceLand() {
		Deposit deposit = square(deposits(5, new FakeSampler()), 0, 0).getFirst();
		assertEquals(Optional.empty(), DistrictKey.parseResource(deposit.key()));
	}

	@Test
	void unknownKeyFindsNothing() {
		Deposits deposits = deposits(5, new FakeSampler());
		assertEquals(Optional.empty(), deposits.byKey("r:0:0:0"));
		assertEquals(Optional.empty(), deposits.byKey("d:99999999999:0:0"));
		assertEquals(Optional.empty(), deposits.byKey("d:0:0:7"));
	}

	@Test
	void seedChangesTheDeposits() {
		assertNotEquals(square(deposits(1, new FakeSampler()), 0, 0), square(deposits(2, new FakeSampler()), 0, 0));
	}
}
