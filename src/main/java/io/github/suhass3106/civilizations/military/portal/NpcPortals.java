package io.github.suhass3106.civilizations.military.portal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import net.minecraft.world.entity.Entity;

public final class NpcPortals {
	private NpcPortals() {
	}

	public static boolean isNpc(Entity entity) {
		return entity instanceof CitizenEntity || entity instanceof SoldierBody;
	}

	public static boolean blocked(Entity entity) {
		return isNpc(entity) || entity.hasPassenger(NpcPortals::blocked);
	}
}
