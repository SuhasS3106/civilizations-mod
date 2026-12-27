package io.github.suhass3106.civilizations.military.news;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TelegraphPolesGameTest {
	@GameTest(maxTicks = 60)
	public void polesArePlacedInLoadedChunksWithoutLoadingUnloadedChunks(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		CivWorldState state = CivServer.get(level.getServer()).state();
		BlockPos start = context.absolutePos(new BlockPos(1, 2, 1));
		BlockPos mid = start.offset(16, 0, 0);
		BlockPos end = start.offset(48, 0, 0);
		BlockPos farEnd = start.offset(1600, 0, 0);
		BlockPos farPole = start.offset(1584, 0, 0);
		context.assertTrue(level.isLoaded(mid), "mid chunk is loaded");
		context.assertFalse(level.isLoaded(farPole), "far chunk starts unloaded");

		int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mid.getX(), mid.getZ());
		BlockPos ground = new BlockPos(mid.getX(), surface, mid.getZ());
		BlockPos insulator = ground.above(6).north();
		level.setBlockAndUpdate(ground, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(ground.above(), Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(ground.above(2), Blocks.AIR.defaultBlockState());

		Village a = new Village(98801, "Alpha", new Pos(start.getX(), start.getY(), start.getZ()), 1L);
		a.buildings.add(new Building(1, Telegraph.OFFICE, 1, a.centre, 0, Set.of(a.centre), 0, 0, ""));
		Village b = new Village(98802, "Beta", new Pos(end.getX(), end.getY(), end.getZ()), 2L);
		b.buildings.add(new Building(2, Telegraph.OFFICE, 1, b.centre, 0, Set.of(b.centre), 0, 0, ""));
		Village c = new Village(98803, "Far", new Pos(farEnd.getX(), farEnd.getY(), farEnd.getZ()), 3L);
		c.buildings.add(new Building(3, Telegraph.OFFICE, 1, c.centre, 0, Set.of(c.centre), 0, 0, ""));
		Kingdom kingdom = new Kingdom(98801);
		kingdom.name = "Wireland";
		kingdom.capitalId = a.id;
		kingdom.villageIds.add(a.id);
		kingdom.villageIds.add(b.id);
		kingdom.villageIds.add(c.id);
		Link localLink = new Link(a.id, b.id, LinkKind.ROAD, LinkState.WORKING, 32);
		Link farLink = new Link(a.id, c.id, LinkKind.ROAD, LinkState.WORKING, 1600);

		state.villages.add(a);
		state.villages.add(b);
		state.villages.add(c);
		state.kingdoms.add(kingdom);
		state.links.add(localLink);
		state.links.add(farLink);

		context.runAfterDelay(25, () -> {
			try {
				context.assertTrue(level.getBlockState(ground).is(Blocks.COBBLESTONE_WALL), "pole base placed in loaded chunk");
				context.assertTrue(level.getBlockState(insulator).is(Blocks.END_ROD), "insulator placed across the line");
				context.assertTrue(level.getBlockState(ground.above(9)).is(BlockTags.LIGHTNING_RODS),"pole top placed");
				context.assertFalse(level.isLoaded(farPole), "unloaded chunk was not loaded or forced");
				TelegraphPoles.placeLoaded(level, state);
				TelegraphPoles.placeLoaded(level, state);
				context.assertTrue(level.getBlockState(ground.above(10)).isAir(), "no second pole on top of the pole");
				boolean secondPole = level.isLoaded(mid.offset(17, 0, 1)) && level.isLoaded(mid.offset(15, 0, -1));
				context.assertValueEqual(TelegraphPoles.placeLoaded(level, state).stream()
					.anyMatch(span -> span.from().equals(ground)), secondPole, "wire between two loaded poles");
				localLink.state = LinkState.BROKEN;
				farLink.state = LinkState.BROKEN;
				context.assertTrue(TelegraphPoles.placeLoaded(level, state).stream()
					.noneMatch(span -> span.from().equals(ground)), "a cut line has no wire");
				context.assertTrue(level.getBlockState(insulator).isAir(), "a cut line has no insulators on its pole");
				localLink.state = LinkState.WORKING;
				farLink.state = LinkState.WORKING;
				TelegraphPoles.placeLoaded(level, state);
				context.assertTrue(level.getBlockState(insulator).is(Blocks.END_ROD), "a repaired line has its insulators");
			} finally {
				state.links.remove(localLink);
				state.links.remove(farLink);
				state.kingdoms.remove(kingdom);
				state.villages.remove(a);
				state.villages.remove(b);
				state.villages.remove(c);
			}
			context.succeed();
		});
	}
}
