package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.military.siege.DamageSurvey.Row;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.siege.Repairs;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;

public final class RepairWork {
	private static final double LABOUR_FOR_A_BLOCK = 1;
	private static final Map<StructureId, Set<Pos>> ORDERED = new HashMap<>();
	private static long lastKingDay = -1;

	private RepairWork() {
	}

	static void clear() {
		ORDERED.clear();
		lastKingDay = -1;
	}

	static void step(CivServer civ, StructureDamage damage, ServerLevel level, Village village, Map<Pos, String> blocks) {
		Map<Pos, String> missing = DamageSurvey.missing(level, blocks);
		Set<Pos> waiting = village.backlog.stream().map(WorkItem::pos).collect(Collectors.toSet());
		Set<Pos> ordered = ORDERED.computeIfAbsent(damage.id(), id -> new HashSet<>());
		List<Pos> next = missing.keySet().stream().filter(pos -> !waiting.contains(pos) && !ordered.contains(pos))
			.sorted(Comparator.comparingInt(Pos::y).thenComparingInt(Pos::x).thenComparingInt(Pos::z)).toList();
		next.forEach(pos -> village.backlog.add(new WorkItem(WorkKind.PLACE, pos, missing.get(pos), LABOUR_FOR_A_BLOCK)));
		ordered.addAll(next);
		if (next.isEmpty() && missing.keySet().stream().noneMatch(waiting::contains)) {
			ORDERED.remove(damage.id());
			StructureHealth.finish(civ.state(), damage);
			civ.markDirty();
		} else if (!next.isEmpty()) {
			civ.markDirty();
		}
	}

	static void forgetOrdersExcept(Set<StructureId> repairing) {
		ORDERED.keySet().retainAll(repairing);
	}

	static void kings(ServerLevel level, CivServer civ) {
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		if (day != lastKingDay) {
			lastKingDay = day;
			List.copyOf(civ.state().villages).forEach(village -> kingRepairs(level, civ, village));
		}
	}

	static void kingRepairs(ServerLevel level, CivServer civ, Village village) {
		CivWorldState state = civ.state();
		Optional<Kingdom> king = Kingdoms.of(state, village.id).filter(kingdom -> !kingdom.playerRuled());
		if (king.isEmpty()) {
			return;
		}
		boolean isStarted = DamageSurvey.of(level, state, village).stream().filter(row -> !row.damage().repairing())
			.anyMatch(row -> start(state, village, row) == Repairs.Result.STARTED);
		if (isStarted) {
			civ.markDirty();
		}
	}

	public static Repairs.Result start(CivWorldState state, Village village, Row row) {
		return Repairs.start(state, village, row.structure().id(), row.price());
	}
}
