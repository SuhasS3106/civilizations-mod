package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.network.ArmyPayloads.OrderSquads;
import io.github.suhass3106.civilizations.network.ArmyPayloads.TargetWish;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Orders;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;

public final class ArmyOrders {
	private static final PayloadGuard GUARD = new PayloadGuard();

	private ArmyOrders() {
	}

	public static List<Orders.Result> give(CivServer civ, ServerPlayer player, OrderSquads wish) {
		long now = System.currentTimeMillis();
		if (!GUARD.allowRate(player.getUUID(), now)) {
			return List.of();
		}
		if (!PayloadGuard.isTextAllowed(wish.orderId())
				|| !PayloadGuard.isFinite(wish.target().x())
				|| !PayloadGuard.isFinite(wish.target().y())
				|| !PayloadGuard.isFinite(wish.target().z())) {
			GUARD.logThrottled(player.getUUID(), "invalid army order payload", now);
			return List.of();
		}
		PlayerRef ref = new PlayerRef(player.getUUID());
		OrderTarget target = toTarget(wish.target(), ref);
		List<Orders.Result> results = new ArrayList<>();
		for (int squadId : wish.squadIds()) {
			Optional<Army> army = Armies.ofSquad(civ.state(), squadId);
			if (army.isEmpty() || !Roles.mayOrder(civ.state(), ref, army.get())) {
				continue;
			}
			Order.Giver giver = new Order.Giver(army.get().kingdomId, Optional.of(ref),
				Roles.of(civ.state(), army.get().kingdomId, ref));
			Order order = Order.of(wish.orderId(), target, giver, civ.state().lastTick);
			results.add(Orders.give(civ.state(), io.github.suhass3106.civilizations.CivilizationsMod.MILITARY.catalog(),
				giver, squadId, order));
		}
		if (!results.isEmpty()) {
			civ.markDirty();
		}
		return results;
	}

	private static OrderTarget toTarget(TargetWish wish, PlayerRef sender) {
		return switch (wish.kind()) {
			case PLACE -> new OrderTarget.Place(new Vec3d(wish.x(), wish.y(), wish.z()));
			case SQUAD -> new OrderTarget.SquadTarget(wish.id());
			case CRAFT -> new OrderTarget.CraftTarget(wish.id());
			case SETTLEMENT -> new OrderTarget.Settlement(wish.id());
			case PLAYER -> new OrderTarget.PlayerTarget(sender);
		};
	}
}
