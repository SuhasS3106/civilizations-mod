package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.command.ArmyCommands;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class FleetPairsCheck {
	private static final int NEAR = Integer.getInteger("civilizations.battlePairs.near", 100);
	private static final int FAR_FOR_EACH_NEAR = 10;
	private static final int SEA_OFFSET = 500;
	private static final int SEA_HALF = 128;
	private static final int SEA_DEPTH = 8;
	private static final int AIR_HEIGHT = 16;
	private static final int GENERATED_RADIUS = 176;
	private static final int HOME_DISTANCE = 4000;
	private static final int FIRST_VILLAGE = 991_001;
	private static final long SAME_SEED = 1;
	private static final int SETTLE_TICKS = 200;
	private static final int LONGEST_BATTLE = 12_000;
	private static final int AMMUNITION = 600;
	private static final double SHIP_SPACE = 40;
	private static final double VOYAGE = 100;
	private static final double WINS = 0.15;
	private static final double HEALTH = 0.15;
	private static final double DURATION = 0.25;
	private static final double SHOTS = 0.20;

	private record Pair(String name, String unit, int count, String enemyUnit, int enemyCount, double apart) {
	}

	private static final List<Pair> PAIRS = List.of(
		new Pair("fleets.sail1v1", "civilizations:sailing_warship", 1, "civilizations:sailing_warship", 1, 60),
		new Pair("fleets.sail3v3", "civilizations:sailing_warship", 3, "civilizations:sailing_warship", 3, 60),
		new Pair("fleets.sail3v2", "civilizations:sailing_warship", 3, "civilizations:sailing_warship", 2, 60),
		new Pair("fleets.destroyer1v1", "civilizations:destroyer", 1, "civilizations:destroyer", 1, 90),
		new Pair("fleets.destroyer3v3", "civilizations:destroyer", 3, "civilizations:destroyer", 3, 90));

	private record Fleet(Army army, List<Craft> ships) {
	}

	private record Fight(Fleet first, Fleet second) {
	}

	private static final class Totals {
		private int battles;
		private int firstWins;
		private int secondWins;
		private int unfinished;
		private double firstHealth;
		private double secondHealth;
		private double ticks;
		private double ammunition;

		private double each(double sum) {
			return sum / Math.max(1, battles);
		}

		private String line(String name) {
			return String.format(Locale.ROOT,
				"%s: %d battles, wins %.2f to %.2f, health %.2f and %.2f, %.0f ticks, ammunition used %.1f, unfinished %d",
				name, battles, each(firstWins), each(secondWins), each(firstHealth), each(secondHealth), each(ticks),
				each(ammunition), unfinished);
		}
	}

	private final CheckContext context;
	private final Pair pair;
	private final Runnable done;
	private final Totals near = new Totals();
	private final Totals far = new Totals();
	private CivServer civ;
	private Kingdom kingdom;
	private Kingdom enemy;
	private Vec3d place;
	private SentBytes sent;
	private ServerPlayer player;
	private Fight fight;
	private int fightTicks;
	private long farStep;
	private int tick = -SETTLE_TICKS;
	private boolean finished;

	private FleetPairsCheck(CheckContext context, Pair pair, Runnable done) {
		this.context = context;
		this.pair = pair;
		this.done = done;
	}

	static void register() {
		PAIRS.forEach(pair -> WorldgenCheck.registerNamedBench(pair.name(), (context, done) -> {
			FleetPairsCheck check = new FleetPairsCheck(context, pair, done);
			check.setup();
			ServerTickEvents.END_SERVER_TICK.register(server -> check.afterTick());
		}));
	}

	private void setup() {
		ServerLevel level = context.level();
		SettlementSite capital = SettlementChecks.site(context, true, 0, 0);
		BlockPos surface = new BlockPos(capital.x() + SEA_OFFSET, level.getSeaLevel() - 1, capital.z());
		context.generate(surface.getX(), surface.getZ(), GENERATED_RADIUS);
		fillTheSea(level, surface);
		place = LevelGround.vector(Vec3.atBottomCenterOf(surface.above()));
		civ = CivServer.get(level.getServer());
		kingdom = TestKingdoms.npc(civ.state(), village(FIRST_VILLAGE, surface, HOME_DISTANCE));
		enemy = TestKingdoms.npc(civ.state(), village(FIRST_VILLAGE + 1, surface, -HOME_DISTANCE));
		Wars.declare(civ.state(), kingdom, enemy, "test", 0);
		sent = new SentBytes(level.registryAccess());
		player = BenchSupport.player(level, place.x(), place.y() + AIR_HEIGHT, place.z(), sent);
		player.setGameMode(GameType.SPECTATOR);
		level.getServer().tickRateManager().requestGameToSprint(SETTLE_TICKS + NEAR * LONGEST_BATTLE);
	}

	private static Village village(int id, BlockPos surface, int distance) {
		return new Village(id, "Fleet " + id, new Pos(surface.getX() + distance, surface.getY(), surface.getZ()),
			SAME_SEED);
	}

	private static void fillTheSea(ServerLevel level, BlockPos surface) {
		for (BlockPos pos : BlockPos.betweenClosed(surface.offset(-SEA_HALF, -SEA_DEPTH, -SEA_HALF),
				surface.offset(SEA_HALF, AIR_HEIGHT, SEA_HALF))) {
			level.setBlock(pos, seaBlock(pos, surface).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private static Block seaBlock(BlockPos pos, BlockPos surface) {
		int height = pos.getY() - surface.getY();
		if (height > 0) {
			return Blocks.AIR;
		}
		boolean isShore = Math.max(Math.abs(pos.getX() - surface.getX()), Math.abs(pos.getZ() - surface.getZ())) == SEA_HALF;
		return isShore || height == -SEA_DEPTH ? Blocks.STONE : Blocks.WATER;
	}

	private void afterTick() {
		if (finished) {
			return;
		}
		if (sent.takeBatchFinished()) {
			player.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(64.0F));
		}
		tick++;
		if (tick < 0) {
			return;
		}
		if (fight == null) {
			beginNear();
			return;
		}
		fightTicks++;
		holdTheLine(fight.first());
		holdTheLine(fight.second());
		if (!isOver(fight) && fightTicks < LONGEST_BATTLE) {
			return;
		}
		if (!isOver(fight)) {
			context.note("unfinished: " + describe(fight.first()) + " | " + describe(fight.second()));
		}
		count(near, fight, fightTicks);
		clean(fight);
		for (int i = 0; i < FAR_FOR_EACH_NEAR; i++) {
			fightFar();
		}
		if (near.battles == NEAR) {
			finished = true;
			report();
		} else {
			beginNear();
		}
	}

	private static void holdTheLine(Fleet fleet) {
		if (fleet.army().march != null) {
			fleet.army().march = fleet.army().march.at(0);
		}
	}

	private CivWorldState state() {
		return civ.state();
	}

	private void beginNear() {
		fightTicks = 0;
		fight = begin();
		civ.craftBodies().update(civ, context.level());
		if (!ships(fight).allMatch(ship -> ship.bodied)) {
			context.fail("a ship of the near battle has no body");
		}
	}

	private Fight begin() {
		return new Fight(fleet(kingdom, pair.unit(), pair.count(), -pair.apart() / 2),
			fleet(enemy, pair.enemyUnit(), pair.enemyCount(), pair.apart() / 2));
	}

	private Fleet fleet(Kingdom owner, String unitId, int count, double z) {
		UnitType unit = CivilizationsMod.MILITARY.catalog().unit(unitId).orElseThrow();
		List<Craft> ships = new ArrayList<>();
		Army fleet = null;
		for (int i = 0; i < count; i++) {
			Vec3d at = place.add(new Vec3d((i - (count - 1) / 2.0) * SHIP_SPACE, 0, z));
			Army sailors = ArmyCommands.spawn(state(), owner, unit, unit.crew().seats().size(), at);
			ships.add(manned(owner, unit, sailors, at, z < 0 ? 0 : 180));
			if (fleet == null) {
				fleet = sailors;
				Vec3d goal = new Vec3d(at.x(), at.y(), place.z() - Math.signum(z) * VOYAGE);
				fleet.march = new March(at, List.of(new March.Leg(goal, 1, March.Way.SHIP)), 0);
			} else {
				fleet.squads.addAll(sailors.squads);
				state().military.armies.remove(sailors);
			}
		}
		return new Fleet(fleet, ships);
	}

	private Craft manned(Kingdom owner, UnitType unit, Army sailors, Vec3d at, double yaw) {
		Craft ship = new Craft(state().military.newId(), unit.id(), unit.id(), owner.id, CraftMotion.at(at, yaw));
		ship.heavyAmmunition = AMMUNITION;
		ship.fuel = unit.supply().tank();
		state().military.crafts.add(ship);
		sailors.squads.getFirst().members
			.forEach(sailor -> Crew.board(state(), CivilizationsMod.MILITARY.catalog(), ship.id, sailor.id));
		return ship;
	}

	private void fightFar() {
		Fight distant = begin();
		int steps = 0;
		while (!isOver(distant) && steps < LONGEST_BATTLE / Simulation.STEP_TICKS) {
			steps++;
			farStep++;
			SeaBattles.step(state(), CivServer.battleRules(), farStep);
		}
		count(far, distant, steps * (double) Simulation.STEP_TICKS);
		clean(distant);
	}

	private static Stream<Craft> ships(Fight fight) {
		return Stream.concat(fight.first().ships().stream(), fight.second().ships().stream());
	}

	private boolean isOver(Fight tested) {
		return !isArmed(tested.first()) || !isArmed(tested.second());
	}

	private boolean isArmed(Fleet fleet) {
		return fleet.ships().stream().anyMatch(ship -> isAfloat(ship)
			&& SeaBattles.isArmed(state(), CivilizationsMod.MILITARY.catalog(), ship));
	}

	private boolean isAfloat(Craft ship) {
		return state().military.crafts.contains(ship);
	}

	private void count(Totals totals, Fight ended, double ticks) {
		boolean first = isArmed(ended.first());
		boolean second = isArmed(ended.second());
		totals.battles++;
		totals.firstWins += first && !second ? 1 : 0;
		totals.secondWins += second && !first ? 1 : 0;
		totals.unfinished += first && second ? 1 : 0;
		totals.firstHealth += health(ended.first());
		totals.secondHealth += health(ended.second());
		totals.ticks += ticks;
		totals.ammunition += ships(ended).mapToInt(ship -> AMMUNITION - ship.heavyAmmunition).sum();
	}

	private double health(Fleet fleet) {
		return fleet.ships().stream()
			.mapToDouble(ship -> isAfloat(ship) ? CraftParts.health(ship, CraftParts.BODY) : 0).average().orElse(0);
	}

	private String describe(Fleet fleet) {
		StringBuilder text = new StringBuilder();
		for (Craft ship : fleet.ships()) {
			Vec3d at = ship.motion.position().subtract(place);
			text.append(String.format(Locale.ROOT, "[afloat %s body %.2f weapon %.2f ammunition %d at %.0f %.0f %.0f] ",
				isAfloat(ship), CraftParts.health(ship, CraftParts.BODY), CraftParts.health(ship, CraftParts.WEAPON),
				ship.heavyAmmunition, at.x(), at.y(), at.z()));
		}
		return text.toString();
	}

	private void clean(Fight ended) {
		state().military.crafts.removeAll(ships(ended).toList());
		state().military.armies.remove(ended.first().army());
		state().military.armies.remove(ended.second().army());
		kingdom.villageIds.forEach(this::empty);
		enemy.villageIds.forEach(this::empty);
		civ.craftBodies().update(civ, context.level());
	}

	private void empty(int villageId) {
		state().villages.stream().filter(village -> village.id == villageId).forEach(village -> village.citizens.clear());
	}

	private void report() {
		context.note(near.line("near"));
		context.note(far.line("far"));
		limit("wins of the first side", near.each(near.firstWins), far.each(far.firstWins), WINS);
		limit("wins of the second side", near.each(near.secondWins), far.each(far.secondWins), WINS);
		limit("health of the first side", near.each(near.firstHealth), far.each(far.firstHealth), HEALTH);
		limit("health of the second side", near.each(near.secondHealth), far.each(far.secondHealth), HEALTH);
		double ticks = near.each(near.ticks);
		limit("ticks", ticks, far.each(far.ticks), DURATION * ticks);
		double ammunition = near.each(near.ammunition);
		limit("ammunition", ammunition, far.each(far.ammunition), SHOTS * ammunition);
		done.run();
	}

	private void limit(String what, double nearValue, double farValue, double permitted) {
		if (Math.abs(nearValue - farValue) > permitted) {
			context.fail(String.format(Locale.ROOT, "%s: near %.2f, far %.2f, permitted difference %.2f", what, nearValue,
				farValue, permitted));
		}
	}
}
