package io.github.suhass3106.civilizations.military.battle;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class Handover {
	static final double SUPPORT_DEPTH = 8;
	private static final double RESERVE_DEPTH = 16;
	private static final double SMALLEST_HALF_GAP = 1;
	private static final double TOUCHING = 2;
	private static final double LARGEST_GAP = 48;
	private static final double SMALLEST_AXIS = 0.5;
	private static final int HEIGHT_DIFFERENCE = 12;

	private Handover() {
	}

	public static void toNear(MinecraftServer server, Battle battle) {
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		battle.near = true;
		civ.nearBattles().begin(civ, battle);
		if (battle.placedStep != battle.doneStep) {
			lineUp(civ, level, battle);
		}
		civ.nearBattles().keepAwayFromPlayers(civ, level, battle);
		civ.soldierBodies().update(civ, level);
		civ.markDirty();
	}

	public static void toFar(MinecraftServer server, Battle battle) {
		CivServer civ = CivServer.get(server);
		Set<SoldierId> soldiers = Stream.of(0, 1).flatMap(side -> Battles.soldiers(civ.state(), battle, side).stream())
			.map(soldier -> soldier.id).collect(Collectors.toSet());
		civ.soldierBodies().remove(soldiers);
		if (civ.nearBattles().hasFought(battle)) {
			battle.gap = gap(civ.state(), battle);
		}
		battle.near = false;
		battle.placedStep = battle.doneStep;
		civ.nearBattles().end(battle);
		civ.markDirty();
	}

	static double gap(CivWorldState state, Battle battle) {
		List<Soldier> first = Battles.able(state, battle, 0);
		List<Soldier> second = Battles.able(state, battle, 1);
		double nearest = first.stream().flatMapToDouble(one -> second.stream()
			.mapToDouble(other -> one.position.horizontalDistance(other.position))).min().orElse(0);
		return Math.clamp(nearest - TOUCHING, 0, LARGEST_GAP);
	}

	static Vec3d outwards(CivWorldState state, Battle battle, int side) {
		Vec3d first = Armies.middle(Battles.soldiers(state, battle, 0)).orElse(battle.place);
		Vec3d second = Armies.middle(Battles.soldiers(state, battle, 1)).orElse(battle.place);
		Vec3d way = first.subtract(second);
		Vec3d flat = new Vec3d(way.x(), 0, way.z());
		double angle = Math.floorMod(battle.seed, 360) * Math.PI / 180;
		Vec3d axis = flat.length() < SMALLEST_AXIS ? new Vec3d(Math.cos(angle), 0, Math.sin(angle)) : flat.normalize();
		return axis.scale(side == 0 ? 1 : -1);
	}

	private static void lineUp(CivServer civ, ServerLevel level, Battle battle) {
		CivWorldState state = civ.state();
		List<Vec3d> ways = List.of(outwards(state, battle, 0), outwards(state, battle, 1));
		for (int side = 0; side < 2; side++) {
			List<Soldier> front = new ArrayList<>();
			List<Soldier> support = new ArrayList<>();
			List<Soldier> reserve = new ArrayList<>();
			for (Soldier soldier : Battles.soldiers(state, battle, side)) {
				if (soldier.state == SoldierState.TRAPPED || civ.soldierBodies().body(soldier.id).isPresent()) {
					continue;
				}
				if (!civ.nearBattles().isInFront(soldier.id)) {
					reserve.add(soldier);
				} else {
					(shoots(soldier) ? support : front).add(soldier);
				}
			}
			double half = Math.max(SMALLEST_HALF_GAP, battle.gap / 2);
			place(level, battle.place, ways.get(side), half, front);
			place(level, battle.place, ways.get(side), half + SUPPORT_DEPTH, support);
			place(level, battle.place, ways.get(side), half + RESERVE_DEPTH, reserve);
		}
	}

	private static boolean shoots(Soldier soldier) {
		return CivServer.battleRules().catalog().combat(soldier.unitId).shoots();
	}

	private static void place(ServerLevel level, Vec3d centre, Vec3d outwards, double distance, List<Soldier> soldiers) {
		List<Vec3d> places = BodyPlaces.rows(centre, outwards, distance, soldiers.size());
		List<Soldier> sorted = soldiers.stream()
			.sorted(Comparator.comparingInt((Soldier s) -> s.id.villageId()).thenComparingInt(s -> s.id.citizenId()))
			.toList();
		for (int i = 0; i < sorted.size(); i++) {
			sorted.get(i).position = onGround(level, places.get(i));
		}
	}

	static Vec3d onGround(ServerLevel level, Vec3d place) {
		LevelGround ground = new LevelGround(level);
		Vec3d near = new Vec3d(place.x(), ground.height(place), place.z());
		if (ground.canStand(near) || !level.isLoaded(LevelGround.block(place))) {
			return near;
		}
		BlockPos spot = SpawnSpots.near(level, LevelGround.block(place), CivEntities.SOLDIER);
		return Math.abs(spot.getY() - place.y()) > HEIGHT_DIFFERENCE ? place
			: new Vec3d(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
	}
}
