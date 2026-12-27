package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record Barrel(Optional<String> weapon, Mount mount, Vec3d turret, double turretYaw, Vec3d pivot, double rest,
		double highest, double lowest, double turnSpeed, List<Vec3d> ends, Optional<Vec3d> sight) {
	private static final double FREE_ARC = 110;
	private static final double LAST_ARC = 150;
	private static final double SAME_SIDE = 0.5;

	public enum Mount {
		TURRET,
		CARRIAGE,
		FIXED,
		FREE;

		public boolean moves() {
			return this == TURRET || this == CARRIAGE;
		}
	}

	public record Hull(Vec3d place, Attitude attitude, double middle, boolean narrow) {
		private Vec3d world(Vec3d local) {
			return place.add(new Vec3d(0, middle, 0)).add(attitude.right().scale(local.x()))
				.add(attitude.up().scale(local.y() - middle)).add(attitude.nose().scale(local.z()));
		}
	}

	public boolean isFor(String weaponId) {
		return weapon.filter(weaponId::equals).isPresent();
	}

	public GunAim limited(GunAim wanted) {
		double pitch = Math.clamp(wanted.pitch(), highest, lowest);
		return new GunAim(mount == Mount.TURRET ? wanted.yaw() : 0, pitch);
	}

	public boolean elevates() {
		return highest < lowest;
	}

	public boolean bears(double yaw, boolean narrow) {
		return mount != Mount.TURRET || !narrow || Math.abs(Heading.wrap(yaw - turretYaw)) <= FREE_ARC;
	}

	public static double inArc(double turn) {
		return turn * Math.clamp((LAST_ARC - Math.abs(turn)) / (LAST_ARC - FREE_ARC), 0, 1);
	}

	private double yaw(double aimed, boolean narrow) {
		if (mount != Mount.TURRET) {
			return 0;
		}
		double turn = Heading.wrap(aimed - turretYaw);
		return turretYaw + (narrow ? inArc(turn) : turn);
	}

	public Vec3d axis(Hull hull) {
		return hull.world(turret.add(new Vec3d(0, pivot.y(), 0)));
	}

	public Vec3d end(Hull hull, GunAim aim, int shot) {
		List<Vec3d> usable = mount == Mount.FREE ? onTheSideOf(aim.yaw()) : ends;
		Vec3d end = usable.get(Math.floorMod(shot, usable.size()));
		return hull.world(placed(elevated(end, aim.pitch()), aim.yaw(), hull.narrow()));
	}

	private List<Vec3d> onTheSideOf(double yaw) {
		double right = Math.sin(Math.toRadians(yaw));
		double best = ends.stream().max(Comparator.comparingDouble(end -> end.x() * right)).orElseThrow().x() * right;
		return ends.stream().filter(end -> end.x() * right >= best - SAME_SIDE).toList();
	}

	public Optional<Vec3d> eye(Hull hull, double yaw, double pitch) {
		return sight.map(place -> {
			double bodyYaw = mount == Mount.TURRET ? yaw : 0;
			Vec3d above = new Vec3d(place.x(), place.y() - turret.y() - pivot.y(), place.z() - pivot.z());
			return hull.world(placed(pivot.add(pitched(above, pitch)), bodyYaw, false));
		});
	}

	private Vec3d elevated(Vec3d end, double pitch) {
		return elevates() ? pivot.add(pitched(end, pitch)) : pivot.add(end);
	}

	private Vec3d placed(Vec3d inTurret, double aimedYaw, boolean narrow) {
		double radians = Math.toRadians(yaw(aimedYaw, narrow));
		return turret.add(new Vec3d(inTurret.x() * Math.cos(radians) + inTurret.z() * Math.sin(radians), inTurret.y(),
			inTurret.z() * Math.cos(radians) - inTurret.x() * Math.sin(radians)));
	}

	private static Vec3d pitched(Vec3d local, double pitch) {
		double radians = Math.toRadians(pitch);
		return new Vec3d(local.x(), local.y() * Math.cos(radians) - local.z() * Math.sin(radians),
			local.z() * Math.cos(radians) + local.y() * Math.sin(radians));
	}
}
