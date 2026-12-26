package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class DiveMovement {
	public static final double DIVE_DEPTH = 4.5;
	public static final String DEPTH_CHARGE = "civilizations:depth_charge";
	public static final String TORPEDO = "civilizations:torpedo";
	private static final String HIDDEN = "hidden";

	private DiveMovement() {
	}

	public static boolean isSubmarine(MilitaryCatalog catalog, Craft craft) {
		return catalog.unit(craft.typeId)
			.filter(type -> type.movement().waterDepth() > 0
				&& type.ai().parameters().getOrDefault(HIDDEN, 0.0) > 0)
			.isPresent();
	}

	public static boolean isSubmerged(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		return isSubmarine(catalog, craft) && !craft.crew.isEmpty() && craft.seenUntil <= state.lastTick;
	}

	public static Vec3d renderPosition(CivWorldState state, MilitaryCatalog catalog, Craft craft, double waterY) {
		Vec3d pos = craft.motion.position();
		if (isSubmerged(state, catalog, craft)) {
			return new Vec3d(pos.x(), waterY - DIVE_DEPTH, pos.z());
		}
		return new Vec3d(pos.x(), waterY, pos.z());
	}

	public static boolean canHitSubmerged(WeaponType weapon) {
		return weapon.id().equals(DEPTH_CHARGE) || weapon.id().equals(TORPEDO);
	}
}
