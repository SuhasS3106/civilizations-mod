package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.brain.Brains;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class SquadMind {
	public static final String NO_WAY = "no_way_to_enemy";
	public static final double LEASH = 24;
	public static final double WOUNDED_BELOW = 0.3;
	public static final int HALF_TICKS = 60;
	private static final int SEARCHERS = 2;
	private static final double SEARCHED = 3;
	private static final double AT_POST = 3;
	private static final double CLOSE_STEP = 1;
	private static final double IN_COVER = 1.5;
	private static final double CALM = 0.5;
	private static final double SAME_YAW = 45;
	private static final double SUPPORT_DISTANCE = 6;
	private static final double SUPPORT_ANGLE = 25;

	private record Layout(String formation, int count, Vec3d point, double yaw) {
		private boolean fits(Layout other) {
			double turn = Math.abs(Math.IEEEremainder(yaw - other.yaw, 360));
			return formation.equals(other.formation) && count == other.count && point.equals(other.point)
				&& turn < SAME_YAW;
		}
	}

	private final EnemyClaims claims;
	private final PatrolRound patrol = new PatrolRound();
	private final Map<SoldierId, FailedGoals<Integer>> failures = new HashMap<>();
	private final Map<SoldierId, Vec3d> formationPlaces = new HashMap<>();
	private Set<SoldierId> offDuty = Set.of();
	private Layout layout;
	private Vec3d retreat;
	private Optional<Vec3d> goal = Optional.empty();
	private final Volley volley = new Volley();
	private final Map<SoldierId, Vec3d> covers = new HashMap<>();
	private long coverSearched = Long.MIN_VALUE / 2;
	private boolean useNetworks;
	private Senses lastSenses = Senses.NONE;

	public SquadMind(EnemyClaims claims, Vec3d retreat) {
		this.claims = claims;
		this.retreat = retreat;
	}

	public static Optional<Vec3d> resolveTarget(CivWorldState state, OrderTarget target, PlayerPlaces players,
			Optional<Vec3d> lastKnown) {
		Optional<Vec3d> live = switch (target) {
			case OrderTarget.Place place -> Optional.of(place.position());
			case OrderTarget.Area area -> Optional.of(area.centre());
			case OrderTarget.SquadTarget sq -> Armies.squad(state, sq.squadId())
				.flatMap(squad -> Battles.middle(squad.members));
			case OrderTarget.CraftTarget cr -> Crew.craft(state, cr.craftId()).map(c -> c.motion.position());
			case OrderTarget.Settlement st -> Villages.byId(state, st.villageId())
				.map(v -> new Vec3d(v.centre.x(), v.centre.y(), v.centre.z()));
			case OrderTarget.Structure str -> Villages.byId(state, str.villageId())
				.flatMap(v -> v.buildings.stream().filter(b -> b.id() == str.buildingId()).findFirst())
				.map(Building::origin)
				.map(o -> new Vec3d(o.x(), o.y(), o.z()));
			case OrderTarget.Route route -> route.points().isEmpty() ? Optional.empty() : Optional.of(route.points().getLast());
			case OrderTarget.PlayerTarget pt -> players.of(pt.player());
		};
		return live.or(() -> lastKnown);
	}

	public void retreatTo(Vec3d place) {
		retreat = place;
	}

	public void goal(Optional<Vec3d> place) {
		goal = place;
	}

	public void useNetworks(boolean networks) {
		useNetworks = networks;
	}

	public boolean usesNetworks() {
		return useNetworks;
	}

	public static boolean useNetworks(CivWorldState state) {
		return "networks".equals(PlaytestSwitch.SOLDIER_BRAIN.value(state));
	}

	public Senses lastSenses() {
		return lastSenses;
	}

	public void offDuty(Set<SoldierId> soldiers) {
		offDuty = Set.copyOf(soldiers);
		offDuty.forEach(claims::release);
	}

	private List<Soldier> onDuty(Squad squad) {
		return squad.members.stream().filter(soldier -> !offDuty.contains(soldier.id)).toList();
	}

	public EnemyClaims claims() {
		return claims;
	}

	public Volley volley() {
		return volley;
	}

	public PatrolRound patrol() {
		return patrol;
	}

	public void cannotReach(Soldier soldier, Enemy enemy, long tick) {
		failures.computeIfAbsent(soldier.id, id -> new FailedGoals<>())
			.fail(enemy.id(), soldier.position, enemy.place(), tick);
		claims.release(soldier.id);
	}

	public void blockChanged(Vec3d block) {
		failures.values().forEach(failed -> failed.blockChanged(block));
		patrol.blockChanged(block);
	}

	public boolean mayTry(Soldier soldier, Enemy enemy, long tick) {
		FailedGoals<Integer> failed = failures.get(soldier.id);
		return failed == null || failed.mayTry(enemy.id(), enemy.place(), enemy.kind().flies(), tick);
	}

	public SquadPlan plan(Squad squad, KnownEnemies enemies, SquadGround ground, long tick) {
		enemies.forgetOld(tick);
		List<Enemy> inSight = enemies.inSight(tick);
		settleLosses(squad, inSight.size());
		forgetTheDead(squad);
		if (squad.members.isEmpty()) {
			return SquadPlan.nothing(squad.order, retreat);
		}
		if (inSight.isEmpty()) {
			squad.morale = Math.min(Squad.FULL_MORALE, squad.morale + CALM);
		}
		Morale.State morale = Morale.state(squad.morale);
		if (morale != Morale.State.STEADY || squad.order.type().equals(Order.RETREAT)) {
			return fallBack(squad, inSight, morale, tick);
		}
		claims.assign(onDuty(squad), inSight, (soldier, enemy) -> permitted(squad, soldier, enemy, tick));
		boolean closed = allClosed(squad, inSight, tick);
		Map<SoldierId, Vec3d> places = places(squad, inSight, closed, ground, tick);
		boolean underFire = Suppression.of(squad, tick) >= Suppression.LOOKS_FOR_COVER;
		Senses sensed = senses(squad, inSight, ground, tick);
		lastSenses = sensed;
		Brains.Choice brainChoice = !useNetworks || inSight.isEmpty() ? Brains.Choice.HOLD
			: Brains.choose(Brains.level(squad), sensed);
		if (closed || underFire || brainChoice == Brains.Choice.TAKE_COVER) {
			takeCover(squad, enemies, ground, places, tick);
		} else {
			covers.clear();
		}
		search(squad, enemies, places, tick);
		relieveTheWounded(squad, places);
		if (underFire) {
			stayDown(squad, enemies, places, tick);
		}
		squad.report = report(squad, places, closed);
		return new SquadPlan(squad.order, places, claimsOf(squad), retreat, Set.of(), morale);
	}

	private static void settleLosses(Squad squad, int enemies) {
		boolean holds = squad.order.type().equals(Order.HOLD);
		Losses.settle(squad, holds, (double) enemies / Math.max(1, squad.members.size()));
		if (squad.leader == null || squad.member(squad.leader).isEmpty()) {
			squad.leader = squad.members.isEmpty() ? null : squad.members.getFirst().id;
		}
	}

	private void forgetTheDead(Squad squad) {
		Set<SoldierId> gone = new HashSet<>(failures.keySet());
		gone.addAll(formationPlaces.keySet());
		squad.members.forEach(member -> gone.remove(member.id));
		gone.forEach(id -> {
			failures.remove(id);
			formationPlaces.remove(id);
			claims.release(id);
		});
	}

	private SquadPlan fallBack(Squad squad, List<Enemy> inSight, Morale.State morale, long tick) {
		long half = Math.floorMod(Math.floorDiv(tick, HALF_TICKS), 2);
		boolean together = morale == Morale.State.BROKEN || inSight.isEmpty();
		Set<SoldierId> back = new HashSet<>();
		List<Soldier> holding = new ArrayList<>();
		for (int i = 0; i < squad.members.size(); i++) {
			Soldier soldier = squad.members.get(i);
			if (soldier.position.subtract(retreat).horizontalLength() > AT_POST && (together || i % 2 == half)) {
				back.add(soldier.id);
				claims.release(soldier.id);
			} else {
				holding.add(soldier);
			}
		}
		claims.assign(holding, inSight, (soldier, enemy) -> isNear(soldier, enemy) && mayTry(soldier, enemy, tick));
		squad.report = new SquadReport(back.isEmpty() ? SquadReport.State.DONE : SquadReport.State.RETREATING, "");
		return new SquadPlan(squad.order, Map.of(), claimsOf(squad), retreat, back, morale);
	}

	private boolean permitted(Squad squad, Soldier soldier, Enemy enemy, long tick) {
		if (enemy.kind().explodes() && !soldier.combat.shoots() || !mayTry(soldier, enemy, tick)) {
			return false;
		}
		if (squad.strict && !squad.order.type().equals(Order.ATTACK)) {
			return isNear(soldier, enemy);
		}
		return post(squad.order).or(() -> goal).map(post -> !squad.order.type().equals(Order.HOLD)
			|| enemy.place().subtract(post).length() <= Math.max(LEASH, soldier.combat.reach())).orElse(true);
	}

	private static boolean isNear(Soldier soldier, Enemy enemy) {
		return enemy.place().subtract(soldier.position).length() <= soldier.combat.reach() + CLOSE_STEP;
	}

	private static Optional<Vec3d> post(Order order) {
		return switch (order.target()) {
			case OrderTarget.Place place -> Optional.of(place.position());
			case OrderTarget.Area area -> Optional.of(area.centre());
			default -> Optional.empty();
		};
	}

	private Map<SoldierId, Vec3d> places(Squad squad, List<Enemy> inSight, boolean closed, SquadGround ground,
			long tick) {
		if (squad.order.target() instanceof OrderTarget.Route route && squad.order.type().equals(Order.PATROL)) {
			Map<SoldierId, Vec3d> places = patrol.places(onDuty(squad), route.points(), tick);
			if (!inSight.isEmpty() && !closed) {
				support(squad, inSight, ground, places);
			}
			return places;
		}
		return post(squad.order).or(() -> goal).map(post -> formation(squad, post, inSight, ground))
			.orElseGet(HashMap::new);
	}

	private void support(Squad squad, List<Enemy> inSight, SquadGround ground, Map<SoldierId, Vec3d> places) {
		int turn = 0;
		for (Soldier soldier : onDuty(squad)) {
			Enemy enemy = nearestTo(soldier.position, inSight).orElseThrow();
			Vec3d away = soldier.position.subtract(enemy.place());
			if (claims.of(soldier.id).isPresent() || away.length() > LEASH) {
				continue;
			}
			turn++;
			places.put(soldier.id, soldier.position);
			if (away.horizontalLength() > SUPPORT_DISTANCE) {
				double angle = Math.toRadians(SUPPORT_ANGLE * (turn / 2) * (turn % 2 == 0 ? 1 : -1));
				Vec3d way = new Vec3d(away.x() * Math.cos(angle) - away.z() * Math.sin(angle), 0,
					away.x() * Math.sin(angle) + away.z() * Math.cos(angle)).normalize().scale(SUPPORT_DISTANCE);
				Vec3d place = new Vec3d(enemy.place().x() + way.x(), soldier.position.y(), enemy.place().z() + way.z());
				if (ground.canStand(place)) {
					places.put(soldier.id, place);
				}
			}
		}
	}

	private Map<SoldierId, Vec3d> formation(Squad squad, Vec3d post, List<Enemy> inSight, SquadGround ground) {
		double yaw = nearestTo(post, inSight).map(enemy -> Formations.yaw(post, enemy.place()))
			.orElse(layout != null && layout.point.equals(post) ? layout.yaw : 0.0);
		String name = ground.narrow(post) ? Formations.ARC : openFormation(squad, inSight);
		Layout wanted = new Layout(name, squad.members.size(), post, yaw);
		if (layout == null || !layout.fits(wanted) || !formationPlaces.keySet().equals(ids(squad))) {
			layout = wanted;
			formationPlaces.clear();
			divide(squad, Formations.places(name, squad.members.size(), post, yaw, ground));
		}
		return new HashMap<>(formationPlaces);
	}

	private static String openFormation(Squad squad, List<Enemy> inSight) {
		if (Formations.isKnown(squad.order.formation())) {
			return squad.order.formation();
		}
		return inSight.stream().anyMatch(enemy -> enemy.kind().hasAGun()) ? Formations.LOOSE : squad.formation;
	}

	private static Set<SoldierId> ids(Squad squad) {
		Set<SoldierId> ids = new HashSet<>();
		squad.members.forEach(member -> ids.add(member.id));
		return ids;
	}

	private void divide(Squad squad, List<Vec3d> places) {
		List<Soldier> free = new ArrayList<>(squad.members);
		free.sort(Comparator.comparing((Soldier soldier) -> soldier.combat.shoots()));
		int close = (int) free.stream().filter(soldier -> !soldier.combat.shoots()).count();
		for (int i = 0; i < places.size(); i++) {
			Vec3d place = places.get(i);
			boolean front = i < close;
			Soldier nearest = free.stream()
				.filter(soldier -> soldier.combat.shoots() != front)
				.min(Comparator.comparingDouble(soldier -> soldier.position.subtract(place).length()))
				.orElseThrow();
			formationPlaces.put(nearest.id, place);
			free.remove(nearest);
		}
	}

	private static Optional<Enemy> nearestTo(Vec3d point, Collection<Enemy> enemies) {
		return enemies.stream().min(Comparator.comparingDouble(enemy -> enemy.place().subtract(point).length()));
	}

	private void search(Squad squad, KnownEnemies enemies, Map<SoldierId, Vec3d> places, long tick) {
		for (Enemy lost : enemies.lost(tick)) {
			List<Soldier> nearest = onDuty(squad).stream()
				.filter(soldier -> claims.of(soldier.id).isEmpty() && mayTry(soldier, lost, tick))
				.filter(soldier -> !squad.strict && permitted(squad, soldier, lost, tick))
				.sorted(Comparator.comparingDouble(soldier -> soldier.position.subtract(lost.place()).length()))
				.limit(SEARCHERS)
				.toList();
			if (nearest.stream().anyMatch(s -> s.position.subtract(lost.place()).length() <= SEARCHED)) {
				enemies.forget(lost.id());
				continue;
			}
			squad.members.forEach(soldier -> places.putIfAbsent(soldier.id, soldier.position));
			nearest.forEach(soldier -> places.put(soldier.id, lost.place()));
		}
	}

	private void relieveTheWounded(Squad squad, Map<SoldierId, Vec3d> places) {
		for (Soldier wounded : squad.members) {
			if (wounded.healthPart >= WOUNDED_BELOW || claims.of(wounded.id).isEmpty()) {
				continue;
			}
			onDuty(squad).stream()
				.filter(friend -> friend.healthPart >= WOUNDED_BELOW && claims.of(friend.id).isEmpty())
				.filter(friend -> friend.combat.shoots() == wounded.combat.shoots())
				.min(Comparator.comparingDouble(friend -> friend.position.subtract(wounded.position).length()))
				.ifPresent(friend -> {
					claims.give(wounded.id, friend.id);
					Vec3d behind = places.getOrDefault(friend.id, friend.position);
					Vec3d front = places.getOrDefault(wounded.id, wounded.position);
					places.put(wounded.id, behind);
					places.put(friend.id, front);
				});
		}
	}

	private boolean allClosed(Squad squad, List<Enemy> inSight, long tick) {
		return !inSight.isEmpty() && onDuty(squad).stream().allMatch(soldier -> claims.of(soldier.id).isEmpty()
			&& inSight.stream().noneMatch(enemy -> mayTry(soldier, enemy, tick)));
	}

	private void takeCover(Squad squad, KnownEnemies enemies, SquadGround ground, Map<SoldierId, Vec3d> places,
			long tick) {
		List<Soldier> soldiers = onDuty(squad);
		if (soldiers.isEmpty()) {
			return;
		}
		if (tick - coverSearched >= Cover.WAIT_TICKS || tick < coverSearched) {
			coverSearched = tick;
			covers.clear();
			Vec3d middle = middle(soldiers);
			nearestTo(middle, enemies.all().stream().filter(enemy -> enemy.kind().shoots()).toList())
				.ifPresent(enemy -> share(soldiers, Cover.search(ground, middle, enemy.place(), Cover.RADIUS)));
		}
		soldiers.stream().filter(soldier -> covers.containsKey(soldier.id))
			.forEach(soldier -> places.put(soldier.id, covers.get(soldier.id)));
	}

	private void share(List<Soldier> soldiers, List<Vec3d> found) {
		List<Vec3d> free = new ArrayList<>(found);
		for (Soldier soldier : soldiers) {
			free.stream().min(Comparator.comparingDouble(place -> place.subtract(soldier.position).length()))
				.ifPresent(place -> {
					covers.put(soldier.id, place);
					free.remove(place);
				});
		}
	}

	private void stayDown(Squad squad, KnownEnemies enemies, Map<SoldierId, Vec3d> places, long tick) {
		boolean stopped = Suppression.stops(squad, tick);
		for (Soldier soldier : onDuty(squad)) {
			Vec3d cover = covers.get(soldier.id);
			boolean goesToCover = cover != null && cover.subtract(soldier.position).horizontalLength() > IN_COVER;
			boolean canFight = claims.of(soldier.id).stream().mapToObj(enemies::get).flatMap(Optional::stream)
				.anyMatch(enemy -> isNear(soldier, enemy));
			if (goesToCover || stopped && !canFight) {
				claims.release(soldier.id);
			}
			if (cover == null && stopped) {
				places.put(soldier.id, soldier.position);
			}
		}
	}

	private static Vec3d middle(List<Soldier> soldiers) {
		Vec3d sum = Vec3d.ZERO;
		for (Soldier soldier : soldiers) {
			sum = sum.add(soldier.position);
		}
		return sum.scale(1.0 / soldiers.size());
	}

	private Map<SoldierId, Integer> claimsOf(Squad squad) {
		Map<SoldierId, Integer> own = new HashMap<>();
		squad.members.forEach(member -> claims.of(member.id).ifPresent(enemy -> own.put(member.id, enemy)));
		return own;
	}

	private SquadReport report(Squad squad, Map<SoldierId, Vec3d> places, boolean closed) {
		if (closed) {
			return SquadReport.cannot(NO_WAY);
		}
		if (!claimsOf(squad).isEmpty()) {
			return new SquadReport(SquadReport.State.FIGHTING, "");
		}
		boolean moves = squad.members.stream().anyMatch(member -> places.containsKey(member.id)
			&& places.get(member.id).subtract(member.position).horizontalLength() > AT_POST);
		return moves ? new SquadReport(SquadReport.State.MOVING, "") : SquadReport.IN_POSITION;
	}

	public static Senses senses(Squad squad, List<Enemy> inSight, SquadGround ground, long tick) {
		if (squad.members.isEmpty()) {
			return Senses.NONE;
		}
		Vec3d center = middle(squad.members);
		double health = squad.members.stream().mapToDouble(s -> s.healthPart).average().orElse(0);
		double armour = squad.members.stream().mapToDouble(s -> Math.clamp(s.combat.armour() / 20.0, 0, 1)).average().orElse(0);
		double experience = squad.members.stream().mapToDouble(s -> Math.clamp(s.experience / 100.0, 0, 1)).average().orElse(0);
		double ready = squad.members.stream().mapToDouble(s -> s.attackCooldown <= 0 ? 1.0 : 0.0).average().orElse(0);
		double ammo = squad.members.stream().mapToDouble(s -> Math.clamp(s.ammunition / 32.0, 0, 1)).average().orElse(0);
		double suppression = Math.clamp(Suppression.of(squad, tick) / Suppression.FULL, 0, 1);
		double moralePart = Math.clamp(squad.morale / Squad.FULL_MORALE, 0, 1);
		Senses.Self self = new Senses.Self(health, armour, 0, moralePart, experience, ready, ammo, suppression);

		String type = squad.order.type();
		Optional<Vec3d> post = post(squad.order);
		double postDist = post.map(p -> Math.clamp(p.subtract(center).horizontalLength() / 64.0, 0, 1)).orElse(0.0);
		Vec3d postDir = post.map(p -> p.subtract(center).normalize()).orElse(Vec3d.ZERO);
		Senses.Duty duty = new Senses.Duty(
			type.equals(Order.HOLD) ? 1 : 0,
			type.equals(Order.ATTACK) ? 1 : 0,
			type.equals(Order.RETREAT) ? 1 : 0,
			squad.strict ? 1 : 0,
			postDist, postDir.z(), postDir.x());

		List<Senses.Foe> foes = inSight.stream()
			.sorted(Comparator.comparingDouble(e -> e.place().subtract(center).length()))
			.limit(Senses.FOES)
			.map(e -> {
				Vec3d delta = e.place().subtract(center);
				double dist = Math.clamp(delta.length() / 64.0, 0, 1);
				Vec3d dir = delta.length() > 1e-6 ? delta.normalize() : Vec3d.ZERO;
				double reach = e.kind().shoots() ? 1.0 : 0.25;
				return new Senses.Foe(dist, dir.z(), dir.x(), Math.clamp(e.healthPart(), 0, 1), reach,
					e.danger() > 0 ? 1.0 : 0.0);
			})
			.toList();

		double wounded = squad.members.stream().filter(s -> s.healthPart < WOUNDED_BELOW).count()
			/ (double) squad.members.size();
		double number = Math.clamp(squad.members.size() / (double) Squad.MAX_SOLDIERS, 0, 1);
		Senses.Friends friends = new Senses.Friends(0, 0, 0, wounded, number, 0);

		double coverNear = ground.narrow(center) ? 1.0 : 0.0;
		Senses.Land land = new Senses.Land(0, coverNear, 0, 0, coverNear);

		double strength = Math.clamp(squad.members.size() / (double) Math.max(1, inSight.size() + squad.members.size()), 0, 1);
		Senses.Group group = new Senses.Group(moralePart, strength, 0, 0);
		return new Senses(self, duty, foes, friends, land, group);
	}
}
