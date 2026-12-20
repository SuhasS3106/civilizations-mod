package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class WorkSpots {
	private static final int MAX_SCAN_HEIGHT = 3;

	private WorkSpots() {
	}

	public static List<BlockPos> spots(ServerLevel level, Building building) {
		Optional<Template> template = template(level, building);
		if (template.isPresent() && !template.get().staffSpots().isEmpty()) {
			Pos origin = building.origin();
			return template.get().staffSpots().stream()
				.map(p -> Positions.toBlockPos(p.offset(origin.x(), origin.y(), origin.z())))
				.filter(level::isLoaded)
				.toList();
		}
		return floorCells(level, building);
	}

	private static Optional<Template> template(ServerLevel level, Building building) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<BuildingDefinition> definition = civ.definitions().get(building.definitionId());
		if (definition.isEmpty()) {
			return Optional.empty();
		}
		return definition.get().level(building.level())
			.flatMap(l -> civ.templates().get(l.template(), building.rotation()));
	}

	private static List<BlockPos> floorCells(ServerLevel level, Building building) {
		List<BlockPos> cells = new ArrayList<>();
		int baseY = building.origin().y();
		for (Pos column : building.footprint().stream()
				.sorted(Comparator.comparingInt(Pos::x).thenComparingInt(Pos::z))
				.toList()) {
			for (int dy = 0; dy <= MAX_SCAN_HEIGHT; dy++) {
				BlockPos feet = new BlockPos(column.x(), baseY + dy, column.z());
				if (!level.isLoaded(feet)) {
					break;
				}
				if (level.getBlockState(feet.below()).isSolid()
						&& level.getBlockState(feet).isAir()
						&& level.getBlockState(feet.above()).isAir()) {
					cells.add(feet);
					break;
				}
			}
		}
		return List.copyOf(cells);
	}
}
