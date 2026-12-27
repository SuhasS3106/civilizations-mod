package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;

final class LandRights {
	enum Land {
		OPEN,
		FOREIGN,
		UNKNOWN
	}

	private final ServerLevel level;
	private final CivServer civ;
	private final Village village;
	private final Integer kingdomId;
	private final List<Village> foreign;
	private final boolean surveyed;
	private final Map<Long, Land> chunks = new HashMap<>();

	LandRights(ServerLevel level, CivServer civ, Village village) {
		this.level = level;
		this.civ = civ;
		this.village = village;
		Optional<Kingdom> kingdom = Kingdoms.of(civ.state(), village.id);
		kingdomId = kingdom.map(own -> own.id).orElse(null);
		Set<Integer> own = kingdom.map(k -> Set.copyOf(k.villageIds)).orElse(Set.of(village.id));
		foreign = civ.state().villages.stream().filter(other -> !own.contains(other.id)).toList();
		surveyed = civ.territory().territory(civ, level).isPresent();
	}

	Land at(int x, int z) {
		Pos column = new Pos(x, 0, z);
		if (foreign.stream().anyMatch(other -> other.centre.horizontalDistance(column) <= other.buildRadius)) {
			return Land.FOREIGN;
		}
		if (!surveyed || village.centre.horizontalDistance(column) <= village.buildRadius) {
			return Land.OPEN;
		}
		return chunks.computeIfAbsent(new ChunkKey(x >> 4, z >> 4).packed(), ignored -> survey(x >> 4, z >> 4));
	}

	boolean anyOf(Collection<Pos> columns, Land land) {
		return columns.stream().anyMatch(column -> at(column.x(), column.z()) == land);
	}

	private Land survey(int chunkX, int chunkZ) {
		Optional<District> district = civ.territory().at(civ, level, chunkX, chunkZ);
		if (district.isEmpty()) {
			return civ.territory().isCached(chunkX, chunkZ) ? Land.OPEN : Land.UNKNOWN;
		}
		String key = district.get().key();
		if (!civ.territory().holderReady(civ, level, key)) {
			return Land.UNKNOWN;
		}
		return civ.territory().holder(civ, level, key)
			.map(holder -> Objects.equals(holder.kingdomId(), kingdomId) ? Land.OPEN : Land.FOREIGN)
			.orElse(Land.OPEN);
	}
}
