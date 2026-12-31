package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class TrackPorts {
	private static final int TRACK_LAYER = 1;
	private static final int PLATFORM_REACH = 3;
	private static final List<String> RAILS = List.of("minecraft:rail[", "minecraft:powered_rail[");
	private static final Pattern SHAPE = Pattern.compile("shape=([a-z_]+)");

	private record Candidate(Pos pos, CardinalDir outward) {
		int across() {
			return outward.dx() != 0 ? pos.z() : pos.x();
		}
	}

	private TrackPorts() {
	}

	public static List<TrackPort> find(Map<Pos, String> blocks, Set<Pos> footprint) {
		List<Candidate> candidates = new ArrayList<>();
		blocks.forEach((pos, block) -> {
			if (pos.y() == TRACK_LAYER) {
				for (CardinalDir direction : directions(block)) {
					if (!footprint.contains(new Pos(pos.x() + direction.dx(), 0, pos.z() + direction.dz()))) {
						candidates.add(new Candidate(pos, direction));
					}
				}
			}
		});
		List<Integer> acrossValues = candidates.stream().map(Candidate::across).distinct().sorted().toList();
		return candidates.stream()
			.map(c -> new TrackPort(c.pos(), c.outward(), acrossValues.indexOf(c.across()), !hasPlatform(blocks, c)))
			.sorted(Comparator.comparingInt(TrackPort::trackIndex).thenComparing(TrackPort::outward))
			.toList();
	}

	private static boolean hasPlatform(Map<Pos, String> blocks, Candidate port) {
		List<Pos> rails = rails(blocks, port);
		long beside = rails.stream().filter(rail -> platformIsBeside(blocks, rail, port.outward())).count();
		return 2 * beside > rails.size();
	}

	private static List<Pos> rails(Map<Pos, String> blocks, Candidate port) {
		List<Pos> rails = new ArrayList<>();
		Pos at = port.pos();
		while (directions(blocks.getOrDefault(at, "")).contains(port.outward())) {
			rails.add(at);
			at = beside(at, port.outward().opposite(), 1);
		}
		return rails;
	}

	private static boolean platformIsBeside(Map<Pos, String> blocks, Pos rail, CardinalDir along) {
		return Stream.of(along.rotate(1), along.rotate(3)).anyMatch(side -> IntStream.rangeClosed(1, PLATFORM_REACH)
			.mapToObj(step -> blocks.get(beside(rail, side, step))).filter(Objects::nonNull).findFirst()
			.filter(block -> RAILS.stream().noneMatch(block::startsWith)).isPresent());
	}

	private static Pos beside(Pos pos, CardinalDir direction, int steps) {
		return new Pos(pos.x() + steps * direction.dx(), pos.y(), pos.z() + steps * direction.dz());
	}

	private static List<CardinalDir> directions(String block) {
		if (RAILS.stream().noneMatch(block::startsWith)) {
			return List.of();
		}
		Matcher shape = SHAPE.matcher(block);
		if (!shape.find()) {
			return List.of();
		}
		return switch (shape.group(1)) {
			case "east_west" -> List.of(CardinalDir.EAST, CardinalDir.WEST);
			case "north_south" -> List.of(CardinalDir.NORTH, CardinalDir.SOUTH);
			default -> List.of();
		};
	}
}
