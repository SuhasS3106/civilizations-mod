package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

final class FarOutposts {
	private static final int SPACING = 16;
	private static final int BUILDINGS = 3;
	private static final int MOST_SLOPE = 4;

	private FarOutposts() {
	}

	static boolean claim(ServerLevel level, CivServer civ, Village capital, Territory.District district, Pos centre) {
		Optional<BuildingDefinition> definition = civ.definitions().get(OutpostNeeds.OUTPOST);
		if (definition.isEmpty() || !isFlatLand(level, centre)) {
			return false;
		}
		Optional<Territory.Holder> holder = civ.territory().holder(civ, level, district.key());
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		if (!(Claims.start(civ.state(), district, holder, capital, centre, day) instanceof Claims.Started started)) {
			return false;
		}
		queue(civ, Villages.byId(civ.state(), started.villageId()).orElseThrow(), definition.get(), List.of());
		return true;
	}

	static boolean grow(CivServer civ, Village outpost) {
		boolean ofAKing = Kingdoms.of(civ.state(), outpost.id).filter(kingdom -> !kingdom.playerRuled()).isPresent();
		if (!ofAKing) {
			return false;
		}
		Optional<BuildingDefinition> needed = OutpostNeeds.nextInAFarArea(civ.state(), outpost)
			.flatMap(civ.definitions()::get);
		Optional<Village> payer = Claims.payer(civ.state(), outpost);
		if (needed.isEmpty() || payer.isEmpty()) {
			return false;
		}
		List<Cost> price = needed.get().levels().getFirst().cost();
		if (!Cost.payAll(price, payer.get())) {
			return false;
		}
		queue(civ, outpost, needed.get(), price);
		return true;
	}

	private static void queue(CivServer civ, Village outpost, BuildingDefinition definition, List<Cost> paid) {
		Pos origin = outpost.centre.offset(outpost.buildings.size() * SPACING, 1, 0);
		outpost.constructionQueue.add(GrowthService.farJob(civ, outpost, ConstructionJob.Type.BUILD, outpost.newId(),
			definition.id(), 1, origin, 0, definition.levels().getFirst(), paid));
		civ.markDirty();
	}

	private static boolean isFlatLand(ServerLevel level, Pos centre) {
		int[] heights = IntStream.rangeClosed(0, BUILDINGS)
			.map(step -> KingClaims.farHeight(level, centre.x() + step * SPACING, centre.z())).toArray();
		int lowest = IntStream.of(heights).min().orElseThrow();
		int highest = IntStream.of(heights).max().orElseThrow();
		return lowest > level.getSeaLevel() && highest - lowest <= MOST_SLOPE;
	}
}
