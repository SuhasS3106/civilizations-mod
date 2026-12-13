package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;

public final class CitizenBeds {
	private static final int BOX_HEIGHT = 12;

	private CitizenBeds() {
	}

	public static Optional<Building> home(Village village, Citizen citizen) {
		if (citizen.homeBuildingId == null) {
			return Optional.empty();
		}
		return village.buildings.stream().filter(b -> b.id() == citizen.homeBuildingId).findFirst();
	}

	public static int searchRadius(Building building) {
		int radius = 1;
		for (Pos column : building.footprint()) {
			radius = Math.max(radius, Math.max(Math.abs(column.x() - building.origin().x()),
				Math.abs(column.z() - building.origin().z())) + 1);
		}
		return radius;
	}

	public static Optional<BlockPos> bed(ServerLevel level, Village village, Citizen citizen) {
		Optional<Building> home = home(village, citizen);
		if (home.isEmpty()) {
			return Optional.empty();
		}
		List<BlockPos> beds = bedsIn(level, home.get());
		List<Citizen> residents = village.citizens.stream()
			.filter(c -> !c.dead && citizen.homeBuildingId.equals(c.homeBuildingId))
			.sorted(Comparator.comparingInt(c -> c.id))
			.toList();
		int index = residents.indexOf(citizen);
		return index >= 0 && index < beds.size() ? Optional.of(beds.get(index)) : Optional.empty();
	}

	private static List<BlockPos> bedsIn(ServerLevel level, Building building) {
		int minY = building.origin().y() - 1;
		int maxY = building.origin().y() + BOX_HEIGHT;
		int radius = searchRadius(building);
		BlockPos centre = new BlockPos(building.origin().x(), building.origin().y(), building.origin().z());
		return level.getPoiManager()
			.getInSquare(h -> h.is(PoiTypes.HOME), centre, radius, PoiManager.Occupancy.ANY)
			.map(PoiRecord::getPos)
			.filter(p -> p.getY() >= minY && p.getY() <= maxY && footprintColumn(building, p))
			.sorted(Comparator.comparingLong(BlockPos::asLong))
			.toList();
	}

	private static boolean footprintColumn(Building building, BlockPos p) {
		return building.footprint().stream().anyMatch(c -> c.x() == p.getX() && c.z() == p.getZ());
	}
}
