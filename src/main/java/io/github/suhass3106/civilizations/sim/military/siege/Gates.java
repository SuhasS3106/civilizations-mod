package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Gates {
	private Gates() {
	}

	public static Optional<Gate> place(CivWorldState state, int villageId, Pos corner, boolean alongX, int width,
			int height) {
		if (width < 1 || height < 1 || width > Gate.LARGEST_SIDE || height > Gate.LARGEST_SIDE) {
			return Optional.empty();
		}
		Gate gate = new Gate(state.military.newId(), villageId, corner, alongX, width, height, false, 0);
		gates(state).put(gate.id(), gate);
		return Optional.of(gate);
	}

	public static Optional<Gate> placeInGatehouse(CivWorldState state, int villageId, PlacedTemplate gatehouse, int floor,
			boolean alongX) {
		return GateOpening.inGatehouse(gatehouse, floor, alongX) instanceof GateOpening.Found found
			? place(state, villageId, found.corner(), alongX, found.width(), found.height()) : Optional.empty();
	}

	public static void remove(CivWorldState state, int gateId) {
		gates(state).remove(gateId);
	}

	public static boolean turn(CivWorldState state, int gateId, int kingdomId) {
		Gate gate = gates(state).get(gateId);
		if (gate == null || gate.broken() || !isFriend(state, gate, kingdomId)) {
			return false;
		}
		gates(state).put(gateId, gate.withOpen(!gate.open()));
		return true;
	}

	public static void closeAll(CivWorldState state, int villageId) {
		of(state, villageId).forEach(gate -> gates(state).put(gate.id(), gate.withOpen(false)));
	}

	public static void damage(CivWorldState state, int gateId, double amount) {
		gates(state).computeIfPresent(gateId, (id, gate) -> gate.withLost(gate.lost() + Math.max(0, amount)));
	}

	public static boolean letsIn(CivWorldState state, Gate gate, int kingdomId) {
		return gate.open() || gate.broken() || isFriend(state, gate, kingdomId);
	}

	public static boolean hasWall(CivWorldState state, int villageId) {
		return Villages.byId(state, villageId).filter(village -> village.walled
			|| village.buildings.stream().anyMatch(building ->
				building.definitionId().contains("wall") || building.definitionId().contains("star_fort"))).isPresent();
	}

	public static boolean keepOut(CivWorldState state, int villageId, int kingdomId) {
		if (!hasWall(state, villageId)) {
			return false;
		}
		List<Gate> gates = of(state, villageId);
		return !gates.isEmpty() && gates.stream().noneMatch(gate -> letsIn(state, gate, kingdomId));
	}

	public static List<Gate> of(CivWorldState state, int villageId) {
		return gates(state).values().stream().filter(gate -> gate.villageId() == villageId).toList();
	}

	public static Optional<Gate> at(CivWorldState state, Pos pos) {
		return gates(state).values().stream().filter(gate -> gate.covers(pos)).findFirst();
	}

	public static Optional<Gate> enemyNear(CivWorldState state, int kingdomId, Vec3d place, double reach) {
		return gates(state).values().stream()
			.filter(gate -> !gate.broken() && gate.distance(place) <= reach)
			.filter(gate -> Kingdoms.of(state, gate.villageId())
				.filter(owner -> Wars.atWar(state, owner.id, kingdomId)).isPresent())
			.min(Comparator.comparingDouble((Gate gate) -> gate.distance(place)).thenComparingInt(Gate::id));
	}

	public static void set(CivWorldState state, int gateId, boolean open) {
		gates(state).computeIfPresent(gateId, (id, gate) -> gate.withOpen(open));
	}

	public static boolean isFriend(CivWorldState state, Gate gate, int kingdomId) {
		Optional<Kingdom> owner = Kingdoms.of(state, gate.villageId());
		return owner.map(kingdom -> Sides.relation(state, kingdom.id, kingdomId))
			.filter(relation -> relation == Relation.SELF || relation == Relation.ALLY).isPresent();
	}

	private static Map<Integer, Gate> gates(CivWorldState state) {
		return state.military.records.siegeDamage.gates;
	}
}
