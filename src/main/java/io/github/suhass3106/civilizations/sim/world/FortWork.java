package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.world.StarFort.Part;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

public final class FortWork {
	private FortWork() {
	}

	public static boolean hasStarted(Village village) {
		return buildings(village).anyMatch(building -> StarFort.isPart(building.definitionId()));
	}

	public static Optional<Part> next(Village village, List<Part> plan, Function<Part, PlacedTemplate> placed) {
		return plan.stream().filter(part -> !isReady(village, part) && !isBlocked(village, placed.apply(part)))
			.findFirst();
	}

	public static long blocked(Village village, List<Part> plan, Function<Part, PlacedTemplate> placed) {
		return plan.stream().filter(part -> !isReady(village, part) && isBlocked(village, placed.apply(part))).count();
	}

	private static Stream<Building> buildings(Village village) {
		return Stream.concat(village.buildings.stream(),
			village.constructionQueue.stream().map(job -> job.target).filter(target -> target != null));
	}

	private static boolean isReady(Village village, Part part) {
		return buildings(village).anyMatch(building -> building.definitionId().equals(part.kind().definitionId)
			&& building.origin().equals(part.origin()));
	}

	private static boolean isBlocked(Village village, PlacedTemplate part) {
		Set<Pos> columns = columns(part.footprint());
		return buildings(village).anyMatch(building -> columns(building.footprint()).stream().anyMatch(columns::contains));
	}

	private static Set<Pos> columns(Set<Pos> footprint) {
		Set<Pos> columns = new HashSet<>();
		footprint.forEach(pos -> columns.add(new Pos(pos.x(), 0, pos.z())));
		return columns;
	}
}
