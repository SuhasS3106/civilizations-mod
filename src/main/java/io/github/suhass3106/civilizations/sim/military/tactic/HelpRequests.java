package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest.Target;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class HelpRequests {
	public static final long LASTS = 600;
	public static final double FRIENDS_AWAY = 8;

	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Battle battle;
	private final int side;
	private final long tick;
	private final List<Squad> friends;
	private final List<Squad> enemies;
	private final Set<Integer> friendIds;
	private final Set<Integer> enemyIds;
	private final Map<Integer, Vec3d> places = new HashMap<>();
	private final Map<List<String>, Boolean> hurts = new HashMap<>();

	private HelpRequests(CivWorldState state, MilitaryCatalog catalog, Battle battle, int side, long tick) {
		this.state = state;
		this.catalog = catalog;
		this.battle = battle;
		this.side = side;
		this.tick = tick;
		this.friends = squads(state, battle, side);
		List<Squad> others = squads(state, battle, 1 - side);
		this.enemies = others.stream().filter(HelpRequests::isAlive).toList();
		this.friendIds = ids(friends);
		this.enemyIds = ids(others);
	}

	private static Set<Integer> ids(List<Squad> squads) {
		return squads.stream().map(squad -> squad.id).collect(Collectors.toSet());
	}

	private Vec3d place(Squad squad) {
		return places.computeIfAbsent(squad.id, id -> BattlefieldView.place(squad));
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, Battle battle, long tick) {
		step(state, catalog, battle, 0, tick);
		step(state, catalog, battle, 1, tick);
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, Battle battle, int side, long tick) {
		HelpRequests requests = new HelpRequests(state, catalog, battle, side, tick);
		requests.closeTheOld();
		requests.askWhereNecessary();
		requests.assign();
		requests.work();
	}

	public static boolean ask(CivWorldState state, Battle battle, Squad squad, Target target, Vec3d place, long tick) {
		if (battle.requests.stream().anyMatch(request -> request.squadId() == squad.id)) {
			return false;
		}
		battle.requests.add(new HelpRequest(state.military.newId(), squad.id, place, target, tick, OptionalInt.empty()));
		return true;
	}

	public static void assign(CivWorldState state, MilitaryCatalog catalog, Battle battle, int side, long tick) {
		new HelpRequests(state, catalog, battle, side, tick).assign();
	}

	public static void close(CivWorldState state, Battle battle, HelpRequest request) {
		battle.requests.remove(request);
		request.answeredBy().ifPresent(helper -> release(state, request, helper));
	}

	public static Optional<HelpRequest> answeredBy(Battle battle, int helperId) {
		return battle.requests.stream()
			.filter(request -> request.answeredBy().isPresent() && request.answeredBy().getAsInt() == helperId).findFirst();
	}

	public static Optional<HelpRequest> answeredBy(CivWorldState state, Craft craft) {
		if (state.military.battles.stream().allMatch(battle -> battle.requests.isEmpty())) {
			return Optional.empty();
		}
		int helper = Armies.squads(state).filter(squad -> squad.crafts.contains(craft.id)).findFirst()
			.map(squad -> squad.id).orElse(craft.id);
		return state.military.battles.stream().flatMap(battle -> answeredBy(battle, helper).stream()).findFirst();
	}

	public static Optional<Battle> battleNear(CivWorldState state, int kingdomId, Vec3d place, double distance) {
		return state.military.battles.stream()
			.filter(battle -> battle.place.subtract(place).horizontalLength() <= distance)
			.filter(battle -> Helpers.isOn(state, battle, 0, kingdomId) || Helpers.isOn(state, battle, 1, kingdomId))
			.min(Comparator.comparingDouble((Battle battle) -> battle.place.subtract(place).horizontalLength())
				.thenComparingInt(battle -> battle.id));
	}

	public record Targets(List<Placed> squads) {
		public record Placed(Squad squad, Target kind, Vec3d place) {
			private double away(HelpRequest request) {
				return place.subtract(request.place()).horizontalLength();
			}
		}

		public static Targets of(MilitaryCatalog catalog, List<Squad> enemies) {
			return new Targets(enemies.stream().filter(HelpRequests::isAlive)
				.map(enemy -> new Placed(enemy, HelpRequests.kind(catalog, enemy), BattlefieldView.place(enemy))).toList());
		}

		public Optional<Squad> nearest(HelpRequest request) {
			return squads.stream().filter(enemy -> enemy.kind == request.target()).min(Comparator.comparingDouble((Placed enemy) -> enemy.away(request))
				.thenComparingInt(enemy -> enemy.squad.id)).map(Placed::squad);
		}
	}

	private static List<Squad> squads(CivWorldState state, Battle battle, int side) {
		return battle.sides.get(side).armyIds().stream().flatMap(id -> Armies.byId(state, id).stream())
			.flatMap(army -> army.squads.stream()).toList();
	}

	private static boolean isAlive(Squad squad) {
		return !squad.members.isEmpty() && !squad.broken();
	}

	private Stream<HelpRequest> own() {
		return List.copyOf(battle.requests).stream()
			.filter(request -> friendIds.contains(request.squadId()));
	}

	private void closeTheOld() {
		if (battle.requests.isEmpty()) {
			return;
		}
		boolean friendsAreNear = friendsAreNear();
		Helpers helpers = new Helpers(state, catalog, battle, side, friendsAreNear);
		List.copyOf(battle.requests).stream().filter(request -> sideIsGone(request.squadId()))
			.forEach(request -> close(state, battle, request));
		own().forEach(request -> {
			boolean inTheFire = friendsAreNear && request.target() == Target.SOLDIERS;
			if (tick - request.tick() >= LASTS || inTheFire || !asks(request) || targetIsGone(request)
					|| !friendsAreNear && hasAGreaterDanger(request)) {
				close(state, battle, request);
			} else if (request.answeredBy().isPresent() && !helpers.canContinue(request.answeredBy().getAsInt())) {
				replace(request, request.open());
			}
		});
	}

	private boolean sideIsGone(int squadId) {
		return !friendIds.contains(squadId) && !enemyIds.contains(squadId);
	}

	private boolean asks(HelpRequest request) {
		return friends.stream().anyMatch(squad -> squad.id == request.squadId() && isAlive(squad));
	}

	private boolean hasAGreaterDanger(HelpRequest request) {
		return request.target().isACraft() && friends.stream()
			.filter(squad -> squad.id == request.squadId() && isPinned(squad)).findFirst()
			.flatMap(squad -> enemies.stream().min(nearestTo(squad)))
			.filter(enemy -> kind(enemy) == Target.SOLDIERS).isPresent();
	}

	private boolean isPinned(Squad squad) {
		return Suppression.of(squad, tick) >= Suppression.LOOKS_FOR_COVER;
	}

	private boolean targetIsGone(HelpRequest request) {
		if (request.target().isBuilt()) {
			return Breach.at(state, side(), request.place()).isEmpty();
		}
		return enemies.stream().noneMatch(enemy -> request.target() == kind(enemy));
	}

	private int side() {
		return Armies.byId(state, battle.sides.get(side).armyIds().getFirst()).map(army -> army.kingdomId).orElse(0);
	}

	private Target kind(Squad enemy) {
		return kind(catalog, enemy);
	}

	private static Target kind(MilitaryCatalog catalog, Squad enemy) {
		if (enemy.crafts.isEmpty()) {
			return Target.SOLDIERS;
		}
		return catalog.unit(enemy.unitId).map(UnitType::domain).map(domain -> switch (domain) {
			case LAND -> Target.CRAFT;
			case AIR -> Target.AIRCRAFT;
			case SEA -> Target.SHIP;
		}).orElse(Target.SOLDIERS);
	}

	private void askWhereNecessary() {
		if (enemies.isEmpty()) {
			return;
		}
		boolean friendsAreNear = friendsAreNear();
		List<Squad> crafts = enemies.stream().filter(enemy -> !enemy.crafts.isEmpty()).toList();
		Set<Integer> busy = new HashSet<>();
		battle.requests.forEach(request -> {
			busy.add(request.squadId());
			request.answeredBy().ifPresent(busy::add);
		});
		for (Squad squad : friends) {
			if (busy.contains(squad.id) || !isAlive(squad) || squad.inactive
					|| squad.order.type().equals(Order.RETREAT)) {
				continue;
			}
			Optional<Squad> enemy = need(squad, crafts);
			enemy.filter(found -> !friendsAreNear || kind(found) != Target.SOLDIERS).ifPresent(found ->
				ask(state, battle, squad, kind(found), place(found), tick));
			if (enemy.isEmpty() && squad.report.equals(SquadReport.cannot(SquadMind.NO_WAY))) {
				Breach.at(state, side(), place(squad)).ifPresent(breach ->
					ask(state, battle, squad, Target.OBSTACLE, breach.place(), tick));
			}
		}
	}

	private boolean isNotAnswered(Squad enemy) {
		Target kind = kind(enemy);
		return own().filter(request -> request.target() == kind).count()
			< enemies.stream().filter(other -> kind(other) == kind).count();
	}

	private Optional<Squad> need(Squad squad, List<Squad> crafts) {
		if (isPinned(squad)) {
			return enemies.stream().min(nearestTo(squad));
		}
		return crafts.stream().filter(enemy -> !canHurt(squad, enemy) && isNotAnswered(enemy)).min(nearestTo(squad));
	}

	private Comparator<Squad> nearestTo(Squad squad) {
		Vec3d place = place(squad);
		return Comparator.comparingDouble((Squad enemy) -> place(enemy).subtract(place).horizontalLength())
			.thenComparingInt(enemy -> enemy.id);
	}

	private boolean canHurt(Squad squad, Squad enemy) {
		return canHurt(squad.unitId, enemy);
	}

	private boolean canHurt(String unitId, Squad enemy) {
		return hurts.computeIfAbsent(List.of(unitId, enemy.unitId), units -> hasTheDamage(unitId, enemy));
	}

	private boolean hasTheDamage(String unitId, Squad enemy) {
		double damage = catalog.unit(unitId).stream().flatMap(type -> type.weapons().stream())
			.flatMap(id -> catalog.weapon(id).stream()).mapToDouble(weapon -> weapon.damage()).max().orElse(0);
		return catalog.unit(enemy.unitId).stream().flatMap(type -> type.parts().values().stream())
			.anyMatch(part -> damage > part.thresholdOn(CraftParts.FRONT));
	}

	private void assign() {
		List<HelpRequest> open = own().filter(HelpRequest::isOpen)
			.sorted(Comparator.comparingLong(HelpRequest::tick).thenComparingInt(HelpRequest::id)).toList();
		if (open.isEmpty()) {
			return;
		}
		Helpers helpers = new Helpers(state, catalog, battle, side, friendsAreNear()).findTheFree();
		Targets targets = Targets.of(catalog, enemies);
		for (HelpRequest request : open) {
			Optional<Squad> craft = targets.nearest(request).filter(enemy -> request.target().isACraft());
			helpers.takeNearest(request, helper -> craft.isEmpty() || canHurt(helper.id(), craft.get())).ifPresent(helper -> {
				replace(request, request.answered(helper));
				Armies.squad(state, helper).filter(squad -> walks(squad, request)).ifPresent(squad -> send(squad, request));
			});
		}
	}

	private static boolean walks(Squad squad, HelpRequest request) {
		return squad.crafts.isEmpty() || request.target() == Target.OBSTACLE;
	}

	private void send(Squad squad, HelpRequest request) {
		int kingdom = Armies.ofSquad(state, squad.id).orElseThrow().kingdomId;
		squad.order = new Order(Order.ATTACK, new OrderTarget.Place(request.place()), Formations.LINE,
			Order.Limits.NORMAL, Order.Giver.king(kingdom), tick);
	}

	private static void release(CivWorldState state, HelpRequest request, int helper) {
		Armies.squad(state, helper).filter(squad -> walks(squad, request) && isAlive(squad)
				&& squad.order.giver().player().isEmpty())
			.ifPresent(squad -> squad.order = new Order(Order.HOLD, new OrderTarget.Place(BattlefieldView.place(squad)),
				squad.order.formation(), squad.order.limits(), squad.order.giver(), squad.order.tick()));
	}

	private void work() {
		if (battle.near) {
			return;
		}
		own().filter(request -> request.target().isBuilt() && request.answeredBy().isPresent()).forEach(request ->
			Armies.squad(state, request.answeredBy().getAsInt()).ifPresent(squad ->
				Breach.at(state, side(), request.place()).ifPresent(breach ->
					breach.work(state, catalog, squad, tick))));
	}

	private void replace(HelpRequest old, HelpRequest now) {
		battle.requests.set(battle.requests.indexOf(old), now);
	}

	private boolean friendsAreNear() {
		if (!battle.near) {
			return battle.gap <= 0;
		}
		return friends.stream().filter(squad -> isAlive(squad) && squad.crafts.isEmpty())
			.flatMap(squad -> squad.members.stream())
			.anyMatch(friend -> enemies.stream().anyMatch(enemy -> Battles.middle(enemy.members)
				.filter(place -> place.subtract(friend.position).horizontalLength() <= FRIENDS_AWAY).isPresent()));
	}
}
