package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class TownBell {
	record Square(Building building, Template template, SquareWaystone.Places places) {
		boolean hasWaystone() {
			return SquareWaystone.isWaystone(template.blocks().get(places.centre()));
		}

		Pos centre() {
			return inWorld(places.centre());
		}

		Pos behind() {
			return inWorld(places.behind());
		}

		private Pos inWorld(Pos relative) {
			Pos origin = building.origin();
			return relative.offset(origin.x(), origin.y(), origin.z());
		}
	}

	private TownBell() {
	}

	public static Pos at(ServerLevel level, Village village) {
		return square(level, village).map(square -> bell(level, square)).orElse(village.centre);
	}

	public static Optional<Pos> at(ServerLevel level, Building building) {
		return square(level, building).map(square -> bell(level, square));
	}

	private static Pos bell(ServerLevel level, Square square) {
		return square.hasWaystone() && !isBell(level, square.centre()) ? square.behind() : square.centre();
	}

	static Optional<Square> square(ServerLevel level, Village village) {
		return village.buildings.stream()
			.filter(building -> building.definitionId().equals(Building.TOWN_SQUARE))
			.flatMap(building -> square(level, building).stream())
			.filter(square -> square.centre().equals(village.centre))
			.findFirst();
	}

	private static Optional<Square> square(ServerLevel level, Building building) {
		return BuildingModels.recorded(CivServer.get(level.getServer()), building)
			.flatMap(template -> SquareWaystone.places(template, building.rotation())
				.map(places -> new Square(building, template, places)));
	}

	static boolean isBell(ServerLevel level, Pos pos) {
		BlockPos place = Positions.toBlockPos(pos);
		return level.isLoaded(place) && level.getBlockState(place).is(Blocks.BELL);
	}
}
