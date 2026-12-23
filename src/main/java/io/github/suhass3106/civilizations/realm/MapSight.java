package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.ExploredChunks;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import io.github.suhass3106.civilizations.ui.view.ViewPart.SightPart;
import io.github.suhass3106.civilizations.world.TerritoryRegion;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class MapSight {
	private static final int CHUNK = 16;
	private static final int TILE_CHUNKS = ForecastTile.BLOCKS / CHUNK;

	private record Disc(int chunkX, int chunkZ, int radius) {
		static Disc around(Village village) {
			int captured = Math.ceilDiv(village.buildRadius + MapTiles.MARGIN, CHUNK) + 1;
			return new Disc(village.centre.x() >> 4, village.centre.z() >> 4,
				Math.max(ExploredChunks.REVEAL_RADIUS, captured));
		}

		boolean contains(int x, int z) {
			int dx = x - chunkX;
			int dz = z - chunkZ;
			return dx * dx + dz * dz <= radius * radius;
		}
	}

	private record Inputs(MapWindow window, TerritoryRegion region, int filled, int revision, Set<String> districts,
			List<Disc> homes) {
	}

	private Inputs inputs;
	private SightPart sight;

	SightPart update(CivWorldState state, PlayerRef player, Set<String> owned, TerritoryRegion region,
			MapWindow window) {
		ExploredChunks explored = KingdomKnowledge.exploredChunks(state, player);
		Set<String> districts = new HashSet<>(owned);
		districts.addAll(explored.districts());
		Inputs next = new Inputs(window, region, region.filled(), explored.revision(), districts, homes(state, player));
		if (!next.equals(inputs)) {
			inputs = next;
			sight = sight(next, explored);
		}
		return sight;
	}

	private static List<Disc> homes(CivWorldState state, PlayerRef player) {
		return Kingdoms.ruledBy(state, player).map(kingdom -> villages(state, kingdom)).orElse(List.of());
	}

	private static List<Disc> villages(CivWorldState state, Kingdom kingdom) {
		return kingdom.villageIds.stream().map(id -> Villages.byId(state, id)).flatMap(Optional::stream)
			.map(Disc::around).toList();
	}

	private static SightPart sight(Inputs inputs, ExploredChunks explored) {
		MapWindow window = inputs.window();
		BitSet seen = new BitSet(MapWindow.CHUNKS * MapWindow.CHUNKS);
		for (int row = 0; row < MapWindow.CHUNKS; row++) {
			for (int column = 0; column < MapWindow.CHUNKS; column++) {
				int chunkX = window.minChunkX() + column;
				int chunkZ = window.minChunkZ() + row;
				if (explored.contains(chunkX, chunkZ) || inDistrict(inputs, chunkX, chunkZ)
					|| inputs.homes().stream().anyMatch(home -> home.contains(chunkX, chunkZ))) {
					seen.set(row * MapWindow.CHUNKS + column);
				}
			}
		}
		return SightPart.of(window.minChunkX(), window.minChunkZ(), MapWindow.CHUNKS, seen);
	}

	private static boolean inDistrict(Inputs inputs, int chunkX, int chunkZ) {
		TerritoryRegion.Area area = inputs.region().area();
		int column = chunkX - area.minChunkX();
		int row = chunkZ - area.minChunkZ();
		return column >= 0 && column < area.size() && row >= 0 && row < area.size()
			&& inputs.region().at(column, row).filter(district -> inputs.districts().contains(district.key())).isPresent();
	}

	static boolean seesTile(SightPart sight, TileKey tile) {
		for (int dz = -SightPart.FADE_CHUNKS; dz < TILE_CHUNKS + SightPart.FADE_CHUNKS; dz++) {
			for (int dx = -SightPart.FADE_CHUNKS; dx < TILE_CHUNKS + SightPart.FADE_CHUNKS; dx++) {
				if (sight.sees(tile.x() * TILE_CHUNKS + dx, tile.z() * TILE_CHUNKS + dz)) {
					return true;
				}
			}
		}
		return false;
	}
}
