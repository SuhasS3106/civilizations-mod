package io.github.suhass3106.civilizations.military;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.GuardGameTest;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Fatigue;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Training;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.village.SleepRules;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

public final class ArmyLifeGameTest {
	private static final int CAMP = 500;
	private static final int PEOPLE = 60;

	private static final class Scene {
		final GameTestHelper context;
		final CivWorldState state;
		final ServerPlayer player;
		final Village home;
		final Kingdom kingdom;

		Scene(GameTestHelper context, int id) {
			this.context = context;
			state = CivServer.get(context.getLevel().getServer()).state();
			player = context.makeMockServerPlayerInLevel();
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			player.snapTo(base.getX(), base.getY(), base.getZ());
			home = new Village(id, "Life " + id, new Pos(base.getX(), base.getY(), base.getZ()), 1L);
			for (int i = 0; i < PEOPLE; i++) {
				int citizen = home.newId();
				home.citizens.add(new Citizen(citizen, "C" + citizen, false, false));
			}
			kingdom = TestKingdoms.ruled(state, home, new PlayerRef(player.getUUID()));
		}

		int run(String command) throws CommandSyntaxException {
			return context.getLevel().getServer().getCommands().getDispatcher().execute(command,
				player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER));
		}

		Army army() {
			return state.military.armies.stream().filter(a -> a.kingdomId == kingdom.id).findFirst().orElseThrow();
		}

		void forget() {
			state.military.armies.removeIf(a -> a.kingdomId == kingdom.id);
			state.military.training.removeIf(t -> t.villageId() == home.id);
			state.military.chests.remove(kingdom.id);
			state.military.battles.removeIf(b -> b.knownTo.contains(kingdom.id));
			TestKingdoms.remove(state, home);
		}
	}

	@GameTest(setupTicks = 0)
	public void recruitCommandStartsATraining(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, 9731);
		try {
			context.assertValueEqual(scene.run("civ army recruit civilizations:swordsman 5"), 0, "without a camp");
			scene.home.buildings.add(new Building(CAMP, "civilizations:army_camp", 1, scene.home.centre, 0, Set.of(), 0, 0));
			scene.home.buildingEffects.put(CAMP, Effects.camp(20, 20, 0));
			scene.home.stockpile.setCapacity(1000);
			scene.home.stockpile.add(Goods.WOOD, 100);
			scene.home.stockpile.add(Goods.METAL, 100);
			context.assertValueEqual(scene.run("civ army recruit civilizations:swordsman 5"), 1, "with a camp");
			Training training = scene.state.military.training.stream()
				.filter(t -> t.villageId() == scene.home.id).findFirst().orElseThrow();
			context.assertValueEqual(training.citizens().size(), 5, "recruits");
		} finally {
			scene.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void marchAndStopCommandsMoveAnArmy(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, 9733);
		try {
			scene.run("civ army spawn civilizations:swordsman 6");
			Army army = scene.army();
			army.squads.forEach(squad -> squad.members.forEach(m -> m.position = m.position.add(new Vec3d(500, 0, 0))));
			context.assertValueEqual(scene.run("civ army march " + army.id), 1, "march");
			context.assertTrue(army.march != null, "the army has a march");
			context.assertValueEqual(army.squads.getFirst().order.type(), Order.MOVE, "order");
			scene.run("civ army stop " + army.id);
			context.assertTrue(army.march == null, "the march is over");
		} finally {
			scene.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void plansCommandNeedsAnEnemyThatTheArmySees(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, 9737);
		Scene enemy = new Scene(context, 9738);
		try {
			scene.run("civ army spawn civilizations:swordsman 6");
			context.assertValueEqual(scene.run("civ war plans"), 0, "plans without an enemy");
			enemy.run("civ army spawn civilizations:swordsman 6");
			Wars.declare(scene.state, scene.kingdom, enemy.kingdom, "test", 0);
			context.assertValueEqual(scene.run("civ war plans"), 1, "plans against an enemy that is near");
		} finally {
			scene.state.military.wars.removeIf(war -> war.attackers.contains(scene.kingdom.id));
			scene.forget();
			enemy.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void strategyNeedsItsTopic(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, 9735);
		try {
			context.assertValueEqual(CivilizationsMod.STRATEGIES.strategies().size(), 14, "strategies");
			scene.run("civ army spawn civilizations:swordsman 6");
			int id = scene.army().id;
			context.assertValueEqual(scene.run("civ army strategy " + id + " hold_the_line"), 1, "free strategy");
			context.assertValueEqual(scene.run("civ army strategy " + id + " flank"), 0, "locked strategy");
			context.assertValueEqual(scene.army().strategyId, "hold_the_line", "strategy");
		} finally {
			scene.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void chestCommandChangesTheShare(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, 9737);
		try {
			scene.run("civ army chest share 25");
			context.assertValueEqual(WarChest.of(scene.state, scene.kingdom.id).share(), 0.25, "share");
		} finally {
			scene.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void onlyAKnownAttackStopsTheSleep(GameTestHelper context) {
		Scene scene = new Scene(context, 9739);
		try {
			Pos centre = scene.home.centre;
			Battle battle = new Battle(scene.state.military.newId(), new BattleSide(List.of(), List.of()),
				new BattleSide(List.of(), List.of()), new Vec3d(centre.x(), centre.y(), centre.z()), 0, 1);
			scene.state.military.battles.add(battle);
			context.assertTrue(SleepRules.refusal(scene.player).isEmpty(), "an unknown attack does not stop the sleep");
			battle.knownTo.add(scene.kingdom.id);
			context.assertTrue(SleepRules.refusal(scene.player).isPresent(), "a known attack stops the sleep");
		} finally {
			scene.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void tiredPlayerIsSlowAndHealsSlowly(GameTestHelper context) {
		ServerPlayer player = GuardGameTest.playerAt(context, 2, 2);
		player.getStats().setValue(player, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), (int) (4 * Time.DAY));
		context.assertValueEqual(SleepRules.stage(player), Fatigue.SLOW, "stage");
		SleepRules.apply(player, SleepRules.stage(player), 0);
		context.assertTrue(player.hasEffect(MobEffects.SLOWNESS), "slowness");
		context.assertFalse(player.hasEffect(MobEffects.WEAKNESS), "no weakness");
		player.setHealth(10);
		player.heal(4);
		context.assertValueEqual(player.getHealth(), 12f, "health");
		player.setGameMode(GameType.CREATIVE);
		context.assertValueEqual(SleepRules.stage(player), 0, "a creative player is not tired");
		context.succeed();
	}
}
