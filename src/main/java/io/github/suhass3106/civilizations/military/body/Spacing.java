package io.github.suhass3106.civilizations.military.body;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;

final class Spacing {
	private static final double ROOM = 0.6;
	private static final double ROOM_FOR_HORSES = 1;
	private static final double HEIGHT = 1.5;
	private static final double PUSH = 0.05;
	private static final double SMALLEST = 1.0e-3;

	private Spacing() {
	}

	static void keepApart(Collection<SoldierBody> bodies) {
		Map<Long, List<SoldierBody>> cells = new HashMap<>();
		for (SoldierBody body : bodies) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					List<SoldierBody> near = cells.get(BlockPos.asLong(body.getBlockX() + dx, 0, body.getBlockZ() + dz));
					if (near != null) {
						near.forEach(other -> separate(body, other));
					}
				}
			}
			cells.computeIfAbsent(BlockPos.asLong(body.getBlockX(), 0, body.getBlockZ()), key -> new ArrayList<>())
				.add(body);
		}
	}

	private static void separate(SoldierBody one, SoldierBody other) {
		double x = one.getX() - other.getX();
		double z = one.getZ() - other.getZ();
		double distance = Math.sqrt(x * x + z * z);
		double room = one.isPassenger() && other.isPassenger() ? ROOM_FOR_HORSES : ROOM;
		if (distance >= room ||Math.abs(one.getY() - other.getY()) >= HEIGHT) {
			return;
		}
		double wayX = distance < SMALLEST ? 1 : x / distance;
		double wayZ = distance < SMALLEST ? 0 : z / distance;
		one.getRootVehicle().push(wayX * PUSH, 0, wayZ * PUSH);
		other.getRootVehicle().push(-wayX * PUSH, 0, -wayZ * PUSH);
	}
}
