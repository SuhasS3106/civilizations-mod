package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.portal.PortalGuards;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PortalGuardGameTest {
	private static final BlockPos FIRE = new BlockPos(3, 1, 4);
	private static final int FAR_FROM_OTHER_TESTS = 100_000;
	private static final int NETHER_SCALE = 8;
	private static final int FIRST_VILLAGE = 9_700;
	private static final PlayerRef SOMEBODY = new PlayerRef(new UUID(97, 97));

	private static void frame(GameTestHelper context) {
		for (int x = 2; x <= 5; x++) {
			for (int y = 0; y <= 4; y++) {
				boolean isFrame = x == 2 || x == 5 || y == 0 || y == 4;
				context.setBlock(new BlockPos(x, y, 4), isFrame ? Blocks.OBSIDIAN : Blocks.AIR);
			}
		}
	}

	private static Village guard(GameTestHelper context, BlockPos place, int id, PlayerRef ruler) {
		Pos pos = Positions.toPos(place);
		Village village = new Village(FIRST_VILLAGE + id, "Guarded " + id, pos, 1L);
		village.buildings.add(new Building(1, Building.PORTAL_GUARD, 1, pos, 0, Set.of(pos), 0, 0));
		CivServer civ = CivServer.get(context.getLevel().getServer());
		TestKingdoms.ruled(civ.state(), village, ruler);
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(civ.state(), village));
		return village;
	}

	private static ServerPlayer player(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		player.setPos(context.absoluteVec(new Vec3(3.5, 1, 2.5)));
		TestCleanup.onFinish(context, player::discard);
		return player;
	}

	private static void strikeAFire(GameTestHelper context, ServerPlayer player) {
		BlockPos floor = context.absolutePos(FIRE.below());
		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, flint);
		player.gameMode.useItemOn(player, context.getLevel(), flint, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atBottomCenterOf(floor.above()), Direction.UP, floor, false));
	}

	@GameTest
	public void enemyCannotLightAPortalNearTheGuard(GameTestHelper context) {
		frame(context);
		guard(context, context.absolutePos(BlockPos.ZERO), 1, SOMEBODY);
		strikeAFire(context, player(context));
		context.assertTrue(!context.getBlockState(FIRE).is(Blocks.NETHER_PORTAL), "no portal for an enemy");
		context.succeed();
	}

	@GameTest
	public void rulerCanLightAPortalNearTheGuard(GameTestHelper context) {
		frame(context);
		ServerPlayer ruler = player(context);
		guard(context, context.absolutePos(BlockPos.ZERO), 2, new PlayerRef(ruler.getUUID()));
		strikeAFire(context, ruler);
		context.assertBlockPresent(Blocks.NETHER_PORTAL, FIRE);
		context.succeed();
	}

	@GameTest
	public void fireWithoutAPlayerCannotLightAPortalNearTheGuard(GameTestHelper context) {
		frame(context);
		guard(context, context.absolutePos(BlockPos.ZERO), 3, SOMEBODY);
		context.setBlock(FIRE, Blocks.FIRE);
		context.assertTrue(!context.getBlockState(FIRE).is(Blocks.NETHER_PORTAL), "no portal for an unknown cause");
		context.succeed();
	}

	@GameTest
	public void portalOfAnEnemyEndsOutsideTheRadius(GameTestHelper context) {
		BlockPos place = context.absolutePos(BlockPos.ZERO).offset(0, 0, FAR_FROM_OTHER_TESTS);
		Village town = guard(context, place, 4, SOMEBODY);
		ServerLevel nether = context.getLevel().getServer().getLevel(Level.NETHER);
		ServerPlayer enemy = player(context);
		enemy.setServerLevel(nether);
		enemy.setPos(place.getX() / (double) NETHER_SCALE, 64, place.getZ() / (double) NETHER_SCALE);
		TeleportTransition journey;
		try {
			journey = ((NetherPortalBlock) Blocks.NETHER_PORTAL)
				.getPortalDestination(nether, enemy, enemy.blockPosition());
		} finally {
			enemy.setServerLevel(context.getLevel());
		}
		context.assertTrue(journey != null, "the enemy has an exit");
		context.assertTrue(journey.newLevel().dimension() == Level.OVERWORLD, "the exit is in the overworld");
		double distance = Positions.toPos(BlockPos.containing(journey.position())).horizontalDistance(town.centre);
		context.assertTrue(distance > PortalGuards.RADIUS, "the exit is " + distance + " blocks away");
		context.succeed();
	}
}
