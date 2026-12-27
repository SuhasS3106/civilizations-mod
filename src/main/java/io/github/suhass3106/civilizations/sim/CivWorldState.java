package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.military.MilitaryState;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiPredicate;
import java.util.stream.IntStream;

public final class CivWorldState {
	public static final int SCHEMA_VERSION = 2;
	public static final int WORLD_PLAN_VERSION = 1;

	public int schemaVersion = SCHEMA_VERSION;
	public int worldPlanVersion = WORLD_PLAN_VERSION;
	public final List<Kingdom> kingdoms = new ArrayList<>();
	public final List<Village> villages = new ArrayList<>();
	public long lastTick;
	public RailNetwork rail = new RailNetwork();
	public final Map<String, Integer> claimedLands = new TreeMap<>();
	public boolean npcOwnsResourceLand;
	public final Map<PlayerRef, Set<String>> explored = new HashMap<>();
	public final Map<PlayerRef, ExploredChunks> exploredChunks = new HashMap<>();
	public final List<Link> links = new ArrayList<>();
	public final List<FlagSite> flags = new ArrayList<>();
	public MilitaryState military = new MilitaryState();
	public int lastKingdomId;
	public int lastVillageId;

	public CivWorldState copy() {
		CivWorldState s = new CivWorldState();
		s.schemaVersion = schemaVersion;
		s.worldPlanVersion = worldPlanVersion;
		kingdoms.forEach(k -> s.kingdoms.add(k.copy()));
		villages.forEach(v -> s.villages.add(v.copy()));
		s.lastTick = lastTick;
		s.rail = rail.copy();
		s.claimedLands.putAll(claimedLands);
		s.npcOwnsResourceLand = npcOwnsResourceLand;
		explored.forEach((p, keys) -> s.explored.put(p, new HashSet<>(keys)));
		exploredChunks.forEach((p, chunks) -> s.exploredChunks.put(p, chunks.copy()));
		links.forEach(l -> s.links.add(l.copy()));
		s.flags.addAll(flags);
		s.military = military.copy();
		s.lastKingdomId = lastKingdomId;
		s.lastVillageId = lastVillageId;
		return s;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof CivWorldState s
			&& schemaVersion == s.schemaVersion
			&& worldPlanVersion == s.worldPlanVersion
			&& same(kingdoms, s.kingdoms, Kingdom::sameContent)
			&& same(villages, s.villages, Village::sameContent)
			&& lastTick == s.lastTick
			&& rail.equals(s.rail)
			&& claimedLands.equals(s.claimedLands)
			&& npcOwnsResourceLand == s.npcOwnsResourceLand
			&& explored.equals(s.explored)
			&& exploredChunks.equals(s.exploredChunks)
			&& links.equals(s.links)
			&& flags.equals(s.flags)
			&& military.equals(s.military)
			&& lastKingdomId == s.lastKingdomId
			&& lastVillageId == s.lastVillageId;
	}

	private static <T> boolean same(List<T> first, List<T> second, BiPredicate<T, T> isSame) {
		return first.size() == second.size()
			&& IntStream.range(0, first.size()).allMatch(i -> isSame.test(first.get(i), second.get(i)));
	}

	@Override
	public int hashCode() {
		return Objects.hash(schemaVersion, worldPlanVersion, lastTick, rail, claimedLands, npcOwnsResourceLand,
			explored, exploredChunks, links, flags, military, lastKingdomId, lastVillageId);
	}
}
