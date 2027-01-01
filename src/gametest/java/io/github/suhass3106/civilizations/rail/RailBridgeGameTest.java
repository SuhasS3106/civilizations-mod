package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class RailBridgeGameTest {
	private static final int MIN_X = -2;
	private static final int MAX_X = 64;
	private static final int MAX_Z = 16;
	private static final int MAX_Y = 20;
	private static final int BANK = 4;
	private static final int RIVER_FROM = 20;
	private static final int RIVER_TO = 39;
	private static final int DECK_Y = 8;
	private static final int CLEAR_FROM = 9;
	private static final int CORE_FROM = 18;
	private static final int CORE_TO = 42;
	private static final int LANTERN_WAIT = 40;

	private static CivServer civ(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer());
	}

	private static void set(GameTestHelper h, int x, int y, int z, BlockState state) {
		h.getLevel().setBlock(h.absolutePos(BlockPos.ZERO).offset(x, y, z), state, 2);
	}

	private static BlockState at(GameTestHelper h, int x, int y, int z) {
		return h.getLevel().getBlockState(h.absolutePos(BlockPos.ZERO).offset(x, y, z));
	}

	private static void landAndRiver(GameTestHelper h) {
		BlockPos base = h.absolutePos(BlockPos.ZERO);
		for (int cx = (base.getX() + MIN_X - 4) >> 4; cx <= (base.getX() + MAX_X + 4) >> 4; cx++) {
			for (int cz = (base.getZ() - 4) >> 4; cz <= (base.getZ() + MAX_Z + 4) >> 4; cz++) {
				ForcedChunks.force(h.getLevel(), cx, cz);
			}
		}
		for (int x = MIN_X; x <= MAX_X; x++) {
			for (int z = 0; z <= MAX_Z; z++) {
				for (int y = 0; y <= MAX_Y; y++) {
					boolean river = x >= RIVER_FROM && x <= RIVER_TO && z > 0 && z < MAX_Z && y >= 1;
					BlockState state = y > BANK ? Blocks.AIR.defaultBlockState()
						: river ? Blocks.WATER.defaultBlockState() : Blocks.STONE.defaultBlockState();
					set(h, x, y, z, state);
				}
			}
		}
	}

	private static void clearAll(GameTestHelper h) {
		for (int x = MIN_X; x <= MAX_X; x++) {
			for (int z = 0; z <= MAX_Z; z++) {
				for (int y = MAX_Y; y >= 0; y--) {
					set(h, x, y, z, Blocks.AIR.defaultBlockState());
				}
			}
		}
	}

	private static RailEdge bridgeLine(GameTestHelper h) {
		BlockPos base = h.absolutePos(BlockPos.ZERO);
		double trackY = base.getY() + DECK_Y + 1.0;
		RailNetwork network = civ(h).state().rail;
		RailEdge edge = new RailEdge(network.newId(), EdgeKind.MAIN, -1, -1, List.of(CubicBezier3D.line(
			new Vec3d(base.getX() + 2, trackY, base.getZ() + 8.5),
			new Vec3d(base.getX() + 62, trackY, base.getZ() + 8.5))));
		edge.bridges = List.of(new BridgeSpan(12, 44, CardinalDir.EAST, base.getZ() + 8, BridgeStyle.CANTILEVER));
		edge.status = EdgeStatus.BUILDING;
		edge.builtDistance = edge.length();
		ChunkIndex.reindex(edge);
		return edge;
	}

	private static List<BlockPos> lanterns(GameTestHelper h) {
		List<BlockPos> found = new ArrayList<>();
		for (int x = CORE_FROM; x <= CORE_TO; x++) {
			for (int z = 0; z <= MAX_Z; z++) {
				for (int y = 0; y <= MAX_Y; y++) {
					if (at(h, x, y, z).is(Blocks.LANTERN)) {
						found.add(new BlockPos(x, y, z));
					}
				}
			}
		}
		return found;
	}

	private static void assertClearSpace(GameTestHelper h) {
		for (int x = CORE_FROM; x <= CORE_TO; x++) {
			for (int z = 6; z <= 10; z++) {
				for (int y = CLEAR_FROM; y < CLEAR_FROM + 4; y++) {
					BlockState state = at(h, x, y, z);
					h.assertTrue(state.getFluidState().isEmpty(), "fluid at " + x + "," + y + "," + z);
					h.assertTrue(state.isAir() || state.is(Blocks.LANTERN),
						"not clear at " + x + "," + y + "," + z + ": " + state);
				}
			}
		}
	}

	@GameTest(environment = "civilizations:rail_bridge", setupTicks = 0, maxTicks = 2400)
	public void straightRiverGetsACantileverBridge(GameTestHelper h) {
		landAndRiver(h);
		RailEdge edge = bridgeLine(h);
		civ(h).state().rail.edges.add(edge);
		TestCleanup.onFinish(h, () -> {
			civ(h).state().rail.edges.remove(edge);
			civ(h).railWorkQueue().removeEdge(edge.id);
			clearAll(h);
		});
		List<BlockPos> hung = new ArrayList<>();
		AABB box = new AABB(h.absolutePos(new BlockPos(MIN_X, 0, 0)))
			.minmax(new AABB(h.absolutePos(new BlockPos(MAX_X, MAX_Y, MAX_Z)))).inflate(1);
		h.startSequence()
			.thenWaitUntil(() -> {
				h.assertFalse(at(h, 30, DECK_Y, 8).isAir(), "no deck yet: " + edge.status + " " + edge.blockedAt);
				h.assertFalse(civ(h).railWorkQueue().hasEdge(edge.id), "work queue not drained: " + edge.status);
			})
			.thenExecute(() -> {
				assertClearSpace(h);
				hung.addAll(lanterns(h));
				h.assertFalse(hung.isEmpty(), "no hanging lantern on the bridge");
			})
			.thenExecuteAfter(LANTERN_WAIT, () -> {
				for (BlockPos pos : hung) {
					h.assertTrue(at(h, pos.getX(), pos.getY(), pos.getZ()).is(Blocks.LANTERN), "lantern fell at " + pos);
				}
				List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, box);
				h.assertTrue(items.isEmpty(), "item entity in the area: " + items.stream()
					.map(i -> i.getItem() + " at " + h.relativePos(i.blockPosition())).toList());
			})
			.thenExecute(() -> {
				edge.status = EdgeStatus.ACTIVE;
				set(h, 30, DECK_Y, 8, Blocks.AIR.defaultBlockState());
				set(h, 30, DECK_Y, 5, Blocks.AIR.defaultBlockState());
				h.assertTrue(RailMaintenance.hit(civ(h).state(), RailEdge.NONE, edge.spline().sampleAt(28), 2),
					"the bridge took no damage");
			})
			.thenWaitUntil(() -> {
				h.assertTrue(edge.gaps.isEmpty(), "the bridge is closed");
				h.assertFalse(at(h, 30, DECK_Y, 8).isAir(), "the bed is missing");
				h.assertFalse(at(h, 30, DECK_Y, 5).isAir(), "the walkway is missing");
			})
			.thenSucceed();
	}
}
