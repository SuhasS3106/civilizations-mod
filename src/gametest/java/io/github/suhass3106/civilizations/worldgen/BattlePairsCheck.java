package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.command.ArmyCommands;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.military.battle.Handover;
import io.github.suhass3106.civilizations.military.bench.TickSections;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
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

final class BattlePairsCheck {
	private static final String SWORDSMAN = "civilizations:swordsman";
	private static final String ARCHER = "civilizations:archer";
	private static final String GUARD = "civilizations:guard";
	private static final int NEAR = Integer.getInteger("civilizations.battlePairs.near", 100);
	private static final String LARGE = "largePairs";
	private static final int SMALL_FOR_EACH_LARGE = 5;
	private static final double TOTAL_P95_MS = 30;
	private static final double LONGEST_TICK_MS = 100;
	private static final int FAR_FOR_EACH_NEAR = 10;
	private static final int FIELD_OFFSET = 400;
	private static final int FIELD_HALF = 80;
	private static final int FIELD_DEPTH = 3;
	private static final int BORDER_HEIGHT = 3;
	private static final int FIELD_HEIGHT = 12;
	private static final int GENERATED_RADIUS = 112;
	private static final int HOME_DISTANCE = 4000;
	private static final int FIRST_VILLAGE = 990_001;
	private static final long SAME_SEED = 1;
	private static final int SETTLE_TICKS = 200;
	private static final int LONGEST_BATTLE = 6000;
	private static final double APART = 12;
	private static final double WINS = 0.15;
	private static final double SURVIVORS = 0.15;
	private static final double DURATION = 0.25;
	private static final double AMMUNITION = 0.20;
	private static final double LEAST_WINS_OF_A_LEVEL = 0.6;

	private record Rivals(Optional<BrainLevel> own, Optional<BrainLevel> enemy, double leastWins) {
	}

	private record Pair(String name, String unit, int count, String enemyUnit, int enemyCount, Optional<Rivals> rivals) {
		private Pair(String name, String unit, int count, String enemyUnit, int enemyCount) {
			this(name, unit, count, enemyUnit, enemyCount, Optional.empty());
		}

		private static Stream<Pair> ofBrains() {
			Rivals same = new Rivals(Optional.empty(), Optional.empty(), 0);
			return Stream.of(Stream.of(SWORDSMAN, ARCHER)
				.map(unit -> new Pair(brainName(unit) + "0vRules", unit, 10, unit, 10, Optional.of(same))), ofLevels(),
				againstTheOther(SWORDSMAN, ARCHER), againstTheOther(ARCHER, SWORDSMAN)).flatMap(pairs -> pairs);
		}

		private static Stream<Pair> againstTheOther(String unit, String enemy) {
			String name = brainName(unit) + "AgainstTheOther";
			return Stream.concat(
				Stream.of(new Pair(name + "0", unit, 10, enemy, 10,
					Optional.of(new Rivals(Optional.empty(), Optional.empty(), 0)))),
				Arrays.stream(BrainLevel.values()).map(level -> new Pair(name + (level.ordinal() + 1), unit, 10, enemy, 10,
					Optional.of(new Rivals(Optional.of(level), Optional.empty(), 0)))));
		}

		private static String brainName(String unit) {
			return "brains." + unit.substring(unit.indexOf(':') + 1);
		}

		private static Stream<Pair> ofLevels() {
			return Stream.of(SWORDSMAN, ARCHER).flatMap(unit -> Arrays.stream(BrainLevel.values()).flatMap(level -> {
				String name = brainName(unit) + (level.ordinal() + 1);
				Pair rules = new Pair(name + "vRules", unit, 10, unit, 10,
					Optional.of(new Rivals(Optional.of(level), Optional.empty(), 0)));
				return level.ordinal() == 0 ? Stream.of(rules) : Stream.of(rules,
					new Pair(name + "v" + level.ordinal(), unit, 10, unit, 10, Optional.of(new Rivals(Optional.of(level),
						Optional.of(BrainLevel.values()[level.ordinal() - 1]), LEAST_WINS_OF_A_LEVEL))));
			}));
		}

		private boolean isLarge() {
			return name.startsWith(LARGE);
		}

		private int nearBattles() {
			return isLarge() ? Math.max(1, NEAR / SMALL_FOR_EACH_LARGE) : NEAR;
		}
	}

	private static final List<Pair> PAIRS = List.of(
		new Pair("pairs.swords5v5", SWORDSMAN, 5, SWORDSMAN, 5),
		new Pair("pairs.swords10v10", SWORDSMAN, 10, SWORDSMAN, 10),
		new Pair("pairs.swords10v6", SWORDSMAN, 10, SWORDSMAN, 6),
		new Pair("pairs.archersVshields", ARCHER, 10, SWORDSMAN, 10),
		new Pair("pairs.archersVguards", ARCHER, 10, GUARD, 10),
		new Pair("pairs.armourVnone", SWORDSMAN, 10, GUARD, 10),
		new Pair(LARGE + ".swords100v100", SWORDSMAN, 100, SWORDSMAN, 100),
		new Pair(LARGE + ".swords120v80", SWORDSMAN, 120, SWORDSMAN, 80),
		new Pair(LARGE + ".swords120v120", SWORDSMAN, 120, SWORDSMAN, 120));

	private record Fight(Army first, Army second, Battle battle, int ammunition) {
	}

	private static final class Totals {
		private int battles;
		private int firstWins;
		private int secondWins;
		private int unfinished;
		private double firstAlive;
		private double secondAlive;
		private double ticks;
		private double ammunition;

		private double each(double sum) {
			return sum / Math.max(1, battles);
		}

		private String line(String name) {
			return String.format(Locale.ROOT,
				"%s: %d battles, wins %.2f to %.2f, alive %.2f and %.2f, %.0f ticks, ammunition used %.1f, unfinished %d",
				name, battles, each(firstWins), each(secondWins), each(firstAlive), each(secondAlive), each(ticks),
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
	private final List<Long> tickTimes = new ArrayList<>();
	private long tickStart;
	private int fightTicks;
	private boolean ownIsSecond;
	private int ownWins;
	private int tick = -SETTLE_TICKS;
	private boolean finished;

	private BattlePairsCheck(CheckContext context, Pair pair, Runnable done) {
		this.context = context;
		this.pair = pair;
		this.done = done;
	}

	static void register() {
		Stream.concat(PAIRS.stream(), Pair.ofBrains()).forEach(pair -> WorldgenCheck.registerNamedBench(pair.name(), (context, done) -> {
			BattlePairsCheck check = new BattlePairsCheck(context, pair, done);
			check.setup();
			ServerTickEvents.START_SERVER_TICK.register(server -> check.tickStart = System.nanoTime());
			ServerTickEvents.END_SERVER_TICK.register(server -> check.afterTick());
		}));
	}

	private void setup() {
		ServerLevel level = context.level();
		SettlementSite capital = SettlementChecks.site(context, true, 0, 0);
		BlockPos ground = new BlockPos(capital.x() + FIELD_OFFSET, capital.surfaceY(), capital.z());
		context.generate(ground.getX(), ground.getZ(), GENERATED_RADIUS);
		clearField(level, ground);
		place = LevelGround.vector(Vec3.atBottomCenterOf(ground.above()));
		civ = CivServer.get(level.getServer());
		kingdom = TestKingdoms.npc(civ.state(), village(FIRST_VILLAGE, ground, HOME_DISTANCE));
		enemy = TestKingdoms.npc(civ.state(), village(FIRST_VILLAGE + 1, ground, -HOME_DISTANCE));
		Wars.declare(civ.state(), kingdom, enemy, "test", 0);
		sent = new SentBytes(level.registryAccess());
		player = BenchSupport.player(level, place.x(), place.y() + FIELD_HEIGHT, place.z(), sent);
		player.setGameMode(GameType.SPECTATOR);
		level.getServer().tickRateManager().requestGameToSprint(SETTLE_TICKS + NEAR * LONGEST_BATTLE);
	}

	private static Village village(int id, BlockPos ground, int distance) {
		return new Village(id, "Pair " + id, new Pos(ground.getX() + distance, ground.getY(), ground.getZ()), SAME_SEED);
	}

	private static void clearField(ServerLevel level, BlockPos ground) {
		for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-FIELD_HALF, -FIELD_DEPTH, -FIELD_HALF),
				ground.offset(FIELD_HALF, FIELD_HEIGHT, FIELD_HALF))) {
			level.setBlock(pos, fieldBlock(pos, ground).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private static Block fieldBlock(BlockPos pos, BlockPos ground) {
		int height = pos.getY() - ground.getY();
		boolean isBorder = Math.max(Math.abs(pos.getX() - ground.getX()), Math.abs(pos.getZ() - ground.getZ())) == FIELD_HALF;
		if (height < 0 || isBorder && height <= BORDER_HEIGHT) {
			return Blocks.STONE;
		}
		return height == 0 ? Blocks.GRASS_BLOCK : Blocks.AIR;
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
			civ.hitRecorder().start();
			beginNear();
			return;
		}
		fightTicks++;
		tickTimes.add(System.nanoTime() - tickStart);
		if (fightTicks >= LONGEST_BATTLE && !isOver(fight)) {
			context.note("unfinished: " + describe(fight.first()) + " | " + describe(fight.second()));
		}
		if (isOver(fight) || fightTicks >= LONGEST_BATTLE) {
			int firstWins = near.firstWins;
			int secondWins = near.secondWins;
			count(near, fight, fightTicks);
			ownWins += ownIsSecond ? near.secondWins - secondWins : near.firstWins - firstWins;
			clean(fight);
			for (int i = 0; i < FAR_FOR_EACH_NEAR && pair.rivals().isEmpty(); i++) {
				fightFar();
			}
			if (near.battles == pair.nearBattles()) {
				finished = true;
				report();
			} else {
				beginNear();
			}
		}
	}

	private CivWorldState state() {
		return civ.state();
	}

	private void beginNear() {
		fightTicks = 0;
		ownIsSecond = near.battles % 2 == 1 && pair.rivals().isPresent();
		pair.rivals().ifPresent(rivals -> {
			state().military.brainsForTests.put(kingdom.id, ownIsSecond ? rivals.enemy() : rivals.own());
			state().military.brainsForTests.put(enemy.id, ownIsSecond ? rivals.own() : rivals.enemy());
		});
		fight = begin();
		state().military.armiesOfTheLastTest.clear();
		if (pair.rivals().isPresent()) {
			state().military.armiesOfTheLastTest.addAll(List.of(fight.first().id, fight.second().id));
		}
		Handover.toNear(context.level().getServer(), fight.battle());
	}

	private Fight begin() {
		Army first = ownIsSecond ? spawn(kingdom, pair.enemyUnit(), pair.enemyCount(), -APART)
			: spawn(kingdom, pair.unit(), pair.count(), -APART);
		Army second = ownIsSecond ? spawn(enemy, pair.unit(), pair.count(), APART)
			: spawn(enemy, pair.enemyUnit(), pair.enemyCount(), APART);
		return new Fight(first, second, ArmyCommands.startBattle(state(), first, second, place),
			ammunition(first) + ammunition(second));
	}

	private Army spawn(Kingdom owner, String unitId, int count, double z) {
		UnitType unit = CivilizationsMod.MILITARY.catalog().unit(unitId).orElseThrow();
		return ArmyCommands.spawn(state(), owner, unit, count, place.add(new Vec3d(0, 0, z)));
	}

	private void fightFar() {
		Fight distant = begin();
		Battle battle = distant.battle();
		long longest = battle.startStep + LONGEST_BATTLE / Simulation.STEP_TICKS;
		while (!isOver(distant) && battle.doneStep < longest) {
			Battles.advance(state(), CivServer.battleRules(), battle.doneStep + 1);
		}
		count(far, distant, (battle.doneStep - battle.startStep) * Simulation.STEP_TICKS);
		clean(distant);
	}

	private boolean isOver(Fight tested) {
		return !state().military.battles.contains(tested.battle());
	}

	private void count(Totals totals, Fight ended, double ticks) {
		boolean first = !Battles.able(state(), ended.battle(), 0).isEmpty();
		boolean second = !Battles.able(state(), ended.battle(), 1).isEmpty();
		totals.battles++;
		totals.firstWins += first && !second ? 1 : 0;
		totals.secondWins += second && !first ? 1 : 0;
		totals.unfinished += isOver(ended) ? 0 : 1;
		totals.firstAlive += (double) soldiers(ended.first()).size() / pair.count();
		totals.secondAlive += (double) soldiers(ended.second()).size() / pair.enemyCount();
		totals.ticks += ticks;
		totals.ammunition += ended.ammunition() - ammunition(ended.first()) - ammunition(ended.second());
	}

	private static List<Soldier> soldiers(Army army) {
		return Armies.soldiers(army);
	}

	private String describe(Army army) {
		StringBuilder text = new StringBuilder();
		for (Squad squad : army.squads) {
			text.append("morale ").append(squad.morale).append(' ').append(squad.report).append(": ");
			for (Soldier soldier : squad.members) {
				Vec3d at = soldier.position.subtract(place);
				text.append(String.format(Locale.ROOT, "[%s %.2f ammunition %d at %.1f %.1f %.1f %s] ", soldier.state,
					soldier.healthPart, soldier.ammunition, at.x(), at.y(), at.z(),
					civ.soldierBodies().body(soldier.id).map(body -> body.driver().action() + " target " + body.getTarget())
						.orElse("no body")));
			}
		}
		return text.toString();
	}

	private static int ammunition(Army army) {
		return soldiers(army).stream().mapToInt(soldier -> soldier.ammunition).sum();
	}

	private void clean(Fight ended) {
		state().military.battles.remove(ended.battle());
		state().military.armies.remove(ended.first());
		state().military.armies.remove(ended.second());
		kingdom.villageIds.forEach(this::empty);
		enemy.villageIds.forEach(this::empty);
		civ.soldierBodies().update(civ, context.level());
	}

	private void empty(int villageId) {
		state().villages.stream().filter(village -> village.id == villageId).forEach(village -> village.citizens.clear());
	}

	private void report() {
		context.note(near.line("near"));
		if (pair.rivals().isPresent()) {
			reportBrains(pair.rivals().get());
			return;
		}
		context.note(far.line("far"));
		reportTicks();
		if (!pair.isLarge()) {
			limit("wins of the first side", near.each(near.firstWins), far.each(far.firstWins), WINS);
			limit("wins of the second side", near.each(near.secondWins), far.each(far.secondWins), WINS);
		}
		limit("alive on the first side", near.each(near.firstAlive), far.each(far.firstAlive), SURVIVORS);
		limit("alive on the second side", near.each(near.secondAlive), far.each(far.secondAlive), SURVIVORS);
		double ticks = near.each(near.ticks);
		limit("ticks", ticks, far.each(far.ticks), DURATION * ticks);
		double ammunition = near.each(near.ammunition);
		limit("ammunition", ammunition, far.each(far.ammunition), AMMUNITION * ammunition);
		Path report = Path.of(System.getProperty("civilizations.worldgenCheck.report"));
		try {
			civ.hitRecorder().stop().orElseThrow()
				.write(report.resolveSibling("../battle-pairs/" + context.name() + ".csv").normalize());
		} catch (IOException e) {
			context.fail("The attack log was not written: " + e);
		}
		done.run();
	}

	private void reportBrains(Rivals rivals) {
		civ.hitRecorder().stop();
		reportTicks();
		int enemyWins = near.firstWins + near.secondWins - ownWins;
		context.note(String.format(Locale.ROOT, "BRAINS %s: won %d, lost %d, no winner %d", pair.name(), ownWins, enemyWins,
			near.battles - ownWins - enemyWins));
		if (near.each(ownWins) < rivals.leastWins()) {
			context.fail(String.format(Locale.ROOT, "the brain won only %.2f of the battles", near.each(ownWins)));
		}
		done.run();
	}

	private void reportTicks() {
		long[] times = tickTimes.stream().mapToLong(Long::longValue).toArray();
		double p95 = TickSections.percentile(times, 95);
		double longest = TickSections.percentile(times, 100);
		context.note(String.format(Locale.ROOT, "total tick p50=%.2f p95=%.2f max=%.2f ms in %d ticks",
			TickSections.percentile(times, 50), p95, longest, times.length));
		if (p95 > TOTAL_P95_MS || longest > LONGEST_TICK_MS) {
			context.fail(String.format(Locale.ROOT, "the tick is too long: p95 %.2f, max %.2f ms", p95, longest));
		}
	}

	private void limit(String what, double nearValue, double farValue, double permitted) {
		if (Math.abs(nearValue - farValue) > permitted) {
			context.fail(String.format(Locale.ROOT, "%s: near %.2f, far %.2f, permitted difference %.2f", what, nearValue,
				farValue, permitted));
		}
	}
}
