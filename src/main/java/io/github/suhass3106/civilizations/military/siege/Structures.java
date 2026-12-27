package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.block.SettlementFlagBlock;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId.Part;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.WallPart;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Structures {
	private static final int ORIGIN_MARGIN = 32;

	public record Structure(StructureId id, String name, Template template, Pos origin, double strength,
			List<Cost> price) {
		public boolean contains(Pos pos) {
			return template.blocks().containsKey(pos.offset(-origin.x(), -origin.y(), -origin.z()));
		}

		public Map<Pos, String> blocks() {
			return template.at(origin).blocks();
		}

		public Stage damage(CivWorldState state, double amount) {
			return id.part() == Part.WALL
				? StructureHealth.damageWall(state, id, template.footprint().size(), amount)
				: StructureHealth.damage(state, id, amount);
		}
	}

	private Structures() {
	}

	public static List<Structure> of(ServerLevel level, Village village) {
		CivServer civ = CivServer.get(level.getServer());
		List<WallPart> walls = walls(level, village);
		return Stream.concat(village.buildings.stream().flatMap(building -> building(civ, village, building).stream()),
			IntStream.range(0, walls.size()).boxed().flatMap(i -> wall(civ, village, i, walls.get(i)).stream())).toList();
	}

	public static List<Structure> near(ServerLevel level, Village village, Pos centre, int radius) {
		CivServer civ = CivServer.get(level.getServer());
		int limit = radius + ORIGIN_MARGIN;
		Stream<Structure> buildings = village.buildings.stream()
			.filter(building -> within(building.origin(), centre, limit))
			.flatMap(building -> building(civ, village, building).stream());
		List<WallPart> walls = village.walled ? walls(level, village) : List.of();
		Stream<Structure> wallParts = IntStream.range(0, walls.size()).boxed()
			.filter(i -> within(walls.get(i).origin(), centre, limit))
			.flatMap(i -> wall(civ, village, i, walls.get(i)).stream());
		return Stream.concat(buildings, wallParts).toList();
	}

	private static boolean within(Pos a, Pos b, int limit) {
		return Math.abs(a.x() - b.x()) <= limit && Math.abs(a.z() - b.z()) <= limit;
	}

	public static Optional<Structure> find(ServerLevel level, Village village, StructureId id) {
		CivServer civ = CivServer.get(level.getServer());
		if (id.part() == Part.BUILDING) {
			return village.buildings.stream().filter(building -> building.id() == id.number()).findFirst()
				.flatMap(building -> building(civ, village, building));
		}
		List<WallPart> walls = walls(level, village);
		return id.number() < walls.size() ? wall(civ, village, id.number(), walls.get(id.number())) : Optional.empty();
	}

	public static boolean mayBreak(BlockState state) {
		return !state.isAir() && !state.hasBlockEntity() && !(state.getBlock() instanceof BedBlock)
			&& !(state.getBlock() instanceof SettlementFlagBlock) && state.getFluidState().isEmpty();
	}

	static boolean mayFall(String block) {
		return BlockStrings.parse(block).filter(Structures::mayBreak).isPresent();
	}

	private static Optional<Structure> building(CivServer civ, Village village, Building building) {
		return BuildingModels.recorded(civ, building)
			.map(template -> new Structure(StructureId.building(village.id, building.id()), building.definitionId(),
				template, building.origin(), strength(civ, building), price(civ, building)));
	}

	private static List<Cost> price(CivServer civ, Building building) {
		return civ.definitions().get(building.definitionId()).flatMap(definition -> definition.level(building.level()))
			.map(LevelDefinition::cost).orElse(List.of());
	}

	private static double strength(CivServer civ, Building building) {
		return civ.definitions().get(building.definitionId()).map(definition -> definition.strength(building.level()))
			.orElse(1.0);
	}

	private static Optional<Structure> wall(CivServer civ, Village village, int number, WallPart part) {
		return civ.templates().get(part.templateId(), part.rotation())
			.map(template -> new Structure(StructureId.wall(village.id, number), withoutLevel(part.templateId()), template,
				part.origin(), StructureHealth.WALL_STRENGTH, WallPrices.of(part.templateId())));
	}

	private static String withoutLevel(String templateId) {
		int slash = templateId.indexOf('/');
		return slash < 0 ? templateId : templateId.substring(0, slash);
	}

	private static List<WallPart> walls(ServerLevel level, Village village) {
		return village.siteKey == null ? List.of() : WorldPlan.of(level)
			.map(plan -> plan.settlement(SiteKey.parse(village.siteKey)).wall()).orElse(List.of());
	}
}
