package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.TownShow;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class StructureShows {
	private static final int INTERVAL = 20;
	private static final int PHASE = 7;
	private static final int REACH = 160;
	private static final int ROUNDS_BETWEEN_CHECKS = 30;

	private record Shown(Building building, ShowLayout layout, BuildingShow show) {
	}

	private static final Map<StructureId, Shown> SHOWN = new HashMap<>();
	private static final Map<Template, ShowLayout> LAYOUTS = new IdentityHashMap<>();
	private static final ShowCost COST = new ShowCost();
	private static long lastDayTime;

	private StructureShows() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % INTERVAL == PHASE) {
				tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> forget());
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> forget());
	}

	private static void forget() {
		SHOWN.clear();
		LAYOUTS.clear();
		COST.clear();
		StructureEvents.forget();
	}

	public static ShowCost cost() {
		return COST;
	}

	private static void tick(MinecraftServer server) {
		long start = System.nanoTime();
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		List<Pos> players = level.players().stream().map(StructureShows::place).toList();
		Set<StructureId> seen = new HashSet<>();
		int round = server.getTickCount() / INTERVAL;
		for (Village village : civ.state().villages) {
			if (!village.paths.isEmpty() || isNear(players, village.centre, REACH + village.buildRadius)) {
				seen.addAll(show(level, village, building -> isNear(players, building.origin(), REACH),
					level.getOverworldClockTime(), id -> (round + id.number()) % ROUNDS_BETWEEN_CHECKS == 0));
			}
		}
		SHOWN.keySet().retainAll(seen);
		StructureEvents.step(level);
		lastDayTime = level.getOverworldClockTime();
		COST.add(System.nanoTime() - start);
	}

	private static Pos place(ServerPlayer player) {
		return new Pos(player.getBlockX(), player.getBlockY(), player.getBlockZ());
	}

	private static boolean isNear(List<Pos> players, Pos place, int reach) {
		return players.stream().anyMatch(player -> Math.abs(player.x() - place.x()) <= reach
			&& Math.abs(player.z() - place.z()) <= reach);
	}

	public static void showNow(ServerLevel level, Village village, long dayTime) {
		show(level, village, building -> true, dayTime, id -> true);
	}

	private static Set<StructureId> show(ServerLevel level, Village village, Predicate<Building> near, long dayTime,
			Predicate<StructureId> checksAgain) {
		CivServer civ = CivServer.get(level.getServer());
		TownShow town = new TownShow(civ.state(), CivilizationsMod.MILITARY.catalog(), village, dayTime);
		Set<StructureId> seen = new HashSet<>();
		for (Building building : village.buildings) {
			if (!near.test(building)) {
				continue;
			}
			StructureId id = StructureId.building(village.id, building.id());
			BuildingShow wanted = town.of(building);
			seen.add(id);
			Shown before = SHOWN.get(id);
			boolean isKnown = before != null && before.building == building;
			if (!isKnown || !before.show.equals(wanted) || checksAgain.test(id)) {
				ShowLayout layout = isKnown ? before.layout : layout(level, building);
				if (StructureScene.apply(level, building.origin(), layout, wanted, isFinished(village, building))) {
					SHOWN.put(id, new Shown(building, layout, wanted));
					if (isKnown) {
						StructureEvents.changed(level, building, layout, before.show, wanted);
					}
				}
			}
			if (isKnown) {
				StructureEvents.timePassed(building, before.layout, wanted, lastDayTime, dayTime);
				StructureScene.smoke(level, building.origin(), before.layout, wanted);
			}
		}
		return seen;
	}

	private static boolean isFinished(Village village, Building building) {
		return village.backlog.isEmpty()
			&& village.constructionQueue.stream().noneMatch(job -> job.target.id() == building.id());
	}

	private static ShowLayout layout(ServerLevel level, Building building) {
		return BuildingModels.standing(level, building)
			.map(found -> LAYOUTS.computeIfAbsent(found, key -> ShowLayout.of(building.definitionId(), key)))
			.orElse(ShowLayout.EMPTY);
	}
}
