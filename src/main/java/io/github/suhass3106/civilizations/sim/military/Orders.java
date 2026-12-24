package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Order.Giver;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.OrderType;
import io.github.suhass3106.civilizations.sim.military.type.TargetKind;
import java.util.Optional;

public final class Orders {
	public static final String NO_SQUAD = "no_squad";
	public static final String OTHER_KINGDOM = "other_kingdom";
	public static final String NO_RIGHT = "no_right";
	public static final String INACTIVE = "inactive";
	public static final String BROKEN = "broken";
	public static final String UNKNOWN_ORDER = "unknown_order";
	public static final String NOT_IN_ORDER_SET = "not_in_order_set";
	public static final String WRONG_TARGET = "wrong_target";
	public static final String HIGHER_ROLE = "higher_role";

	public sealed interface Result {
	}

	public record Accepted(Order order) implements Result {
	}

	public record Refused(String reasonKey) implements Result {
	}

	private Orders() {
	}

	public static Giver giver(CivWorldState state, int kingdomId, PlayerRef player) {
		return new Giver(kingdomId, Optional.of(player), Roles.of(state, kingdomId, player));
	}

	public static Result give(CivWorldState state, MilitaryCatalog catalog, Giver giver, int squadId, Order order) {
		Optional<Army> army = Armies.ofSquad(state, squadId);
		if (army.isEmpty()) {
			return new Refused(NO_SQUAD);
		}
		Squad squad = Armies.squad(state, squadId).orElseThrow();
		Optional<String> refusal = refusalOfTheGiver(state, giver, army.get())
			.or(() -> refusalOfTheSquad(squad))
			.or(() -> refusalOfTheOrder(catalog, squad, order))
			.or(() -> Optional.of(HIGHER_ROLE).filter(reason -> higherRoleWasFirst(squad.order, giver, order.tick())));
		if (refusal.isPresent()) {
			return new Refused(refusal.get());
		}
		squad.order = new Order(order.type(), order.target(), order.formation(), order.limits(), giver, order.tick());
		return new Accepted(squad.order);
	}

	private static Optional<String> refusalOfTheGiver(CivWorldState state, Giver giver, Army army) {
		if (giver.kingdomId() != army.kingdomId) {
			return Optional.of(OTHER_KINGDOM);
		}
		boolean allowed = giver.player().map(player -> Roles.mayOrder(state, player, army))
			.orElse(giver.role() == Role.RULER);
		return allowed ? Optional.empty() : Optional.of(NO_RIGHT);
	}

	private static Optional<String> refusalOfTheSquad(Squad squad) {
		if (squad.inactive) {
			return Optional.of(INACTIVE);
		}
		return squad.broken() ? Optional.of(BROKEN) : Optional.empty();
	}

	private static Optional<String> refusalOfTheOrder(MilitaryCatalog catalog, Squad squad, Order order) {
		Optional<OrderType> type = catalog.order(order.type());
		if (type.isEmpty()) {
			return Optional.of(UNKNOWN_ORDER);
		}
		if (catalog.unit(squad.unitId).filter(unit -> unit.squad().orderSet().contains(order.type())).isEmpty()) {
			return Optional.of(NOT_IN_ORDER_SET);
		}
		return type.get().targets().contains(TargetKind.of(order.target())) ? Optional.empty() : Optional.of(WRONG_TARGET);
	}

	private static boolean higherRoleWasFirst(Order now, Giver giver, long tick) {
		return now.tick() == tick && now.giver().role().above(giver.role());
	}
}
