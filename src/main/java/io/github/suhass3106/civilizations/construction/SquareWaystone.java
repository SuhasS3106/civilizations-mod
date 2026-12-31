package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.construction.Template;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class SquareWaystone {
	private static final String SQUARE_TEMPLATES = Building.TOWN_SQUARE + "/";
	private static final String WAYSTONE = "waystones:andesite_waystone";
	private static final String BELL = "minecraft:bell";
	private static final BlockPos BEHIND = new BlockPos(0, 0, -2);

	public record Places(Pos centre, Pos behind, String post) {
	}

	private SquareWaystone() {
	}

	public static boolean isAvailable() {
		return BlockStrings.parse(WAYSTONE).isPresent();
	}

	public static boolean isWaystone(String block) {
		return BlockNames.id(block).equals(WAYSTONE);
	}

	public static Optional<Places> places(Template template, int rotation) {
		if (!template.id().startsWith(SQUARE_TEMPLATES)) {
			return Optional.empty();
		}
		BlockPos step = TemplateTransform.rotate(BEHIND, rotation);
		return only(template, BELL).flatMap(bell -> {
			Pos possibleCentre = bell.offset(-step.getX(), 0, -step.getZ());
			boolean moved = isWaystone(template.blocks().getOrDefault(possibleCentre, ""));
			Pos centre = moved ? possibleCentre : bell;
			return Optional.ofNullable(template.blocks().get(below(bell)))
				.map(post -> new Places(centre, centre.offset(step.getX(), 0, step.getZ()), post));
		});
	}

	public static Template inCentre(Template template, int rotation) {
		return places(template, rotation)
			.filter(places -> !template.blocks().containsKey(places.behind())
				&& !template.blocks().containsKey(below(places.behind())))
			.map(places -> changed(template, places, rotation))
			.orElse(template);
	}

	static String half(int rotation, String half) {
		Direction front = TemplateTransform.rotation(rotation).rotate(Direction.SOUTH);
		return WAYSTONE + "[facing=" + front.getSerializedName() + ",half=" + half + "]";
	}

	static Pos below(Pos pos) {
		return pos.offset(0, -1, 0);
	}

	private static Template changed(Template template, Places places, int rotation) {
		Map<Pos, String> blocks = new HashMap<>(template.blocks());
		blocks.put(places.behind(), blocks.get(places.centre()));
		blocks.put(below(places.behind()), places.post());
		blocks.put(below(places.centre()), half(rotation, "lower"));
		blocks.put(places.centre(), half(rotation, "upper"));
		return new Template(template.id(), blocks, template.footprint(), template.entrance(), template.ledger(),
			template.trackPorts(), template.staffSpots());
	}

	private static Optional<Pos> only(Template template, String id) {
		var found = template.blocks().entrySet().stream()
			.filter(entry -> BlockNames.id(entry.getValue()).equals(id)).map(Map.Entry::getKey).toList();
		return found.size() == 1 ? Optional.of(found.getFirst()) : Optional.empty();
	}
}
