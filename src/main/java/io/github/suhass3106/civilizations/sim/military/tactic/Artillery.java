package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public final class Artillery {
	public static final double BEHIND_THE_FRONT = 12;

	private Artillery() {
	}

	public static boolean is(MilitaryCatalog catalog, Squad squad) {
		return distance(catalog, squad) > 0;
	}

	private static double distance(MilitaryCatalog catalog, Squad squad) {
		return catalog.unit(squad.unitId).filter(UnitType::isCraft).map(UnitType::distance).orElse(0.0);
	}

	static Order order(Squad squad, BattlefieldView view, int kingdomId, long tick) {
		squad.strict = true;
		return new Order(Order.HOLD, new OrderTarget.Place(place(squad, view)), Formations.LINE, Order.Limits.NORMAL,
			Order.Giver.king(kingdomId), tick);
	}

	private static Vec3d place(Squad squad, BattlefieldView view) {
		Vec3d own = BattlefieldView.place(squad);
		List<Soldier> front = view.friends().stream()
			.filter(friend -> !friend.broken() && !is(view.catalog(), friend))
			.flatMap(friend -> friend.members.stream()).toList();
		if (front.isEmpty() || view.enemies().isEmpty()) {
			return own;
		}
		Vec3d protectors = Battles.middle(front).orElse(own);
		Vec3d enemy = view.nearest(protectors).map(BattlefieldView::place).orElse(own);
		Vec3d apart = protectors.subtract(enemy);
		Vec3d back = new Vec3d(apart.x(), 0, apart.z()).normalize();
		double away = Math.max(distance(view.catalog(), squad), apart.horizontalLength() + BEHIND_THE_FRONT);
		Vec3d place = enemy.add(back.scale(away));
		return new Vec3d(place.x(), own.y(), place.z());
	}
}
