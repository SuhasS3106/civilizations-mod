package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class RemoteViewGameTest {
	private static final double FAR_X = 280.0;
	private static final int BODY_TICKS = 100;
	private static final int AFTER_SPAWN_GRACE = 65;

	private static ArmorStand spawnEye(GameTestHelper h, ServerPlayer player, double dx) {
		ServerLevel level = h.getLevel();
		ArmorStand eye = new ArmorStand(level, player.getX() + dx, player.getY() + 10.0, player.getZ());
		eye.setNoGravity(true);
		level.addFreshEntity(eye);
		TestCleanup.onFinish(h, () -> {
			RemoteView.end(player, RemoteView.End.LEFT);
			if (!eye.isRemoved()) {
				eye.discard();
			}
		});
		return eye;
	}

	@GameTest(maxTicks = 120)
	public void theBodyDoesNotMove(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		Vec3 start = h.absoluteVec(new Vec3(4.5, 1, 4.5));
		player.setPos(start);
		ArmorStand eye = spawnEye(h, player, FAR_X);
		h.assertTrue(RemoteView.start(player, eye), "remote view started");
		h.runAtTickTime(BODY_TICKS, () -> {
			h.assertTrue(player.position().distanceTo(start) < 0.01, "body stayed at start");
			h.succeed();
		});
	}

	@GameTest
	public void theLandAroundTheEyeIsTracked(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		Vec3 start = h.absoluteVec(new Vec3(4.5, 1, 4.5));
		player.setPos(start);
		ArmorStand eye = spawnEye(h, player, FAR_X);
		ChunkPos eyeChunk = eye.chunkPosition();
		h.assertTrue(RemoteView.start(player, eye), "remote view started");
		h.runAfterDelay(2, () -> {
			ChunkMap map = h.getLevel().getChunkSource().chunkMap;
			h.assertTrue(map.isChunkTracked(player, eyeChunk.x(), eyeChunk.z()), "eye chunk is tracked");
			h.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void entitiesNearTheEyeAreTracked(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		Vec3 start = h.absoluteVec(new Vec3(4.5, 1, 4.5));
		player.setPos(start);
		ArmorStand eye = spawnEye(h, player, FAR_X);
		h.assertTrue(RemoteView.start(player, eye), "remote view started");
		h.getLevel().getChunk(eye.chunkPosition().x(), eye.chunkPosition().z());
		ArmorStand nearby = new ArmorStand(h.getLevel(), eye.getX() + 2.0, eye.getY(), eye.getZ());
		nearby.setNoGravity(true);
		h.getLevel().addFreshEntity(nearby);
		TestCleanup.onFinish(h, nearby::discard);
		h.runAtTickTime(25, () -> {
			boolean chunkTracked = h.getLevel().getChunkSource().chunkMap.isChunkTracked(player, nearby.chunkPosition().x(), nearby.chunkPosition().z());
			boolean on = RemoteView.isOn(player);
			int trackers = PlayerLookup.tracking(nearby).size();
			h.assertTrue(PlayerLookup.tracking(nearby).contains(player),
				"entity near eye is tracked: on=" + on + " chunkTracked=" + chunkTracked + " trackers=" + trackers + " inLevel=" + (h.getLevel().getEntity(nearby.getId()) != null));
			h.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void damageEndsTheView(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 start = h.absoluteVec(new Vec3(4.5, 1, 4.5));
		player.setPos(start);
		ArmorStand eye = spawnEye(h, player, FAR_X);
		h.assertTrue(RemoteView.start(player, eye), "remote view started");
		h.runAtTickTime(AFTER_SPAWN_GRACE, () -> {
			player.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 2.0F);
			h.assertFalse(RemoteView.isOn(player), "damage ended remote view");
			h.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void deathEndsTheView(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 start = h.absoluteVec(new Vec3(4.5, 1, 4.5));
		player.setPos(start);
		ArmorStand eye = spawnEye(h, player, FAR_X);
		h.assertTrue(RemoteView.start(player, eye), "remote view started");
		h.runAtTickTime(AFTER_SPAWN_GRACE, () -> {
			player.hurtServer(h.getLevel(), h.getLevel().damageSources().genericKill(), 1000.0F);
			h.assertFalse(RemoteView.isOn(player), "death ended remote view");
			h.succeed();
		});
	}

	@GameTest
	public void theLandOfTheBodyComesBack(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		Vec3 start = h.absoluteVec(new Vec3(4.5, 1, 4.5));
		player.setPos(start);
		ChunkPos bodyChunk = player.chunkPosition();
		ArmorStand eye = spawnEye(h, player, FAR_X);
		h.assertTrue(RemoteView.start(player, eye), "remote view started");
		h.runAfterDelay(2, () -> {
			RemoteView.end(player, RemoteView.End.KEY);
			h.runAfterDelay(2, () -> {
				ChunkMap map = h.getLevel().getChunkSource().chunkMap;
				h.assertTrue(map.isChunkTracked(player, bodyChunk.x(), bodyChunk.z()), "body chunk tracked again");
				h.succeed();
			});
		});
	}

	@GameTest
	public void motionPacketsOfTheBodyAreIgnored(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		Vec3 start = h.absoluteVec(new Vec3(4.5, 1, 4.5));
		player.setPos(start);
		ArmorStand eye = spawnEye(h, player, FAR_X);
		h.assertTrue(RemoteView.start(player, eye), "remote view started");
		player.connection.handleMovePlayer(
			new ServerboundMovePlayerPacket.Pos(start.x + 3.0, start.y, start.z, true, false));
		h.assertTrue(player.position().distanceTo(start) < 0.01, "body move packet ignored");
		h.succeed();
	}
}
