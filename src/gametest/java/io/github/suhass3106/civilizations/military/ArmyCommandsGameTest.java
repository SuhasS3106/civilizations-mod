package io.github.suhass3106.civilizations.military;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

public final class ArmyCommandsGameTest {
	private static final int FIRST_VILLAGE = 9711;

	private static final class Scene {
		final GameTestHelper context;
		final CivWorldState state;
		final ServerPlayer player;
		final Village home;
		final Village other;
		final Kingdom kingdom;
		final Kingdom enemy;

		Scene(GameTestHelper context, int id) {
			this.context = context;
			state = CivServer.get(context.getLevel().getServer()).state();
			player = context.makeMockServerPlayerInLevel();
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			home = new Village(id, "Home " + id, new Pos(base.getX(), base.getY(), base.getZ()), 1L);
			other = new Village(id + 1, "Other " + id, new Pos(base.getX() + 4000, base.getY(), base.getZ()), 2L);
			kingdom = TestKingdoms.ruled(state, home, new PlayerRef(player.getUUID()));
			enemy = TestKingdoms.npc(state, other);
		}

		int run(String command) throws CommandSyntaxException {
			return context.getLevel().getServer().getCommands().getDispatcher().execute(command,
				player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER));
		}

		List<Army> armies(Kingdom owner) {
			return state.military.armies.stream().filter(a -> a.kingdomId == owner.id).toList();
		}

		void forget() {
			state.military.armies.removeIf(a -> a.kingdomId == kingdom.id || a.kingdomId == enemy.id);
			state.military.wars.removeIf(w -> w.attackers.contains(kingdom.id));
			TestKingdoms.remove(state, home);
			TestKingdoms.remove(state, other);
		}
	}

	@GameTest(setupTicks = 0)
	public void spawnedArmyTakesAnOrderAndGoesHome(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, FIRST_VILLAGE);
		try {
			context.assertValueEqual(scene.run("civ army spawn civilizations:swordsman 20"), 1, "spawn result");
			Army army = scene.armies(scene.kingdom).getFirst();
			context.assertValueEqual(army.squads.stream().map(s -> s.members.size()).toList(), List.of(10, 10), "squads");
			Squad squad = army.squads.getFirst();
			context.assertValueEqual(scene.run("civ army order " + squad.id + " move"), 1, "order result");
			context.assertValueEqual(squad.order.type(), "move", "order");
			context.assertValueEqual(squad.order.giver().role(), Role.RULER, "role of the giver");
			context.assertValueEqual(scene.run("civ army order " + squad.id + " dance"), 0, "unknown order");
			context.assertValueEqual(scene.run("civ army disband " + army.id), 1, "disband result");
			context.assertTrue(scene.home.citizens.stream().noneMatch(c -> c.soldier()), "all soldiers went home");
			context.assertValueEqual(scene.home.citizens.size(), 20, "citizens at home");
		} finally {
			scene.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void createdArmyIsInTheKingdomOfThePlayer(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, FIRST_VILLAGE + 2);
		try {
			context.assertValueEqual(scene.run("civ army create First Guard"), 1, "create result");
			context.assertValueEqual(scene.armies(scene.kingdom).getFirst().name, "First Guard", "name");
			context.assertValueEqual(scene.run("civ army list"), 1, "list result");
		} finally {
			scene.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void warStartsAndEndsWithACommand(GameTestHelper context) throws CommandSyntaxException {
		Scene scene = new Scene(context, FIRST_VILLAGE + 4);
		try {
			String pair = scene.kingdom.id + " " + scene.enemy.id;
			context.assertValueEqual(scene.run("civ war declare " + pair), 1, "declare result");
			context.assertTrue(Wars.atWar(scene.state, scene.kingdom.id, scene.enemy.id), "a war is on");
			context.assertValueEqual(scene.run("civ war end " + pair), 1, "end result");
			context.assertValueEqual(scene.run("civ war end " + pair), 0, "second end");
		} finally {
			scene.forget();
		}
		context.succeed();
	}
}
