package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;

public final class ExecutorGameTest {
	private static final int REMOTE = 400;
	private static final int CHUNK_SETTLE_TICKS = 20;
	private static final String AIR = "minecraft:air";
	private static final String STONE = "minecraft:stone";

	private static Pos pos(BlockPos p) {
		return new Pos(p.getX(), p.getY(), p.getZ());
	}

	private static WorkItem place(BlockPos p, String block) {
		return new WorkItem(WorkKind.PLACE, pos(p), block, 1);
	}

	@GameTest(setupTicks = 0, maxTicks = 200)
	public void clearsLevelsAndBuildsSmallSite(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		Village village = fixture.ruled(9121);
		int y = fixture.floorY;
		BlockPos poppy = fixture.at(9, 0, 10).atY(y + 1);
		fixture.level.setBlock(poppy.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
		fixture.level.setBlock(poppy, Blocks.POPPY.defaultBlockState(), 2);
		for (int dy = 1; dy <= 2; dy++) {
			fixture.level.setBlock(fixture.at(10, 0, 10).atY(y + dy), Blocks.DIRT.defaultBlockState(), 2);
		}
		fixture.level.setBlock(fixture.at(12, 0, 12).atY(y), Blocks.AIR.defaultBlockState(), 2);

		Set<Pos> footprint = new HashSet<>();
		Map<Pos, String> blocks = new HashMap<>();
		for (int x = 10; x <= 12; x++) {
			for (int z = 10; z <= 12; z++) {
				Pos column = pos(fixture.at(x, 0, z).atY(y));
				footprint.add(column);
				blocks.put(column, STONE);
			}
		}
		Pos torch = pos(fixture.at(11, 0, 11).atY(y + 1));
		blocks.put(torch, "minecraft:torch");
		Pos entrance = pos(fixture.at(11, 0, 10).atY(y + 1));
		PlacedTemplate site = new PlacedTemplate(blocks, footprint, entrance, Optional.empty());
		BuildingDefinition definition = new BuildingDefinition("civilizations:house", "housing",
			List.of(new LevelDefinition("civilizations:house/level_1", List.of(), List.of(), Effects.NONE)), 1);
		Set<Pos> network = Set.of(pos(fixture.at(11, 0, 9).atY(y)));
		ConstructionOrders.Result result = ConstructionOrders.build(village, definition, 1, site,
			pos(fixture.at(10, 0, 10).atY(y)), 0, network, false, b -> Map.of(), new WorldTerrain(fixture.level),
			fixture.civ.config());
		ConstructionOrders.Ordered ordered = (ConstructionOrders.Ordered) result;
		fixture.civ.simulation().finishJob(village, ordered.jobIds().get(0));

		context.succeedWhen(() -> {
			context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
			context.assertTrue(fixture.level.getBlockState(poppy).isAir(), "poppy cleared");
			context.assertTrue(village.stockpile.counts().getOrDefault("minecraft:poppy", 0L) == 1L, "stockpile " + village.stockpile.counts() + " cap " + village.stockpile.capacity());
			context.assertValueEqual(village.stockpile.counts().get("minecraft:dirt"), 2L, "dirt in the stockpile");
			for (Pos column : footprint) {
				context.assertTrue(fixture.level.getBlockState(new BlockPos(column.x(), y, column.z())).is(Blocks.STONE),
					"floor at " + column);
				context.assertTrue(fixture.level.getBlockState(new BlockPos(column.x(), y + 2, column.z())).isAir(),
					"air above " + column);
			}
			context.assertTrue(fixture.level.getBlockState(new BlockPos(torch.x(), torch.y(), torch.z())).is(Blocks.TORCH),
				"torch placed");
			fixture.forget();
		});
	}

	@GameTest(setupTicks = 0)
	public void catchUpRespectsBudget(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		Village village = fixture.ruled(9122);
		for (int i = 0; i < 200; i++) {
			village.backlog.add(place(fixture.at(10 + i % 20, 0, 10 + i / 20).atY(fixture.floorY + 1), STONE));
		}
		var server = context.getLevel().getServer();
		WorldExecutor.tick(server);
		context.assertValueEqual(village.backlog.size(), 136, "backlog after one tick");
		for (int i = 0; i < 3; i++) {
			WorldExecutor.tick(server);
		}
		context.assertValueEqual(village.backlog.size(), 0, "backlog after four ticks");
		fixture.forget();
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void unloadedChunkWaits(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		Village village = fixture.ruled(9123);
		BlockPos away = fixture.at(5000, 0, 0).atY(fixture.floorY + 1);
		village.backlog.add(place(away, STONE));
		for (int i = 0; i < 5; i++) {
			village.backlog.add(place(fixture.at(10 + i, 0, 10).atY(fixture.floorY + 1), STONE));
		}
		context.runAfterDelay(10, () -> {
			context.assertValueEqual(village.backlog.size(), 6, "backlog after 10 ticks");
			context.assertTrue(fixture.level.getChunkSource().getChunkNow(away.getX() >> 4, away.getZ() >> 4) == null,
				"the far chunk stays unloaded");
			fixture.forget();
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 100)
	public void containerItemsDropBeforeReplacement(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9124);
			BlockPos chest = fixture.at(10, 0, 10).atY(fixture.floorY + 1);
			fixture.level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
			((ChestBlockEntity) fixture.level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 5));
			village.backlog.add(place(chest, STONE));
			WorldExecutor.tick(context.getLevel().getServer());
			context.assertTrue(fixture.level.getBlockState(chest).is(Blocks.STONE), "stone placed");
			int diamonds = fixture.level.getEntitiesOfClass(ItemEntity.class, new AABB(chest).inflate(3)).stream()
				.filter(e -> e.getItem().is(Items.DIAMOND))
				.mapToInt(e -> e.getItem().getCount())
				.sum();
			context.assertValueEqual(diamonds, 5, "diamonds on the ground");
			fixture.forget();
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0)
	public void clearSkipsAPlayersBlock(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		Village village = fixture.ruled(9125);
		BlockPos spot = fixture.at(10, 0, 10).atY(fixture.floorY + 1);
		fixture.level.setBlock(spot, Blocks.CHEST.defaultBlockState(), 3);
		village.backlog.add(new WorkItem(WorkKind.CLEAR, pos(spot), AIR, "minecraft:poppy", 1));
		WorldExecutor.tick(context.getLevel().getServer());
		context.assertTrue(fixture.level.getBlockState(spot).is(Blocks.CHEST), "the chest stays");
		context.assertValueEqual(village.backlog.size(), 0, "backlog");
		context.assertValueEqual(village.stockpile.total(), 0L, "stockpile");
		fixture.forget();
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void doorAndBedHalvesSurvive(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		Village village = fixture.ruled(9126);
		int y = fixture.floorY + 1;
		BlockPos door = fixture.at(10, 0, 10).atY(y);
		BlockPos foot = fixture.at(14, 0, 10).atY(y);
		String doorState = "minecraft:oak_door[facing=north,hinge=left,open=false,powered=false,half=";
		String bedState = "minecraft:red_bed[facing=north,occupied=false,part=";
		village.backlog.addAll(List.of(
			place(door, doorState + "lower]"),
			place(door.above(), doorState + "upper]"),
			place(foot, bedState + "foot]"),
			place(foot.north(), bedState + "head]")));
		WorldExecutor.tick(context.getLevel().getServer());
		context.assertTrue(fixture.level.getBlockState(door).getBlock() instanceof DoorBlock, "lower door half");
		context.assertTrue(fixture.level.getBlockState(door.above()).getBlock() instanceof DoorBlock, "upper door half");
		context.assertTrue(fixture.level.getBlockState(foot).getBlock() instanceof BedBlock, "bed foot");
		context.assertTrue(fixture.level.getBlockState(foot.north()).getBlock() instanceof BedBlock, "bed head");
		fixture.forget();
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void brokenBlockGivesNoCredit(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		Village village = fixture.ruled(9127);
		BlockPos log = fixture.at(10, 0, 10).atY(fixture.floorY + 1);
		village.backlog.add(new WorkItem(WorkKind.CLEAR, pos(log), AIR, "minecraft:oak_log[axis=y]", 1));
		WorldExecutor.tick(context.getLevel().getServer());
		context.assertValueEqual(village.stockpile.total(), 0L, "stockpile");
		fixture.forget();
		context.succeed();
	}
}
