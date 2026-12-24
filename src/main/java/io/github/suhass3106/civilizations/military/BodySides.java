package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import java.util.OptionalInt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class BodySides {
	private BodySides() {
	}

	public static boolean fights(LivingEntity body) {
		return body instanceof SoldierBody
			|| body instanceof CitizenEntity citizen && (citizen.job() == Job.GUARD || citizen.job() == Job.SOLDIER);
	}

	public static OptionalInt kingdom(CivWorldState state, Entity body) {
		if (body instanceof SoldierBody soldier) {
			return soldier.kingdomId();
		}
		return body instanceof CitizenEntity citizen
			? Kingdoms.of(state, citizen.villageId()).stream().mapToInt(kingdom -> kingdom.id).findFirst()
			: OptionalInt.empty();
	}

	public static boolean enemies(CivWorldState state, Entity one, Entity other) {
		OptionalInt first = kingdom(state, one);
		return first.isPresent() && isEnemyOf(state, first.getAsInt(), other);
	}

	public static boolean isEnemyOf(CivWorldState state, int kingdomId, Entity other) {
		OptionalInt side = kingdom(state, other);
		return side.isPresent() && side.getAsInt() != kingdomId
			&& Sides.relation(state, kingdomId, side.getAsInt()) == Relation.ENEMY;
	}

	public static boolean isEnemySoldierOf(CivWorldState state, int kingdomId, LivingEntity other) {
		return fights(other) && isEnemyOf(state, kingdomId, other);
	}
}
