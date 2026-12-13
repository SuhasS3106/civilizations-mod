package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class Fixture {
	static final int FLOOR_MIN = -4;
	static final int FLOOR_MAX = 44;
	static final int AIR_HEIGHT = 12;

	final GameTestHelper context;
	final ServerLevel level;
	final CivServer civ;
	final BlockPos base;
	final int floorY;
	final boolean remote;
	Village village;
	Kingdom kingdom;
	private int scanRadius = -1;

	Fixture(GameTestHelper context) {
		this(context, 0);
	}

	Fixture(GameTestHelper context, int offsetX) {
		this.context = context;
		this.level = context.getLevel();
		this.civ = CivServer.get(level.getServer());
		this.base = context.absolutePos(BlockPos.ZERO).offset(offsetX, 0, 0);
		this.floorY = base.getY() - 1;
		this.remote = offsetX != 0;
		forceChunks();
		for (int x = FLOOR_MIN; x <= FLOOR_MAX; x++) {
			for (int z = FLOOR_MIN; z <= FLOOR_MAX; z++) {
				level.setBlock(at(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 0; y < AIR_HEIGHT; y++) {
					level.setBlock(at(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
	}

	BlockPos at(int dx, int dy, int dz) {
		return base.offset(dx, dy, dz);
	}

	ServerPlayer player() {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(at(0, 0, 0)));
		return player;
	}

	Village rule(ServerPlayer player, int id, long treasury) {
		CivWorldState state = civ.state();
		village = new Village(id, "Test village " + id, new Pos(base.getX(), floorY + 1, base.getZ()), 1L);
		village.status = Village.Status.RULED;
		village.buildRadius = 40;
		village.treasury.deposit(treasury);
		kingdom = new Kingdom(id);
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		kingdom.villageIds.add(id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		civ.roads().clear();
		return village;
	}

	Village ruled(int id) {
		village = new Village(id, "Test village " + id, new Pos(base.getX(), floorY + 1, base.getZ()), 1L);
		village.status = Village.Status.RULED;
		village.buildRadius = 40;
		civ.state().villages.add(village);
		civ.roads().clear();
		return village;
	}

	void roadEast(int fromDx, int toDx, int dz) {
		for (int dx = fromDx; dx <= toDx; dx++) {
			level.setBlock(at(dx, -1, dz), Blocks.DIRT_PATH.defaultBlockState(), 2);
		}
	}

	void tickAlone() {
		java.util.List<Village> others = new java.util.ArrayList<>(civ.state().villages);
		others.remove(village);
		civ.state().villages.removeAll(others);
		try {
			WorldExecutor.tick(level.getServer());
		} finally {
			civ.state().villages.addAll(others);
		}
	}

	void forget() {
		if (scanRadius >= 0) {
			releaseScanArea();
		}
		if (village != null) {
			civ.state().villages.remove(village);
			civ.state().kingdoms.remove(kingdom);
		}
	}

	void forceScanArea() {
		scanRadius = village.buildRadius + WorldRoads.SCAN_MARGIN;
		for (int cx = (base.getX() - scanRadius) >> 4; cx <= (base.getX() + scanRadius) >> 4; cx++) {
			for (int cz = (base.getZ() - scanRadius) >> 4; cz <= (base.getZ() + scanRadius) >> 4; cz++) {
				ForcedChunks.force(level, cx, cz);
			}
		}
	}

	private void releaseScanArea() {
		for (int cx = (base.getX() - scanRadius) >> 4; cx <= (base.getX() + scanRadius) >> 4; cx++) {
			for (int cz = (base.getZ() - scanRadius) >> 4; cz <= (base.getZ() + scanRadius) >> 4; cz++) {
				ForcedChunks.release(level, cx, cz);
			}
		}
		scanRadius = -1;
	}

	private void forceChunks() {
		if (!remote) {
			return;
		}
		for (int cx = (base.getX() + FLOOR_MIN) >> 4; cx <= (base.getX() + FLOOR_MAX) >> 4; cx++) {
			for (int cz = (base.getZ() + FLOOR_MIN) >> 4; cz <= (base.getZ() + FLOOR_MAX) >> 4; cz++) {
				ForcedChunks.force(level, cx, cz);
			}
		}
	}
}
