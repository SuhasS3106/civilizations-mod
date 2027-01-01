package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.TrainHit;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

public final class RailMaintenance {
	public static final double GAP_RADIUS = 3;
	private static final double ENEMY_REACH = 32;
	public static final int NOT_READY = -2;

	private RailMaintenance() {
	}

	public static void capture(RailNetwork network, Kingdom former) {
		for (RailEdge edge : network.edges) {
			if (edge.kind == EdgeKind.MAIN && network.dealOn(edge.id).isEmpty() && (former.villageIds.contains(edge.ownerVillageId)
					|| former.villageIds.contains(network.villageOf(edge.fromNode))
					|| former.villageIds.contains(network.villageOf(edge.toNode)))) {
				edge.divided = true;
				edge.landOwners.clear();
			}
		}
	}

	public static void checkLand(CivWorldState state, ToIntFunction<ChunkKey> holder) {
		for (RailEdge edge : state.rail.edges) {
			if (edge.kind != EdgeKind.MAIN || edge.chunkIndex.isEmpty()) {
				continue;
			}
			int from = state.rail.villageOf(edge.fromNode);
			int to = state.rail.villageOf(edge.toNode);
			Optional<RailDeal> deal = state.rail.dealOn(edge.id);
			Kingdom kingdom = Kingdoms.of(state, from).orElse(null);
			boolean together = deal.isEmpty() && edge.divided && kingdom != null && kingdom.villageIds.contains(to);
			List<Integer> owners = landOwners(edge, holder, deal.map(RailDeal::largestPayer).orElse(RailEdge.NONE));
			edge.landOwners.clear();
			edge.landOwners.addAll(owners);
			for (int id : owners) {
				together &= kingdom != null && id == kingdom.id;
			}
			if (deal.isPresent()) {
				edge.divided = false;
			} else if (together) {
				if (!kingdom.villageIds.contains(edge.ownerVillageId)) {
					edge.ownerVillageId = from;
				}
				edge.divided = false;
				edge.landOwners.clear();
			}
		}
	}

	private static List<Integer> landOwners(RailEdge edge, ToIntFunction<ChunkKey> holder, int nobody) {
		boolean hasEarlier = edge.landOwners.size() == edge.chunkIndex.size();
		List<Integer> owners = new ArrayList<>();
		for (int i = 0; i < edge.chunkIndex.size(); i++) {
			int id = holder.applyAsInt(edge.chunkIndex.get(i).chunk());
			if (id == NOT_READY) {
				id = hasEarlier ? edge.landOwners.get(i) : nobody;
			}
			owners.add(id == RailEdge.NONE ? nobody : id);
		}
		return owners;
	}

	private static int ownerAt(CivWorldState state, RailEdge edge, Vec3d at) {
		Optional<RailDeal> deal = state.rail.dealOn(edge.id);
		if (!edge.divided && deal.isEmpty()) {
			return edge.ownerVillageId;
		}
		Pos block = Pos.containing(at);
		ChunkKey chunk = ChunkKey.ofBlock(block.x(), block.z());
		if (edge.landOwners.size() == edge.chunkIndex.size()) {
			for (int i = 0; i < edge.chunkIndex.size(); i++) {
				if (edge.chunkIndex.get(i).chunk().equals(chunk)) {
					return capitalOf(state, edge.landOwners.get(i));
				}
			}
		}
		return capitalOf(state, deal.map(RailDeal::largestPayer).orElse(RailEdge.NONE));
	}

	private static int capitalOf(CivWorldState state, int kingdomId) {
		return Kingdoms.byId(state, kingdomId).map(kingdom -> kingdom.capitalId).orElse(RailEdge.NONE);
	}

	public static void sabotage(CivWorldState state, Army army) {
		if (!army.isAboard() && !army.isInTheAir() && !state.rail.edges.isEmpty() && !state.military.wars.isEmpty()) {
			Armies.soldiers(army).stream().filter(soldier -> soldier.state == SoldierState.READY)
				.forEach(soldier -> hit(state, army.kingdomId, soldier.position, 2));
		}
	}

	public static boolean hit(CivWorldState state, int attacker, Vec3d at, double radius) {
		boolean changed = false;
		for (var train : state.rail.trains) {
			if (train.troops.isEmpty() || attacker == RailEdge.NONE
					|| !Wars.isAtWarWithOwner(state, attacker, train.villageId)) {
				continue;
			}
			var chain = TrainDispatch.chain(state.rail, train);
			if (chain.isEmpty()) {
				continue;
			}
			for (int car = 0; car < train.cars.size(); car++) {
				double centre = TrainDispatch.carCentre(state.rail, train, car);
				if (chain.get().sampleAt(centre).subtract(at).length() <= radius + train.cars.get(car).length() / 2) {
					TrainHit.on(state, train, 1.0 / train.cars.size());
					changed = true;
					break;
				}
			}
		}
		for (RailEdge edge : state.rail.edges) {
			if (edge.kind != EdgeKind.MAIN || edge.status != EdgeStatus.ACTIVE || edge.segments.isEmpty()
					|| attacker != RailEdge.NONE && !Wars.isAtWarWithOwner(state, attacker, ownerAt(state, edge, at))) {
				continue;
			}
			if (edge.curves().stream().noneMatch(curve -> RailTrack.nearest(curve.segments(), at, radius).isPresent())) {
				continue;
			}
			double s = edge.spline().distanceNear(at);
			if (edge.gaps.stream().noneMatch(gap -> Math.abs(gap - s) < GAP_RADIUS)) {
				edge.gaps.add(s);
				edge.changedBeds.add(s);
				changed = true;
			}
		}
		return changed;
	}

	public static int repairBrokenBeds(CivWorldState state) {
		int repaired = 0;
		for (RailEdge edge : state.rail.edges) {
			for (int i = edge.gaps.size() - 1; i >= 0; i--) {
				double s = edge.gaps.get(i);
				if (safe(state, edge, s)) {
					edge.changedBeds.add(edge.gaps.remove(i));
					repaired++;
				}
			}
		}
		return repaired;
	}

	public static boolean safe(CivWorldState state, RailEdge edge, double s) {
		Vec3d at = edge.spline().sampleAt(s);
		int owner = ownerAt(state, edge, at);
		if (edge.divided && owner == RailEdge.NONE) {
			return false;
		}
		return state.military.armies.stream()
			.filter(army -> Wars.isAtWarWithOwner(state, army.kingdomId, owner))
			.flatMap(army -> Armies.soldiers(army).stream())
			.noneMatch(soldier -> soldier.isAlive() && soldier.position.subtract(at).length() <= ENEMY_REACH);
	}

	public static boolean migrateIfNeeded(CivWorldState state) {
		boolean changed = false;
		if (state.worldPlanVersion < CivWorldState.WORLD_PLAN_VERSION) {
			state.worldPlanVersion = CivWorldState.WORLD_PLAN_VERSION;
			changed = true;
		}
		for (RailEdge edge : state.rail.edges) {
			if (edge.builtDistance <= 0 && edge.status == EdgeStatus.ACTIVE && edge.laying == 0) {
				edge.builtDistance = edge.length();
				changed = true;
			}
		}
		return changed;
	}
}
