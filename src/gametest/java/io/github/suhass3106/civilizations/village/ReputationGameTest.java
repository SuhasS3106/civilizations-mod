package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class ReputationGameTest {
	private static final BlockPos BELL = new BlockPos(2, 1, 2);
	private static final BlockPos MOB = new BlockPos(3, 1, 3);
	private static final BlockPos SURFACE_MOB = new BlockPos(3, 7, 3);

	private static CivWorldState state(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer()).state();
	}

	private static List<Village> villagesAt(GameTestHelper context, BlockPos relative) {
		BlockPos absolute = context.absolutePos(relative);
		Pos centre = new Pos(absolute.getX(), absolute.getY(), absolute.getZ());
		return state(context).villages.stream().filter(v -> v.centre.equals(centre)).toList();
	}

	private static ServerPlayer mockPlayer(GameTestHelper context) {
		return (ServerPlayer) context.makeMockServerPlayer(GameType.SURVIVAL);
	}

	private static void killAsPlayer(GameTestHelper context, ServerPlayer player, LivingEntity victim) {
		ServerLevel level = context.getLevel();
		victim.hurtServer(level, level.damageSources().playerAttack(player), 1000.0f);
	}

	private static void assertBellPoiExists(GameTestHelper context) {
		boolean exists = context.getLevel().getPoiManager()
			.findClosest(holder -> holder.is(PoiTypes.MEETING), context.absolutePos(BELL), 1, PoiManager.Occupancy.ANY)
			.isPresent();
		context.assertTrue(exists, "the bell point of interest exists");
	}

	private static void runAndForgetVillage(GameTestHelper context, ServerPlayer player, Consumer<ServerPlayer> action) {
		try {
			action.accept(player);
		} finally {
			List<Village> created = villagesAt(context, BELL);
			state(context).villages.removeAll(created);
		}
	}

	private static void withBellReady(GameTestHelper context, Consumer<ServerPlayer> action) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer player = mockPlayer(context);
		context.startSequence()
			.thenWaitUntil(() -> assertBellPoiExists(context))
			.thenExecute(() -> runAndForgetVillage(context, player, action))
			.thenSucceed();
	}

	private static void assertVillageAtBell(GameTestHelper context, ServerPlayer player, int reputation) {
		List<Village> found = villagesAt(context, BELL);
		context.assertValueEqual(found.size(), 1, "villages discovered at the bell");
		Village village = found.get(0);
		context.assertValueEqual(village.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0), reputation, "player reputation");
	}

	@GameTest(setupTicks = 0)
	public void surfaceKillNearBellGivesReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			Zombie zombie = context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SURFACE_MOB);
			killAsPlayer(context, player, zombie);
			assertVillageAtBell(context, player, 3);
		});
	}

	@GameTest(setupTicks = 0)
	public void deepKillNearBellGivesNothing(GameTestHelper context) {
		withBellReady(context, player -> {
			Zombie zombie = context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, MOB);
			killAsPlayer(context, player, zombie);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	@GameTest(setupTicks = 0)
	public void villagerKillCostsReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			killAsPlayer(context, player, villager);
			assertVillageAtBell(context, player, -50);
		});
	}
}
