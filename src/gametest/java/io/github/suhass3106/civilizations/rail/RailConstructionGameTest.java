package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.LayerBlock;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import io.github.suhass3106.civilizations.sim.rail.build.RailVoxelizer;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class RailConstructionGameTest {
	private static final int WAIT = 100;
	private static final int CLEAR_HEIGHT = RailVoxelizer.CLEARANCE + 4;

	private static CivServer civ(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer());
	}

	private static BlockPos base(GameTestHelper h) {
		return h.absolutePos(BlockPos.ZERO);
	}

	private static void floor(GameTestHelper h) {
		BlockPos base = base(h);
		for (int cx = (base.getX() - 4) >> 4; cx <= (base.getX() + 22) >> 4; cx++) {
			for (int cz = (base.getZ() - 4) >> 4; cz <= (base.getZ() + 22) >> 4; cz++) {
				ForcedChunks.force(h.getLevel(), cx, cz);
			}
		}
		for (int x = -4; x <= 22; x++) {
			for (int z = -4; z <= 22; z++) {
				h.getLevel().setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 1; y <= CLEAR_HEIGHT; y++) {
					h.getLevel().setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
	}

	private static void clearBox(GameTestHelper h, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
		BlockPos base = base(h);
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				for (int y = maxY; y >= minY; y--) {
					h.getLevel().setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
	}

	private static RailEdge line(GameTestHelper h, EdgeKind kind) {
		BlockPos base = base(h);
		double y = base.getY() + 1.3;
		Vec3d from = new Vec3d(base.getX() + 2, y, base.getZ() + 8.5);
		Vec3d to = new Vec3d(base.getX() + 16, y, base.getZ() + 8.5);
		RailNetwork network = civ(h).state().rail;
		RailEdge edge = new RailEdge(network.newId(), kind, -1, -1, List.of(CubicBezier3D.line(from, to)));
		edge.status = EdgeStatus.BUILDING;
		edge.builtDistance = edge.length();
		ChunkIndex.reindex(edge);
		return edge;
	}

	private static BlockPos bedAt(GameTestHelper h, int dx) {
		return base(h).offset(dx, 1, 8);
	}

	private static void finish(RailEdge edge) {
		for (int entry = 0; entry < edge.chunkIndex.size(); entry++) {
			edge.stampedTo.put(entry, edge.chunkIndex.get(entry).sMax());
		}
	}

	private static void remove(GameTestHelper h, RailEdge edge) {
		civ(h).state().rail.edges.remove(edge);
		civ(h).state().rail.retiredThroats.remove(edge);
		civ(h).railWorkQueue().removeEdge(edge.id);
	}

	private static boolean ballast(BlockState state) {
		return state.is(CivBlocks.BALLAST_LAYER);
	}

	private static void markLoaded(GameTestHelper h, RailEdge edge) {
		edge.chunkIndex.stream().map(ChunkSpan::chunk).forEach(civ(h).railLoadedChunks()::add);
	}

	@GameTest(environment = "civilizations:rail_stamp", setupTicks = 0, maxTicks = 200)
	public void builtWindowIsStampedInALoadedChunkWithNoPlayerNear(GameTestHelper h) {
		floor(h);
		RailEdge edge = line(h, EdgeKind.MAIN);
		civ(h).state().rail.edges.add(edge);
		h.runAfterDelay(WAIT, () -> {
			try {
				h.assertTrue(ballast(h.getLevel().getBlockState(bedAt(h, 8))), "no ballast on the bed: " + edge.status + " " + edge.blockedAt + " " + edge.stampedTo + " queued " + civ(h).railWorkQueue().hasEdge(edge.id));
				for (int entry = 0; entry < edge.chunkIndex.size(); entry++) {
					double expected = Math.min(edge.builtDistance, edge.chunkIndex.get(entry).sMax());
					h.assertTrue(Math.abs(edge.stampedTo.getOrDefault(entry, -1.0) - expected) < 1e-9,
						"entry " + entry + " is not stamped");
				}
			} finally {
				remove(h, edge);
				clearBox(h, -2, 32, 0, 14, 0, 16);
			}
			h.succeed();
		});
	}

	@GameTest(environment = "civilizations:rail_finished", setupTicks = 0, maxTicks = 200)
	public void finishedEntryIsNotVoxelizedAgain(GameTestHelper h) {
		floor(h);
		RailEdge edge = line(h, EdgeKind.MAIN);
		finish(edge);
		edge.status = EdgeStatus.ACTIVE;
		BlockPos dug = base(h).offset(8, 0, 12);
		h.getLevel().setBlock(dug, Blocks.AIR.defaultBlockState(), 2);
		civ(h).state().rail.edges.add(edge);
		markLoaded(h, edge);
		try {
			RailConstructionService.tick(h.getLevel().getServer());
			for (int entry = 0; entry < edge.chunkIndex.size(); entry++) {
				Bucket bucket = civ(h).railWorkQueue().bucket(edge.id, entry).orElseThrow();
				h.assertTrue(bucket.repair(), "a finished entry was stamped again");
				h.assertTrue(bucket.items().stream().allMatch(i -> i.targetBlock().startsWith(RailVoxelizer.BALLAST)),
					"a repair item is not a bed block");
			}
		} finally {
			remove(h, edge);
		}
		h.succeed();
	}

	@GameTest(environment = "civilizations:rail_repair", setupTicks = 0, maxTicks = 200)
	public void brokenBedIsRepaired(GameTestHelper h) {
		floor(h);
		RailEdge edge = line(h, EdgeKind.MAIN);
		finish(edge);
		edge.status = EdgeStatus.ACTIVE;
		civ(h).state().rail.edges.add(edge);
		h.getLevel().setBlock(bedAt(h, 8), Blocks.AIR.defaultBlockState(), 2);
		markLoaded(h, edge);
		h.runAfterDelay(WAIT, () -> {
			try {
				h.assertTrue(ballast(h.getLevel().getBlockState(bedAt(h, 8))), "the bed is not repaired");
			} finally {
				remove(h, edge);
				clearBox(h, -2, 32, 0, 14, 0, 16);
			}
			h.succeed();
		});
	}

	@GameTest(environment = "civilizations:rail_blocked", setupTicks = 0, maxTicks = 300)
	public void chestGivesBlockedAndResumeWorksAfterItIsGone(GameTestHelper h) {
		floor(h);
		RailEdge edge = line(h, EdgeKind.MAIN);
		BlockPos chest = base(h).offset(8, 2, 8);
		h.getLevel().setBlock(chest, Blocks.CHEST.defaultBlockState(), 2);
		civ(h).state().rail.edges.add(edge);
		h.runAfterDelay(WAIT, () -> {
			h.assertTrue(edge.status == EdgeStatus.BLOCKED, "the chest does not block the line");
			h.assertTrue(new Pos(chest.getX(), chest.getY(), chest.getZ()).equals(edge.blockedAt), "wrong blocked place");
			h.assertTrue(h.getLevel().getBlockState(chest).is(Blocks.CHEST), "the chest was removed");
			h.getLevel().setBlock(chest, Blocks.AIR.defaultBlockState(), 2);
			civ(h).railResumes().add(edge.id);
		});
		h.runAfterDelay(WAIT * 2, () -> {
			try {
				h.assertTrue(edge.status != EdgeStatus.BLOCKED, "resume does not unblock the line");
				h.assertTrue(edge.blockedAt == null, "the blocked place is kept");
			} finally {
				remove(h, edge);
				clearBox(h, -2, 32, 0, 14, 0, 16);
			}
			h.succeed();
		});
	}

	@GameTest(environment = "civilizations:rail_retire", setupTicks = 0, maxTicks = 300, manualOnly = true)
	public void retiredThroatBedIsRemoved(GameTestHelper h) {
		floor(h);
		RailEdge edge = line(h, EdgeKind.THROAT);
		BlockPos bed = bedAt(h, 8);
		h.getLevel().setBlock(bed, CivBlocks.BALLAST_LAYER.defaultBlockState().setValue(LayerBlock.LAYERS, 5), 2);
		civ(h).state().rail.retiredThroats.add(edge);
		h.runAfterDelay(WAIT * 2, () -> {
			try {
				h.assertTrue(h.getLevel().getBlockState(bed).isAir(), "the old bed is still there");
				h.assertFalse(civ(h).state().rail.retiredThroats.contains(edge), "the retired throat is kept");
			} finally {
				remove(h, edge);
				clearBox(h, -2, 32, 0, 14, 0, 16);
			}
			h.succeed();
		});
	}

	@GameTest(environment = "civilizations:rail_fluids", setupTicks = 0, maxTicks = 400)
	public void tunnelThroughLavaAndWaterKeepsFluidOut(GameTestHelper h) {
		BlockPos base = base(h);
		for (int cx = (base.getX() - 4) >> 4; cx <= (base.getX() + 34) >> 4; cx++) {
			for (int cz = (base.getZ() - 4) >> 4; cz <= (base.getZ() + 20) >> 4; cz++) {
				ForcedChunks.force(h.getLevel(), cx, cz);
			}
		}
		for (int x = -2; x <= 32; x++) {
			for (int z = 0; z <= 16; z++) {
				for (int y = 0; y <= 14; y++) {
					h.getLevel().setBlock(base.offset(x, y, z), Blocks.STONE.defaultBlockState(), 2);
				}
			}
		}
		for (int x = 8; x <= 13; x++) {
			for (int z = 4; z <= 12; z++) {
				for (int y = 2; y <= 10; y++) {
					h.getLevel().setBlock(base.offset(x, y, z), Blocks.LAVA.defaultBlockState(), 2);
				}
			}
		}
		for (int x = 17; x <= 22; x++) {
			for (int z = 4; z <= 12; z++) {
				for (int y = 2; y <= 10; y++) {
					h.getLevel().setBlock(base.offset(x, y, z), Blocks.WATER.defaultBlockState(), 2);
				}
			}
		}
		RailNetwork network = civ(h).state().rail;
		double trackY = base.getY() + 3.0;
		RailEdge edge = new RailEdge(network.newId(), EdgeKind.MAIN, -1, -1, List.of(CubicBezier3D.line(
			new Vec3d(base.getX() + 2, trackY, base.getZ() + 8.5),
			new Vec3d(base.getX() + 28, trackY, base.getZ() + 8.5))));
		edge.status = EdgeStatus.BUILDING;
		edge.builtDistance = edge.length();
		ChunkIndex.reindex(edge);
		civ(h).state().rail.edges.add(edge);
		h.runAfterDelay(240, () -> {
			try {
				h.assertFalse(civ(h).railWorkQueue().hasEdge(edge.id), "work queue not drained: " + edge.status);
				for (int x = 6; x <= 24; x++) {
					for (int z = 7; z <= 9; z++) {
						for (int y = 3; y <= 6; y++) {
							BlockPos pos = base.offset(x, y, z);
							BlockState state = h.getLevel().getBlockState(pos);
							h.assertTrue(state.getFluidState().isEmpty(),
								"fluid in tunnel at " + x + "," + y + "," + z + ": " + state);
						}
					}
				}
			} finally {
				remove(h, edge);
				clearBox(h, -2, 32, 0, 14, 0, 16);
			}
			h.succeed();
		});
	}
}
