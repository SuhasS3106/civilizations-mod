package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.GateBlock;
import io.github.suhass3106.civilizations.block.GateBlockEntity;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GateGameTest {
	private static final int FAR = 400;
	private static final long LONGEST_WAIT_NANOS = 2_000_000_000;
	private static final long PAUSE_NANOS = 500_000;

	private static final class Site {
		final GameTestHelper h;
		final ServerLevel level;
		final CivServer civ;
		final CivWorldState state;
		final BlockPos base;
		final ServerPlayer owner;
		final ServerPlayer stranger;
		final Village town;
		final Kingdom kingdom;
		final Kingdom enemy;

		Site(GameTestHelper h, int offsetX, int villageId) {
			this.h = h;
			level = h.getLevel();
			civ = CivServer.get(level.getServer());
			state = civ.state();
			base = h.absolutePos(BlockPos.ZERO).offset(offsetX, 1, 0);
			BlockPos.betweenClosed(base.offset(-3, -1, -8), base.offset(14, 13, 8))
				.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
			owner = player();
			stranger = player();
			town = new Village(villageId, "Gated " + villageId, Positions.toPos(base), 1L);
			town.buildRadius = 40;
			Village enemyTown = new Village(villageId + 1, "Rival " + villageId,
				Positions.toPos(base.offset(0, 0, 5000)), 1L);
			kingdom = TestKingdoms.ruled(state, town, new PlayerRef(owner.getUUID()));
			enemy = TestKingdoms.ruled(state, enemyTown, new PlayerRef(stranger.getUUID()));
			TestCleanup.onFinish(h, () -> {
				Alarm.end(state, town.id);
				List.copyOf(Gates.of(state, town.id)).forEach(gate -> Gates.remove(state, gate.id()));
				Wars.between(state, kingdom.id, enemy.id).ifPresent(war -> Wars.end(state, war.id));
				TestKingdoms.remove(state, town);
				TestKingdoms.remove(state, enemyTown);
				owner.discard();
				stranger.discard();
			});
		}

		private ServerPlayer player() {
			ServerPlayer player = MockPlayers.make(h);
			player.setGameMode(GameType.SURVIVAL);
			player.setYRot(0);
			player.setPos(Vec3.atBottomCenterOf(base.offset(0, 0, -FAR)));
			return player;
		}

		void wall(int width, int height) {
			for (int x = -1; x <= width; x++) {
				for (int y = -1; y <= height; y++) {
					boolean isOpening = x >= 0 && x < width && y >= 0 && y < height;
					level.setBlock(base.offset(x, y, 0),
						(isOpening ? Blocks.AIR : Blocks.STONE_BRICKS).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}

		Gate build(int width, int height) {
			wall(width, height);
			h.assertTrue(GateKeeper.place(owner, base), "the gate is refused");
			return gate();
		}

		Gate gatehouse() {
			Pos origin = Positions.toPos(base.offset(-2, -1, -1));
			PlacedTemplate gatehouse = civ.templates().get("civilizations:gate/level_1", 0).orElseThrow().at(origin);
			gatehouse.blocks().forEach((pos, block) -> level.setBlock(Positions.toBlockPos(pos),
				BlockStrings.parse(block).orElseThrow(), Block.UPDATE_CLIENTS));
			return Gates.placeInGatehouse(state, town.id, gatehouse, origin.y(), true).orElseThrow();
		}

		void citizenAt(int distance) {
			ChunkPos chunk = ChunkPos.containing(base);
			level.setChunkForced(chunk.x(), chunk.z(), true);
			Citizen citizen = new Citizen(town.newId(), "Ann", false, false);
			town.citizens.add(citizen);
			CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
			body.bind(town.id, citizen.id);
			body.setNoAi(true);
			body.setNoGravity(true);
			body.setPos(Vec3.atBottomCenterOf(base.offset(2, 0, distance)));
			level.addFreshEntity(body);
			TestCleanup.onFinish(h, () -> {
				body.discard();
				level.setChunkForced(chunk.x(), chunk.z(), false);
			});
		}

		Gate gate() {
			return Gates.of(state, town.id).getFirst();
		}

		void put(ServerPlayer player, int distance) {
			player.setPos(Vec3.atBottomCenterOf(base.offset(1, 0, distance)));
			ChunkPos chunk = ChunkPos.containing(player.blockPosition());
			ForcedChunks.force(level, chunk.x(), chunk.z());
			long end = System.nanoTime() + LONGEST_WAIT_NANOS;
			while (!isSeen(player) && System.nanoTime() < end) {
				if (!level.getChunkSource().pollTask()) {
					LockSupport.parkNanos(PAUSE_NANOS);
				}
			}
			h.assertTrue(isSeen(player), "the chunk does not show the player");
		}

		private boolean isSeen(ServerPlayer player) {
			return !level.getEntities((Entity) null, player.getBoundingBox(), one -> one == player).isEmpty();
		}

		boolean isOpenAfterATick() {
			GateKeeper.tick(level.getServer());
			boolean open = gate().open();
			BlockState block = level.getBlockState(base);
			h.assertValueEqual(block.getValue(GateBlock.OPEN), open, "state of the block");
			h.assertValueEqual(block.getCollisionShape(level, base).isEmpty(), open, "free passage");
			return open;
		}

		boolean dig(ServerPlayer player) {
			return PlayerBlockBreakEvents.BEFORE.invoker()
				.beforeBlockBreak(level, player, base, level.getBlockState(base), null);
		}

		long gateBlocks() {
			return BlockPos.betweenClosedStream(base, base.offset(8, 8, 0))
				.filter(pos -> level.getBlockState(pos).is(CivBlocks.GATE)).count();
		}
	}

	@GameTest
	public void gateFillsAnOpeningOf5By6(GameTestHelper h) {
		Site site = new Site(h, 8000, 19971);
		site.build(5, 6);
		h.assertValueEqual(site.gateBlocks(), 30L, "gate blocks");
		h.assertTrue(site.level.getBlockEntity(site.base) instanceof GateBlockEntity entity
			&& entity.width() == 5 && entity.height() == 6, "the picture has the wrong size");
		h.succeed();
	}

	@GameTest
	public void aTooLargeOpeningAndAForeignTownAreRefused(GameTestHelper h) {
		Site site = new Site(h, 8100, 19973);
		site.wall(10, 3);
		h.assertFalse(GateKeeper.place(site.owner, site.base), "a gate of 10 blocks");
		site.wall(5, 6);
		h.assertFalse(GateKeeper.place(site.stranger, site.base), "a gate in a foreign town");
		h.assertValueEqual(site.gateBlocks(), 0L, "gate blocks");
		h.succeed();
	}

	@GameTest
	public void aFriendOpensItAndAnEnemyDoesNot(GameTestHelper h) {
		Site site = new Site(h, 8200, 19975);
		site.build(3, 3);
		h.assertFalse(site.isOpenAfterATick(), "open with nobody near");
		site.put(site.stranger, 2);
		h.assertFalse(site.isOpenAfterATick(), "open for a stranger");
		site.put(site.owner, -2);
		h.assertTrue(site.isOpenAfterATick(), "closed for its owner");
		Wars.declare(site.state, site.enemy, site.kingdom, "test", 0);
		h.assertFalse(site.isOpenAfterATick(), "open with an enemy near");
		h.succeed();
	}

	@GameTest
	public void alarmClosesTheGateAndAHandOpensIt(GameTestHelper h) {
		Site site = new Site(h, 8300, 19977);
		site.build(3, 3);
		site.put(site.owner, -2);
		h.assertTrue(site.isOpenAfterATick(), "closed for its owner");
		Alarm.raise(site.state, site.town.id);
		h.assertFalse(site.isOpenAfterATick(), "open in an alarm");
		h.assertFalse(GateKeeper.use(site.stranger, site.base), "a stranger opens the gate");
		h.assertTrue(GateKeeper.use(site.owner, site.base), "the owner cannot open the gate");
		h.assertTrue(site.isOpenAfterATick(), "closed after the owner opened it");
		h.succeed();
	}

	@GameTest
	public void closingDoesNotHurtAPlayer(GameTestHelper h) {
		Site site = new Site(h, 8400, 19979);
		site.build(3, 3);
		site.put(site.owner, 0);
		h.assertTrue(site.isOpenAfterATick(), "closed for its owner");
		Alarm.active(site.state, site.town.id);
		site.state.military.alarms.add(site.town.id);
		h.assertTrue(site.isOpenAfterATick(), "the gate closed on a player");
		site.put(site.owner, -3);
		h.assertFalse(site.isOpenAfterATick(), "the gate stays open");
		h.succeed();
	}

	@GameTest
	public void redstoneOpensTheGate(GameTestHelper h) {
		Site site = new Site(h, 8500, 19981);
		site.build(3, 3);
		site.level.setBlock(site.base.offset(3, 0, 0), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		h.assertTrue(site.isOpenAfterATick(), "closed with redstone power");
		h.succeed();
	}

	@GameTest
	public void aBrokenGateIsAFreePassageUntilTheRepair(GameTestHelper h) {
		Site site = new Site(h, 8600, 19983);
		Gate gate = site.build(3, 3);
		Gates.damage(site.state, gate.id(), gate.full());
		GateKeeper.tick(site.level.getServer());
		h.assertValueEqual(site.gateBlocks(), 0L, "gate blocks of a broken gate");
		site.state.military.records.siegeDamage.gates.put(gate.id(), gate);
		GateKeeper.tick(site.level.getServer());
		h.assertValueEqual(site.gateBlocks(), 9L, "gate blocks after the repair");
		h.succeed();
	}

	@GameTest
	public void gateOfAKingCloses(GameTestHelper h) {
		Site site = new Site(h, 8800, 19987);
		Gate gate = site.gatehouse();
		h.assertValueEqual(Positions.toBlockPos(gate.corner()), site.base, "corner of the opening");
		h.assertFalse(site.isOpenAfterATick(), "open with nobody near");
		h.assertValueEqual(site.gateBlocks(), 25L, "gate blocks");
		h.assertTrue(site.level.getBlockEntity(site.base) instanceof GateBlockEntity entity
			&& entity.width() == 5 && entity.height() == 5, "the gate has no picture");
		site.put(site.owner, -2);
		h.assertTrue(site.isOpenAfterATick(), "closed for its own people");
		Alarm.raise(site.state, site.town.id);
		h.assertFalse(site.isOpenAfterATick(), "open in an alarm");
		h.succeed();
	}

	@GameTest(maxTicks = 200)
	public void citizensUseTheOpenGate(GameTestHelper h) {
		Site site = new Site(h, 8900, 19989);
		site.gatehouse();
		h.assertFalse(site.isOpenAfterATick(), "open with nobody near");
		site.citizenAt(-3);
		h.succeedWhen(() -> h.assertTrue(site.isOpenAfterATick(), "closed for a citizen"));
	}

	@GameTest
	public void anEnemyDamagesItAndTheOwnerTakesItAway(GameTestHelper h) {
		Site site = new Site(h, 8700, 19985);
		site.build(3, 3);
		h.assertFalse(site.dig(site.stranger), "a stranger breaks a block");
		h.assertValueEqual(site.gate().lost(), 0.0, "damage without a war");
		Wars.declare(site.state, site.enemy, site.kingdom, "test", 0);
		h.assertFalse(site.dig(site.stranger), "an enemy breaks one block");
		h.assertValueEqual(site.gate().lost(), GateKeeper.DAMAGE_OF_A_DIGGER, "damage by an enemy");
		site.dig(site.owner);
		h.assertTrue(Gates.of(site.state, site.town.id).isEmpty(), "the gate stays");
		h.assertValueEqual(site.gateBlocks(), 0L, "gate blocks");
		h.succeed();
	}
}
