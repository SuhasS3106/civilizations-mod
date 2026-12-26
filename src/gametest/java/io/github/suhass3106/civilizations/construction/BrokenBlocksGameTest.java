package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.gun.Bullets;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BrokenBlocksGameTest {
	private static final int BASE_VILLAGE_ID = 9270;
	private static final BlockPos BELL = new BlockPos(2, 1, 2);
	private static final BlockPos TARGET = new BlockPos(4, 2, 4);
	private static final BlockPos SHOOTER = new BlockPos(1, 2, 4);
	private static final BlockPos WILD_GROUND = new BlockPos(14, 2, 14);

	private static CivWorldState state(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer()).state();
	}

	private static Village setupVillage(GameTestHelper context, int id, Set<Pos> footprint) {
		BlockPos bell = context.absolutePos(BELL);
		BlockPos target = context.absolutePos(TARGET);
		Pos origin = new Pos(target.getX(), target.getY(), target.getZ());
		Village village = new Village(id, "Broken " + id, new Pos(bell.getX(), bell.getY(), bell.getZ()), id);
		village.buildRadius = 8;
		village.buildings.add(new Building(1, Building.HOUSE, 1, origin, 0, footprint, 2, 0));
		TestKingdoms.npc(state(context), village);
		return village;
	}

	private static Set<Pos> footprintFor(GameTestHelper context, BlockPos... blocks) {
		Set<Pos> set = new HashSet<>();
		for (BlockPos block : blocks) {
			BlockPos abs = context.absolutePos(block);
			set.add(new Pos(abs.getX(), abs.getY(), abs.getZ()));
		}
		return set;
	}

	private static ServerPlayer survivalPlayer(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(context.absoluteVec(new Vec3(3.5, 2.0, 4.5)));
		return player;
	}

	private static void assertReputation(GameTestHelper context, int villageId, ServerPlayer player, int expected) {
		Kingdom owner = Kingdoms.of(state(context), villageId).orElseThrow();
		context.assertValueEqual(owner.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0),
			expected, "player reputation");
	}

	private static GunStats exactMusket() {
		GunStats gun = CivilizationsMod.MILITARY.gun("civilizations:musket").orElseThrow();
		return new GunStats(gun.id(), gun.damage(), gun.pellets(), gun.shots(), gun.reloadTicks(),
			gun.fireIntervalTicks(), gun.goodRange(), gun.speed(), 0, 0, 0, gun.recoil(), gun.push(),
			gun.ammunition(), gun.slots(), gun.handling());
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void handBreaksABlockAndLosesReputation(GameTestHelper context) {
		int id = BASE_VILLAGE_ID;
		Village village = setupVillage(context, id, footprintFor(context, TARGET));
		try {
			context.setBlock(TARGET, Blocks.STONE);
			ServerPlayer player = survivalPlayer(context);
			player.gameMode.destroyBlock(context.absolutePos(TARGET));
			context.assertBlockPresent(Blocks.AIR, TARGET);
			assertReputation(context, id, player, -1);
			context.succeed();
		} finally {
			TestKingdoms.remove(state(context), village);
		}
	}

	@GameTest(environment = "civilizations:reputation", maxTicks = 40)
	public void bulletBreaksGlassWithTheSameLoss(GameTestHelper context) {
		int id = BASE_VILLAGE_ID + 1;
		Village village = setupVillage(context, id, footprintFor(context, TARGET));
		context.setBlock(TARGET, Blocks.GLASS);
		ServerPlayer player = survivalPlayer(context);
		player.setPos(context.absoluteVec(new Vec3(SHOOTER.getX() + 0.5, SHOOTER.getY(), SHOOTER.getZ() + 0.5)));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(context.absolutePos(TARGET)));
		context.runAfterDelay(5, () ->
			Bullets.of(context.getLevel()).fire(player, exactMusket(), true));
		context.runAfterDelay(15, () -> {
			try {
				context.assertBlockPresent(Blocks.AIR, TARGET);
				assertReputation(context, id, player, -1);
				context.succeed();
			} finally {
				TestKingdoms.remove(state(context), village);
			}
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void ownerLosesNothing(GameTestHelper context) {
		int id = BASE_VILLAGE_ID + 2;
		Village village = setupVillage(context, id, footprintFor(context, TARGET));
		try {
			ServerPlayer player = survivalPlayer(context);
			Kingdoms.of(state(context), id).orElseThrow().rulers.add(new PlayerRef(player.getUUID()));
			context.setBlock(TARGET, Blocks.STONE);
			player.gameMode.destroyBlock(context.absolutePos(TARGET));
			context.assertBlockPresent(Blocks.AIR, TARGET);
			assertReputation(context, id, player, 0);
			context.succeed();
		} finally {
			TestKingdoms.remove(state(context), village);
		}
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void warCostsNoReputation(GameTestHelper context) {
		int id = BASE_VILLAGE_ID + 3;
		Village village = setupVillage(context, id, footprintFor(context, TARGET));
		Village ownVillage = new Village(id + 100, "Attacker", new Pos(0, 64, 0), id + 100);
		try {
			ServerPlayer player = survivalPlayer(context);
			Kingdom enemy = Kingdoms.of(state(context), id).orElseThrow();
			Kingdom own = TestKingdoms.ruled(state(context), ownVillage, new PlayerRef(player.getUUID()));
			Wars.declare(state(context), own, enemy, "test", state(context).lastTick);
			context.setBlock(TARGET, Blocks.STONE);
			player.gameMode.destroyBlock(context.absolutePos(TARGET));
			context.assertBlockPresent(Blocks.AIR, TARGET);
			assertReputation(context, id, player, 0);
			context.succeed();
		} finally {
			state(context).military.wars.clear();
			TestKingdoms.remove(state(context), ownVillage);
			TestKingdoms.remove(state(context), village);
		}
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void dailyLimitStopsTheLoss(GameTestHelper context) {
		int id = BASE_VILLAGE_ID + 4;
		BlockPos[] blocks = new BlockPos[BrokenBlocks.MAX_DAILY_LOSS + 2];
		for (int i = 0; i < blocks.length; i++) {
			blocks[i] = TARGET.offset(0, i, 0);
		}
		Village village = setupVillage(context, id, footprintFor(context, blocks));
		try {
			ServerPlayer player = survivalPlayer(context);
			for (BlockPos block : blocks) {
				context.setBlock(block, Blocks.STONE);
				player.gameMode.destroyBlock(context.absolutePos(block));
			}
			assertReputation(context, id, player, -BrokenBlocks.MAX_DAILY_LOSS);
			context.succeed();
		} finally {
			TestKingdoms.remove(state(context), village);
		}
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void naturalGroundCostsNothing(GameTestHelper context) {
		int id = BASE_VILLAGE_ID + 5;
		Village village = setupVillage(context, id, footprintFor(context, TARGET));
		try {
			context.setBlock(WILD_GROUND, Blocks.GRASS_BLOCK);
			ServerPlayer player = survivalPlayer(context);
			player.setPos(context.absoluteVec(new Vec3(WILD_GROUND.getX() + 0.5, WILD_GROUND.getY(),
				WILD_GROUND.getZ() + 0.5)));
			player.gameMode.destroyBlock(context.absolutePos(WILD_GROUND));
			context.assertBlockPresent(Blocks.AIR, WILD_GROUND);
			assertReputation(context, id, player, 0);
			context.succeed();
		} finally {
			TestKingdoms.remove(state(context), village);
		}
	}
}
