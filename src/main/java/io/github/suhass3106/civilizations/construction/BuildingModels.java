package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.StandingBlocks;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;

public final class BuildingModels {
	private BuildingModels() {
	}

	public static Optional<Template> recorded(CivServer civ, Building building) {
		return Optional.of(building)
			.filter(Building::hasKnownModel)
			.flatMap(known -> civ.templates().get(known.model(), known.rotation()))
			.or(() -> candidates(civ, building).stream().findFirst());
	}

	public static Optional<Template> standing(ServerLevel level, Building building) {
		CivServer civ = CivServer.get(level.getServer());
		if (building.hasKnownModel()) {
			return recorded(civ, building);
		}
		List<Template> candidates = candidates(civ, building);
		List<Template> sameGround = candidates.stream()
			.filter(template -> template.at(building.origin()).footprint().equals(building.footprint()))
			.toList();
		return (sameGround.isEmpty() ? candidates : sameGround).stream()
			.max(Comparator.comparingDouble(template -> likeness(level, template.at(building.origin()).blocks())));
	}

	public static StandingBlocks blocks(ServerLevel level, Building building) {
		Map<Pos, String> blocks = standing(level, building)
			.map(template -> MovingParts.asBuilt(level, template.at(building.origin()).blocks()))
			.orElse(Map.of());
		boolean overWater = CivServer.get(level.getServer()).definitions().get(building.definitionId())
			.flatMap(BuildingDefinition::waterside)
			.isPresent();
		return overWater ? StandingBlocks.overWater(blocks) : StandingBlocks.onLand(blocks, building.origin().y());
	}

	private static List<Template> candidates(CivServer civ, Building building) {
		return civ.definitions().get(building.definitionId())
			.flatMap(definition -> definition.level(building.level()))
			.map(LevelDefinition::templates)
			.orElse(List.of())
			.stream()
			.flatMap(id -> civ.templates().get(id, building.rotation()).stream())
			.toList();
	}

	private static double likeness(ServerLevel level, Map<Pos, String> blocks) {
		long same = blocks.entrySet().stream()
			.filter(entry -> BlockNames.id(entry.getValue())
				.equals(BlockNames.id(BlockStrings.of(level.getBlockState(Positions.toBlockPos(entry.getKey()))))))
			.count();
		return (double) same / Math.max(1, blocks.size());
	}
}
