package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.WallPart;
import io.github.suhass3106.civilizations.sim.world.WallRing.Style;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

public final class StarFort {
	public static final int FARTHEST = 32;
	private static final Style STYLE = new Style(Kind.WALL.templateId, Kind.CORNER.templateId, Kind.GATE.templateId);

	public enum Kind {
		WALL("civilizations:star_fort", "civilizations:star_fort_wall/level_1"),
		CORNER("civilizations:star_fort_corner", "civilizations:star_fort_corner/level_1"),
		GATE("civilizations:star_fort_gate", "civilizations:star_fort_gate/level_1");

		public final String definitionId;
		public final String templateId;

		Kind(String definitionId, String templateId) {
			this.definitionId = definitionId;
			this.templateId = templateId;
		}
	}

	public record Part(Kind kind, Pos origin, int rotation) {
	}

	private record Choice(List<WallRing.Part> parts, long blocked, int half) {
	}

	private StarFort() {
	}

	public static boolean isPart(String definitionId) {
		return Arrays.stream(Kind.values()).anyMatch(kind -> kind.definitionId.equals(definitionId));
	}

	public static List<Part> plan(SettlementPlan town, TemplateShapes shapes) {
		if (town.wall().isEmpty()) {
			return List.of();
		}
		SettlementSite site = town.site();
		ShapeBook book = new ShapeBook(shapes);
		Set<Pos> taken = taken(town, shapes);
		int old = halfOfTheWall(town, shapes);
		return IntStream.rangeClosed(old, old + FARTHEST).boxed()
			.flatMap(half -> ring(book, half, taken).stream())
			.min(Comparator.comparingLong(Choice::blocked).thenComparingInt(Choice::half))
			.map(choice -> choice.parts().stream().map(part -> inWorld(site, part)).toList())
			.orElse(List.of());
	}

	private static Part inWorld(SettlementSite site, WallRing.Part part) {
		Kind kind = Arrays.stream(Kind.values()).filter(k -> k.templateId.equals(part.shape().templateId()))
			.findFirst().orElseThrow();
		return new Part(kind, part.shape().originFor(part.area()).offset(site.x(), site.surfaceY(), site.z()),
			part.shape().rotation());
	}

	private static Optional<Choice> ring(ShapeBook book, int half, Set<Pos> taken) {
		List<WallRing.Part> parts = new WallRing(book, STYLE, half).parts().stream().distinct().toList();
		if (overlap(parts)) {
			return Optional.empty();
		}
		return Optional.of(new Choice(parts, parts.stream().filter(part -> isTaken(part.area(), taken)).count(), half));
	}

	private static boolean overlap(List<WallRing.Part> parts) {
		return IntStream.range(0, parts.size()).anyMatch(i -> IntStream.range(i + 1, parts.size())
			.anyMatch(j -> parts.get(i).area().intersects(parts.get(j).area())));
	}

	private static boolean isTaken(Area area, Set<Pos> taken) {
		return taken.stream().anyMatch(pos -> area.contains(pos.x(), pos.z()));
	}

	private static Set<Pos> taken(SettlementPlan town, TemplateShapes shapes) {
		Set<Pos> taken = new HashSet<>();
		town.plots().forEach(plot -> taken.addAll(columns(town, shapes.get(plot.templateId(), plot.rotation()), plot.origin())));
		return taken;
	}

	private static Set<Pos> columns(SettlementPlan town, Template template, Pos origin) {
		Set<Pos> columns = new HashSet<>();
		template.footprint().forEach(pos -> columns.add(
			new Pos(pos.x() + origin.x() - town.site().x(), 0, pos.z() + origin.z() - town.site().z())));
		return columns;
	}

	private static int halfOfTheWall(SettlementPlan town, TemplateShapes shapes) {
		int farthest = 0;
		for (WallPart part : town.wall()) {
			for (Pos pos : columns(town, shapes.get(part.templateId(), part.rotation()), part.origin())) {
				farthest = Math.max(farthest, Math.max(Math.abs(pos.x()), Math.abs(pos.z())));
			}
		}
		return farthest;
	}
}
