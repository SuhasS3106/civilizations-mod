package io.github.suhass3106.civilizations.sim.military.portal;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record NetherRoad(RoadSize size, Pos bend, int firstDirection, int firstLength, int secondDirection,
		int secondLength) {
	public static final int SCALE = 8;
	public static final int END_DEPTH = 2;
	private static final int LOWEST = 40;
	private static final int LEVELS = 7;
	private static final int SPACE_BETWEEN_LEVELS = 2;
	private static final int PORTAL_HEIGHT = 3;
	private static final int PORTAL_LEFT = 2;
	private static final int PORTAL_RIGHT = 3;
	private static final String WALL = "minecraft:polished_blackstone_bricks";
	private static final String FRAME = "minecraft:obsidian";
	private static final String PORTAL = "minecraft:nether_portal[axis=x]";

	public enum Shape {
		STRAIGHT,
		CORNER,
		END
	}

	public record RoadPart(Shape shape, Pos corner, int rotation) {
	}

	public static NetherRoad between(int linkId, Pos firstPortal, Pos secondPortal, RoadSize size) {
		Pos first = inTheNether(firstPortal);
		Pos second = inTheNether(secondPortal);
		int y = LOWEST + Math.floorMod(linkId, LEVELS) * (size.height() + SPACE_BETWEEN_LEVELS);
		Pos bend = new Pos(second.x(), y, first.z());
		int alongX = first.x() - second.x();
		int alongZ = second.z() - first.z();
		return new NetherRoad(size, bend, alongX < 0 ? -1 : 1, straights(alongX, size), alongZ < 0 ? -1 : 1,
			straights(alongZ, size));
	}

	private static Pos inTheNether(Pos portal) {
		return new Pos(Math.floorDiv(portal.x(), SCALE), portal.y(), Math.floorDiv(portal.z(), SCALE));
	}

	private static int straights(int distance, RoadSize size) {
		return Math.max(1, (int) Math.round((double) (Math.abs(distance) - size.half()) / size.length()));
	}

	public Vec3d firstPlace() {
		return middle(firstDirection * lastStep(firstLength), 0);
	}

	public Vec3d bendPlace() {
		return middle(0, 0);
	}

	public Vec3d secondPlace() {
		return middle(0, secondDirection * lastStep(secondLength));
	}

	private int lastStep(int straights) {
		return size.half() + straights * size.length() - 1;
	}

	private Vec3d middle(int dx, int dz) {
		return new Vec3d(bend.x() + dx + 0.5, bend.y() + 1, bend.z() + dz + 0.5);
	}

	public double length() {
		return lastStep(firstLength) + lastStep(secondLength);
	}

	public List<RoadPart> parts() {
		List<RoadPart> parts = new ArrayList<>();
		parts.add(endAlongX());
		for (int i = firstLength - 1; i >= 0; i--) {
			parts.add(new RoadPart(Shape.STRAIGHT, alongX(start(i), size.length()), 1));
		}
		parts.add(new RoadPart(Shape.CORNER, bend.offset(-size.half(), 0, -size.half()), cornerRotation()));
		for (int i = 0; i < secondLength; i++) {
			parts.add(new RoadPart(Shape.STRAIGHT, alongZ(start(i), size.length()), 0));
		}
		parts.add(endAlongZ());
		return parts;
	}

	private int start(int straights) {
		return size.half() + 1 + straights * size.length();
	}

	private RoadPart endAlongX() {
		return new RoadPart(Shape.END, alongX(start(firstLength), END_DEPTH), firstDirection > 0 ? 3 : 1);
	}

	private RoadPart endAlongZ() {
		return new RoadPart(Shape.END, alongZ(start(secondLength), END_DEPTH), secondDirection > 0 ? 0 : 2);
	}

	private Pos alongX(int distance, int depth) {
		return bend.offset(firstDirection > 0 ? distance : -distance - depth + 1, 0, -size.half());
	}

	private Pos alongZ(int distance, int depth) {
		return bend.offset(-size.half(), 0, secondDirection > 0 ? distance : -distance - depth + 1);
	}

	private int cornerRotation() {
		if (secondDirection > 0) {
			return firstDirection > 0 ? 0 : 1;
		}
		return firstDirection > 0 ? 3 : 2;
	}

	public static Map<Pos, String> endBlocks(RoadSize size) {
		Map<Pos, String> blocks = new HashMap<>();
		for (int x = 0; x < size.width(); x++) {
			for (int y = 0; y < size.height(); y++) {
				blocks.put(new Pos(x, y, 0), blockOfTheEnd(x, y));
				blocks.put(new Pos(x, y, 1), WALL);
			}
		}
		return blocks;
	}

	private static String blockOfTheEnd(int x, int y) {
		boolean inColumns = x >= PORTAL_LEFT && x <= PORTAL_RIGHT;
		if (inColumns && y >= 1 && y <= PORTAL_HEIGHT) {
			return PORTAL;
		}
		boolean inFrame = x >= PORTAL_LEFT - 1 && x <= PORTAL_RIGHT + 1 && y <= PORTAL_HEIGHT + 1;
		return inFrame ? FRAME : WALL;
	}
}
