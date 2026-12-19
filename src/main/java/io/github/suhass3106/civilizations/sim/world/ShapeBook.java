package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

final class ShapeBook {
	record Shape(String templateId, int rotation, Area bounds, int entranceX, int entranceZ) {
		Area at(Pos origin) {
			return bounds.shifted(origin.x(), origin.z());
		}

		Pos originFor(Area target) {
			return new Pos(target.minX() - bounds.minX(), 0, target.minZ() - bounds.minZ());
		}

		int entranceOffset(CardinalDir axis) {
			return entranceX * axis.dx() + entranceZ * axis.dz() - bounds.from(axis);
		}
	}

	private record Key(String templateId, int rotation) {
	}

	private final TemplateShapes templates;
	private final Map<Key, Shape> shapes = new HashMap<>();

	ShapeBook(TemplateShapes templates) {
		this.templates = templates;
	}

	TemplateShapes templates() {
		return templates;
	}

	int buffer(String definitionId) {
		return templates.buffer(definitionId);
	}

	Shape rotated(String templateId, int rotation) {
		return shapes.computeIfAbsent(new Key(templateId, rotation), this::measure);
	}

	Shape facing(String templateId, CardinalDir entranceSide) {
		for (int rotation = 0; rotation < 4; rotation++) {
			Shape shape = rotated(templateId, rotation);
			Area bounds = shape.bounds();
			if (!bounds.contains(shape.entranceX() + entranceSide.dx(), shape.entranceZ() + entranceSide.dz())) {
				return shape;
			}
		}
		throw new IllegalStateException("template " + templateId + " has no entrance at its edge");
	}

	Shape first(String definitionId, int level, CardinalDir entranceSide) {
		return facing(templates.templates(definitionId, level).getFirst(), entranceSide);
	}

	Shape any(String definitionId, int level, CardinalDir entranceSide, SplittableRandom random) {
		List<String> ids = templates.templates(definitionId, level);
		return facing(ids.get(random.nextInt(ids.size())), entranceSide);
	}

	IllegalStateException doesNotFit(String definitionId, int level) {
		return doesNotFit(templates.templates(definitionId, level).stream()
			.map(id -> rotated(id, 0))
			.reduce((a, b) -> size(a) >= size(b) ? a : b).orElseThrow());
	}

	static IllegalStateException doesNotFit(Shape shape) {
		return new IllegalStateException("template " + shape.templateId() + " ("
			+ shape.bounds().length(CardinalDir.EAST) + " x " + shape.bounds().length(CardinalDir.SOUTH)
			+ ") does not fit in a settlement");
	}

	private static int size(Shape shape) {
		return shape.bounds().length(CardinalDir.EAST) * shape.bounds().length(CardinalDir.SOUTH);
	}

	private Shape measure(Key key) {
		Template template = templates.get(key.templateId(), key.rotation());
		var x = template.footprint().stream().mapToInt(Pos::x).summaryStatistics();
		var z = template.footprint().stream().mapToInt(Pos::z).summaryStatistics();
		return new Shape(key.templateId(), key.rotation(), new Area(x.getMin(), z.getMin(), x.getMax(), z.getMax()),
			template.entrance().x(), template.entrance().z());
	}
}
