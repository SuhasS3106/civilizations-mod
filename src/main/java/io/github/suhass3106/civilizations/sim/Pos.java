package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record Pos(int x, int y, int z) {
	public static Pos containing(Vec3d place) {
		return new Pos((int) Math.floor(place.x()), (int) Math.floor(place.y()), (int) Math.floor(place.z()));
	}

	public static Set<Pos> columns(Collection<Pos> blocks) {
		Set<Pos> columns = new HashSet<>();
		blocks.forEach(block -> columns.add(block.column()));
		return columns;
	}

	public Vec3d middle() {
		return new Vec3d(x + 0.5, y, z + 0.5);
	}

	public Pos column() {
		return new Pos(x, 0, z);
	}

	public Pos offset(int dx, int dy, int dz) {
		return new Pos(x + dx, y + dy, z + dz);
	}

	public List<Pos> neighbours4() {
		return List.of(offset(1, 0, 0), offset(-1, 0, 0), offset(0, 0, 1), offset(0, 0, -1));
	}

	public List<Pos> neighbours6() {
		return List.of(
			offset(1, 0, 0), offset(-1, 0, 0), offset(0, 1, 0), offset(0, -1, 0), offset(0, 0, 1), offset(0, 0, -1));
	}

	public Stream<Pos> circle(int distance, int directions) {
		return IntStream.range(0, directions).mapToDouble(direction -> 2 * Math.PI * direction / directions)
			.mapToObj(angle -> offset((int) Math.round(distance * Math.cos(angle)), 0,
				(int) Math.round(distance * Math.sin(angle))));
	}

	public double horizontalDistance(Pos other) {
		double dx = x - other.x;
		double dz = z - other.z;
		return Math.sqrt(dx * dx + dz * dz);
	}
}
