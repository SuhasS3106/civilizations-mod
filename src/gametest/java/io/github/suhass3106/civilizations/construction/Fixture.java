package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class Fixture {
	static final int FLOOR_MIN = -4;
	static final int FLOOR_MAX = 44;
	static final int AIR_HEIGHT = 12;
	private static final int FENCE_HEIGHT = 2;

	final GameTestHelper context;
	final ServerLevel level;
	final CivServer civ;
	final BlockPos base;
	final int floorY;
	final boolean remote;
	Village village;
	Kingdom kingdom;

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
		TestCleanup.onFinish(context, this::forget);
	}

	static Fixture fenced(GameTestHelper context, int offsetX) {
		Fixture fixture = new Fixture(context, offsetX);
		fixture.fenceTheFloor();
		return fixture;
	}

	private void fenceTheFloor() {
		for (int along = FLOOR_MIN - 1; along <= FLOOR_MAX + 1; along++) {
			for (int y = 0; y < FENCE_HEIGHT; y++) {
				fence(at(along, y, FLOOR_MIN - 1));
				fence(at(along, y, FLOOR_MAX + 1));
				fence(at(FLOOR_MIN - 1, y, along));
				fence(at(FLOOR_MAX + 1, y, along));
			}
		}
	}

	private void fence(BlockPos pos) {
		level.setBlock(pos, Blocks.BARRIER.defaultBlockState(), 2);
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

	private static final long WOOD = 100;

	Village rule(ServerPlayer player, int id, long treasury) {
		village = new Village(id, "Test village " + id, new Pos(base.getX(), floorY + 1, base.getZ()), 1L);
		village.buildRadius = 40;
		village.treasury.deposit(treasury);
		village.stockpile.add(Goods.WOOD, Math.min(treasury, WOOD));
		kingdom = TestKingdoms.ruled(civ.state(), village, new PlayerRef(player.getUUID()));
		civ.roads().clear();
		return village;
	}

	Village ruled(int id) {
		village = new Village(id, "Test village " + id, new Pos(base.getX(), floorY + 1, base.getZ()), 1L);
		village.buildRadius = 40;
		kingdom = TestKingdoms.ruled(civ.state(), village);
		civ.roads().clear();
		return village;
	}

	void roadEast(int fromDx, int toDx, int dz) {
		for (int dx = fromDx; dx <= toDx; dx++) {
			level.setBlock(at(dx, -1, dz), Blocks.DIRT_PATH.defaultBlockState(), 2);
		}
	}

	void roadSouth(int dx, int fromDz, int toDz) {
		for (int dz = fromDz; dz <= toDz; dz++) {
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
		if (village != null) {
			village.citizens.forEach(citizen -> civ.bodies().body(village.id, citizen.id).ifPresent(Entity::discard));
			civ.siteClaims().remove(village.id);
			TestKingdoms.remove(civ.state(), village);
		}
	}

	void forceScanArea() {
		int scanRadius = village.buildRadius + WorldRoads.SCAN_MARGIN;
		for (int cx = (base.getX() - scanRadius) >> 4; cx <= (base.getX() + scanRadius) >> 4; cx++) {
			for (int cz = (base.getZ() - scanRadius) >> 4; cz <= (base.getZ() + scanRadius) >> 4; cz++) {
				ForcedChunks.force(level, cx, cz);
			}
		}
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
