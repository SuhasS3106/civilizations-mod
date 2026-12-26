package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.BodySides;
import io.github.suhass3106.civilizations.military.FightGroup;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.military.PathBudget;
import io.github.suhass3106.civilizations.military.SoldierDriver;
import io.github.suhass3106.civilizations.military.SoldierDriver.Post;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.OrderTargets;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.type.Loadout;
import io.github.suhass3106.civilizations.sim.military.type.OrderKind;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.pathfinder.Path;

public final class Bands {
	private static final int INTERVAL = 10;
	private static final double BATTLE_SIGHT = 64;
	private static final double ARMY_SIGHT = 32;
	private static final double BLOCK_DISTANCE = 128;
	private static final double[] RETREATS = {32, 24, 16, 8};
	private static final int RETREAT_CHECK_TICKS = 200;
	private static final int RETREAT_ACCURACY = 2;
	private static final double LONGEST_CHECK = 40;
	private static final double FOLLOW_CRAFT_DISTANCE = 6;
	private static final Set<OrderKind> ADVANCING = Set.of(OrderKind.FIGHT, OrderKind.GO);

	private record Key(int battleId, int number) {
		private int turn() {
			return battleId * 5 + number * 3;
		}
	}

	private static final class Band {
		private final FightGroup group = new FightGroup();
		private final List<Squad> squads = new ArrayList<>();
		private final Set<SoldierId> enemies = new HashSet<>();
		private Optional<Battle> battle = Optional.empty();
		private Vec3d retreat;
		private long retreatCheckedAt;
		private boolean retreatIsChosen;
		private int kingdomId;
	}

	private final Map<Key, Band> bands = new HashMap<>();
	private final Map<SoldierId, Post> posts = new HashMap<>();
	private final PathBudget budget = new PathBudget();

	Optional<Post> post(SoldierId id) {
		return Optional.ofNullable(posts.get(id));
	}

	public Optional<FightGroup> group(SoldierId id) {
		return post(id).map(Post::group);
	}

	void clear() {
		bands.clear();
		posts.clear();
	}

	void tick(CivServer civ, ServerLevel level, long now, SoldierBodies bodies) {
		LevelGround ground = new LevelGround(level);
		if (now % INTERVAL == 0 || posts.isEmpty()) {
			arrange(civ.state(), ground, bodies, now);
		}
		bands.forEach((key, band) -> {
			long turn = now + key.turn();
			if (Math.floorMod(turn, INTERVAL) == 0) {
				band.group.look(level, bodiesOf(band, bodies),
					band.squads.stream().mapToDouble(squad -> sight(band, squad)).max().orElse(ARMY_SIGHT),
					entity -> isHostile(civ.state(), band, entity), now);
				band.group.keepOnly(band.squads, now);
			}
			for (int i = 0; i < band.squads.size(); i++) {
				Squad squad = band.squads.get(i);
				if (Math.floorMod(turn + i + 1, INTERVAL) == 0 || band.group.plan(squad).isEmpty()) {
					band.group.useNetworks(SquadMind.useNetworks(civ.state()));
					band.group.plan(squad, withoutBody(squad, bodies), ground, band.retreat,
						goal(civ.state(), level, band, squad), now);
				}
			}
		});
	}

	private static Set<SoldierId> withoutBody(Squad squad, SoldierBodies bodies) {
		Set<SoldierId> without = new HashSet<>();
		for (Soldier soldier : squad.members) {
			if (bodies.body(soldier.id).isEmpty()) {
				without.add(soldier.id);
			}
		}
		return without;
	}

	private static List<SoldierBody> bodiesOf(Band band, SoldierBodies bodies) {
		return band.squads.stream().flatMap(squad -> squad.members.stream())
			.flatMap(soldier -> bodies.body(soldier.id).stream()).toList();
	}

	private static Optional<Vec3d> goal(CivWorldState state, ServerLevel level, Band band, Squad squad) {
		Optional<Vec3d> craftGoal = steeredCraft(state, squad);
		if (craftGoal.isPresent()) {
			squad.order = Order.of(Order.MOVE, new OrderTarget.Place(craftGoal.get()), squad.order.giver(),
				state.lastTick);
			return craftGoal;
		}
		Optional<Vec3d> targetGoal = OrderTargets.position(state, squad.order.target(),
			ref -> Optional.ofNullable(level.getServer().getPlayerList().getPlayer(ref.id()))
				.map(player -> LevelGround.vector(player.position())));
		if (targetGoal.isPresent()) {
			return targetGoal;
		}
		return band.battle.filter(battle -> CivilizationsMod.MILITARY.catalog().orderKind(squad.order.type())
			.filter(ADVANCING::contains).isPresent()).map(battle -> battle.place);
	}

	private static Optional<Vec3d> steeredCraft(CivWorldState state, Squad squad) {
		if (squad.crafts.isEmpty()) {
			return Optional.empty();
		}
		Optional<Vec3d> centre = Battles.middle(squad.members);
		if (centre.isEmpty()) {
			return Optional.empty();
		}
		for (int craftId : squad.crafts) {
			Optional<Craft> craft = Crew.craft(state, craftId);
			if (craft.isPresent()
					&& craft.get().motion.position().subtract(centre.get()).horizontalLength() > FOLLOW_CRAFT_DISTANCE) {
				return Optional.of(craft.get().motion.position());
			}
		}
		return Optional.empty();
	}

	private void arrange(CivWorldState state, LevelGround ground, SoldierBodies bodies, long now) {
		Set<Key> used = new HashSet<>();
		posts.clear();
		Set<Integer> fighting = new HashSet<>();
		for (Battle battle : state.military.battles) {
			for (int side = 0; side < 2; side++) {
				Set<Integer> armies = Set.copyOf(battle.sides.get(side).armyIds());
				fighting.addAll(armies);
				List<Army> own = state.military.armies.stream().filter(army -> armies.contains(army.id)).toList();
				if (battle.near && !own.isEmpty()) {
					Key key = new Key(battle.id, side);
					used.add(key);
					Band band = fill(key, own, Optional.of(battle), ground, bodies, now);
					band.enemies.clear();
					Battles.soldiers(state, battle, 1 - side).forEach(enemy -> band.enemies.add(enemy.id));
				}
			}
		}
		for (Army army : state.military.armies) {
			if (!army.garrison && !fighting.contains(army.id) && hasBodies(army, bodies)) {
				Key key = new Key(0, army.id);
				used.add(key);
				fill(key, List.of(army), Optional.empty(), ground, bodies, now);
			}
		}
		bands.keySet().retainAll(used);
	}

	private static boolean hasBodies(Army army, SoldierBodies bodies) {
		return army.squads.stream().flatMap(squad -> squad.members.stream())
			.anyMatch(soldier -> bodies.body(soldier.id).isPresent());
	}

	private Band fill(Key key, List<Army> armies, Optional<Battle> battle, LevelGround ground, SoldierBodies bodies,
			long now) {
		Band band = bands.computeIfAbsent(key, id -> new Band());
		band.battle = battle;
		band.kingdomId = armies.getFirst().kingdomId;
		band.squads.clear();
		armies.forEach(army -> band.squads.addAll(army.squads));
		if (!band.retreatIsChosen || now - band.retreatCheckedAt >= RETREAT_CHECK_TICKS) {
			chooseRetreat(band, ground, bodies, now);
		}
		Map<String, Loadout> loadouts = new HashMap<>();
		for (Squad squad : band.squads) {
			double sight = sight(band, squad);
			for (Soldier soldier : squad.members) {
				if (bodies.body(soldier.id).isPresent()) {
					Loadout loadout = loadouts.computeIfAbsent(soldier.unitId,
						id -> Loadout.of(CivilizationsMod.MILITARY.catalog(), id));
					posts.put(soldier.id, new Post(band.group, squad, soldier, budget, ground, sight, loadout));
				}
			}
		}
		return band;
	}

	private static double sight(Band band, Squad squad) {
		return (band.battle.isPresent() ? BATTLE_SIGHT : ARMY_SIGHT)
			* CivilizationsMod.MILITARY.catalog().unit(squad.unitId).map(UnitType::sightFactor).orElse(1.0);
	}

	private static void chooseRetreat(Band band, LevelGround ground, SoldierBodies bodies, long now) {
		Optional<SoldierBody> walker = band.squads.stream().flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state != SoldierState.TRAPPED)
			.flatMap(soldier -> bodies.body(soldier.id).stream()).filter(SoldierDriver::canSearch).findFirst()
			.or(() -> bodiesOf(band, bodies).stream().filter(SoldierDriver::canSearch).findFirst());
		if (walker.isEmpty()) {
			band.retreat = band.retreat == null ? middle(band) : band.retreat;
			return;
		}
		if (!band.retreatIsChosen || !canWalkTo(walker.get(), band.retreat)) {
			band.retreat = retreat(band, ground, walker.get());
			band.retreatIsChosen = true;
		}
		band.retreatCheckedAt = now;
	}

	private static Vec3d middle(Band band) {
		return Battles.middle(band.squads.stream().flatMap(squad -> squad.members.stream()).toList())
			.orElse(Vec3d.ZERO);
	}

	private static boolean canWalkTo(SoldierBody body, Vec3d place) {
		if (LevelGround.vector(body.position()).subtract(place).horizontalLength() > LONGEST_CHECK) {
			return true;
		}
		Path path = body.getNavigation().createPath(LevelGround.block(place), RETREAT_ACCURACY);
		return path != null && path.canReach();
	}

	private static Vec3d retreat(Band band, LevelGround ground, SoldierBody walker) {
		Vec3d start = LevelGround.vector(walker.position());
		if (band.battle.isEmpty()) {
			return start;
		}
		Vec3d way = start.subtract(band.battle.get().place);
		Vec3d away = new Vec3d(way.x(), 0, way.z()).normalize();
		for (double distance : RETREATS) {
			Vec3d wanted = start.add(away.scale(distance));
			Vec3d place = new Vec3d(wanted.x(), ground.height(wanted), wanted.z());
			if (ground.canStand(place) && canWalkTo(walker, place)) {
				return place;
			}
		}
		return start;
	}

	private static boolean isHostile(CivWorldState state, Band band, LivingEntity entity) {
		if (!entity.isAlive()) {
			return false;
		}
		if (entity instanceof SoldierBody body && body.soldierId().filter(band.enemies::contains).isPresent()
				|| entity instanceof Mob && entity instanceof Enemy) {
			return true;
		}
		if (entity instanceof ServerPlayer player) {
			return !player.isCreative() && !player.isSpectator()
				&& Roles.kingdomOf(state, new PlayerRef(player.getUUID()))
					.filter(kingdom -> Sides.relation(state, band.kingdomId, kingdom.id) == Relation.ENEMY).isPresent();
		}
		return BodySides.isEnemySoldierOf(state, band.kingdomId, entity);
	}

	public void blockChanged(BlockPos pos, long tick) {
		for (Band band : bands.values()) {
			if (new Vec3d(pos.getX(), pos.getY(), pos.getZ()).subtract(band.retreat).horizontalLength() <= BLOCK_DISTANCE) {
				band.group.blockChanged(pos, tick);
			}
		}
	}
}
