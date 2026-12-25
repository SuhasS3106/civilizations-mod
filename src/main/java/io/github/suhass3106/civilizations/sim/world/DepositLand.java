package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class DepositLand {
	public static final int RADIUS = 2;

	private DepositLand() {
	}

	public static Optional<Territory.District> near(Deposits deposits, Set<Kind> visible, int chunkX, int chunkZ) {
		List<Deposit> around = new ArrayList<>();
		for (int x = tile(chunkX - RADIUS); x <= tile(chunkX + RADIUS); x++) {
			for (int z = tile(chunkZ - RADIUS); z <= tile(chunkZ + RADIUS); z++) {
				around.addAll(deposits.inTile(x, z));
			}
		}
		return nearest(around, visible, chunkX, chunkZ);
	}

	public static Optional<Territory.District> nearest(Collection<Deposit> deposits, Set<Kind> visible, int chunkX,
			int chunkZ) {
		return deposits.stream()
			.filter(deposit -> visible.contains(deposit.kind()) && distance(deposit, chunkX, chunkZ) <= RADIUS)
			.min(Comparator.comparingInt((Deposit deposit) -> distance(deposit, chunkX, chunkZ))
				.thenComparing(Deposit::key))
			.map(DepositLand::district);
	}

	public static Territory.District district(Deposit deposit) {
		return new Territory.District(deposit.key(), resource(deposit.kind()));
	}

	public static Resource resource(Kind kind) {
		return switch (kind) {
			case COAL -> Resource.COAL;
			case OIL -> Resource.OIL;
		};
	}

	public static Set<Long> chunks(Deposit deposit) {
		Set<Long> chunks = new HashSet<>();
		for (int x = -RADIUS; x <= RADIUS; x++) {
			for (int z = -RADIUS; z <= RADIUS; z++) {
				chunks.add(new ChunkKey(deposit.chunkX() + x, deposit.chunkZ() + z).packed());
			}
		}
		return chunks;
	}

	private static int distance(Deposit deposit, int chunkX, int chunkZ) {
		return Math.max(Math.abs(deposit.chunkX() - chunkX), Math.abs(deposit.chunkZ() - chunkZ));
	}

	private static int tile(int chunk) {
		return Math.floorDiv(chunk, Deposits.TILE_CHUNKS);
	}
}
