package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.military.craft.LevelGround;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition.Waterside;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.military.craft.DockFront;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class DockGround {
	private DockGround() {
	}

	public static BlockPos origin(Level level, BuildingDefinition definition, Set<Pos> relativeFootprint, int rotation,
			BlockPos aimed) {
		if (definition.waterside().isEmpty()) {
			return aimed;
		}
		Waterside waterside = definition.waterside().get();
		OptionalInt water = waterHeight(level, waterside, placed(relativeFootprint, aimed), rotation);
		return water.isPresent() ? aimed.atY(water.getAsInt() - waterside.waterLine()) : aimed;
	}

	public static SiteSearch.Ground of(Level level, BuildingDefinition definition) {
		return definition.waterside().<SiteSearch.Ground>map(side -> (site, template) -> onTheWater(level, side, site,
			template)).orElse(SiteSearch.Ground.ANY);
	}

	private static Optional<SiteSearch.Site> onTheWater(Level level, Waterside waterside, SiteSearch.Site site,
			Template template) {
		OptionalInt water = waterHeight(level, waterside, site.placed().footprint(), site.rotation());
		if (water.isEmpty()) {
			return Optional.empty();
		}
		Pos origin = new Pos(site.origin().x(), water.getAsInt() - waterside.waterLine(), site.origin().z());
		return Optional.of(new SiteSearch.Site(origin, site.rotation(), template.at(origin)));
	}

	public static boolean isDry(Level level, BuildingDefinition definition, Set<Pos> footprint, int rotation) {
		return definition.waterside().filter(side -> waterHeight(level, side, footprint, rotation).isEmpty()).isPresent();
	}

	private static Set<Pos> placed(Set<Pos> relativeFootprint, BlockPos aimed) {
		Set<Pos> placed = new HashSet<>();
		relativeFootprint.forEach(pos -> placed.add(pos.offset(aimed.getX(), 0, aimed.getZ())));
		return placed;
	}

	private static OptionalInt waterHeight(Level level, Waterside waterside, Set<Pos> footprint, int rotation) {
		LevelGround ground = new LevelGround(level, level.getMinY());
		List<Vec3d> soundings = DockFront.of(footprint, rotation).soundings();
		boolean deep = soundings.stream().allMatch(at -> ground.waterDepth(at.x(), at.z()) >= waterside.depth());
		List<Double> heights = soundings.stream().map(at -> ground.height(at.x(), at.z())).distinct().toList();
		return deep && heights.size() == 1 ? OptionalInt.of(heights.getFirst().intValue()) : OptionalInt.empty();
	}
}
