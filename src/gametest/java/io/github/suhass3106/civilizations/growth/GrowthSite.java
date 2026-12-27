package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class GrowthSite {
	public static final int RADIUS = 20;
	public static final int FORCE = RADIUS + 12;

	public final ServerLevel level;
	public final CivServer civ;
	public final BlockPos base;
	public final int floorY;
	public final Village village;

	public GrowthSite(GameTestHelper context, int id, long treasury) {
		this(context, id, treasury, 0);
	}

	public GrowthSite(GameTestHelper context, int id, long treasury, int offsetX) {
		this.level = context.getLevel();
		this.civ = CivServer.get(level.getServer());
		this.base = context.absolutePos(BlockPos.ZERO).offset(offsetX, 0, 0);
		this.floorY = base.getY() - 1;
		for (int cx = (base.getX() - FORCE) >> 4; cx <= (base.getX() + FORCE) >> 4; cx++) {
			for (int cz = (base.getZ() - FORCE) >> 4; cz <= (base.getZ() + FORCE) >> 4; cz++) {
				ForcedChunks.force(level, cx, cz);
			}
		}
		for (int x = -FORCE; x <= FORCE; x++) {
			for (int z = -FORCE; z <= FORCE; z++) {
				level.setBlock(base.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 0; y < 12; y++) {
					level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
		village = new Village(id, "Growth " + id, new Pos(base.getX(), floorY + 1, base.getZ()), 1L);
		village.buildRadius = RADIUS;
		village.autoGrowth = true;
		village.treasury.deposit(treasury);
		village.stockpile.add(Goods.WOOD, 100);
		village.buildings.add(new Building(village.newId(), Building.TOWN_HALL, 1,
			new Pos(base.getX(), floorY, base.getZ()), 0, Set.of(), 0, 0));
		TestKingdoms.ruled(civ.state(), village);
		civ.roads().clear();
	}

	public void road(int fromDx, int toDx) {
		for (int dx = fromDx; dx <= toDx; dx++) {
			level.setBlock(base.offset(dx, -1, 0), Blocks.DIRT_PATH.defaultBlockState(), 2);
		}
		civ.roads().clear();
	}

	public Set<Pos> roadBlocks(int fromDx, int toDx) {
		Set<Pos> blocks = new HashSet<>();
		for (int dx = fromDx; dx <= toDx; dx++) {
			blocks.add(new Pos(base.getX() + dx, floorY, base.getZ()));
		}
		return blocks;
	}

	public void close() {
		TestKingdoms.remove(civ.state(), village);
		civ.roads().clear();
	}
}
