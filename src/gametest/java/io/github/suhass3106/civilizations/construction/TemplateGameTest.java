package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class TemplateGameTest {
	private static final List<String> SLICE_TEMPLATES = List.of(
		"civilizations:town_hall/level_1",
		"civilizations:town_hall/level_2",
		"civilizations:house/level_1",
		"civilizations:wheat_field/level_1",
		"civilizations:warehouse/level_1",
		"civilizations:train_station/level_1");
	private static final List<String> GROWING_BUILDINGS = List.of("town_hall", "warehouse", "train_station");
	private static final List<String> STAIR_ENTRANCE_BUILDINGS = List.of("warehouse", "train_station");
	private static final int TOWN_HALL_LEVELS = 5;

	private static Templates templates(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer()).templates();
	}

	private static Template load(GameTestHelper context, String id, int rotation) {
		return templates(context).get(id, rotation).orElseThrow(() -> new IllegalStateException("missing " + id));
	}

	private static long count(Template template, String prefix) {
		return template.blocks().values().stream().filter(b -> b.startsWith(prefix)).count();
	}

	private static boolean onEdge(Template template) {
		Pos column = new Pos(template.entrance().x(), 0, template.entrance().z());
		return template.footprint().contains(column)
			&& column.neighbours4().stream().anyMatch(n -> !template.footprint().contains(n));
	}

	@GameTest(setupTicks = 0)
	public void allSliceTemplatesLoad(GameTestHelper context) {
		for (String id : SLICE_TEMPLATES) {
			for (int rotation = 0; rotation < 4; rotation++) {
				Template template = load(context, id, rotation);
				context.assertTrue(!template.blocks().isEmpty(), id + " has blocks");
				if (rotation == 0) {
					context.assertValueEqual(template.entrance().y(), 1, id + " entrance layer");
				}
				context.assertTrue(onEdge(template), id + " rotation " + rotation + " entrance is on the footprint edge");
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void townHallHasLedger(GameTestHelper context) {
		for (int level = 1; level <= TOWN_HALL_LEVELS; level++) {
			String id = "civilizations:town_hall/level_" + level;
			Template template = load(context, id, 0);
			context.assertValueEqual(count(template, "minecraft:lectern"), 1L, id + " lecterns");
			Pos ledger = template.ledger().orElseThrow();
			context.assertTrue(template.blocks().get(ledger).startsWith("minecraft:lectern"), id + " ledger is the lectern");
		}
		context.assertTrue(load(context, "civilizations:house/level_1", 0).ledger().isEmpty(), "house has no ledger");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void level2ContainsLevel1ForEveryRotation(GameTestHelper context) {
		for (String building : GROWING_BUILDINGS) {
			for (int rotation = 0; rotation < 4; rotation++) {
				Template one = load(context, "civilizations:" + building + "/level_1", rotation);
				Template two = load(context, "civilizations:" + building + "/level_2", rotation);
				context.assertTrue(two.footprint().containsAll(one.footprint()),
					building + " footprint contained at rotation " + rotation);
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void stairEntrancesAreStairs(GameTestHelper context) {
		for (String building : STAIR_ENTRANCE_BUILDINGS) {
			for (int level = 1; level <= 5; level++) {
				String id = "civilizations:" + building + "/level_" + level;
				Template template = load(context, id, 0);
				context.assertTrue(template.blocks().getOrDefault(template.entrance(), "").contains("_stairs"),
					id + " entrance is a stair");
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void townHallEntrancesAreOpen(GameTestHelper context) {
		for (int level = 1; level <= TOWN_HALL_LEVELS; level++) {
			String id = "civilizations:town_hall/level_" + level;
			Template template = load(context, id, 0);
			Pos entrance = template.entrance();
			context.assertTrue(template.blocks().containsKey(entrance.offset(0, -1, 0)), id + " entrance has ground");
			context.assertTrue(!template.blocks().containsKey(entrance), id + " entrance is free at the feet");
			context.assertTrue(!template.blocks().containsKey(entrance.offset(0, 1, 0)), id + " entrance is free at the head");
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void everyTemplateLoads(GameTestHelper context) {
		List<String> ids = context.getLevel().getServer().getResourceManager()
			.listResources("structure", id -> id.getPath().endsWith(".nbt")).keySet().stream()
			.filter(id -> id.getNamespace().equals("civilizations"))
			.map(id -> "civilizations:" + id.getPath().substring("structure/".length(), id.getPath().length() - ".nbt".length()))
			.toList();
		context.assertTrue(!ids.isEmpty(), "the mod has templates");
		for (String id : ids) {
			for (int rotation = 0; rotation < 4; rotation++) {
				Template template = load(context, id, rotation);
				context.assertTrue(!template.blocks().isEmpty(), id + " has blocks");
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void oldEntranceFormIsAir(GameTestHelper context) {
		Template house = load(context, "civilizations:house/level_1", 0);
		context.assertValueEqual(house.blocks().containsKey(house.entrance()), false, "house entrance is air");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void rotationKeepsBlockCount(GameTestHelper context) {
		for (String id : SLICE_TEMPLATES) {
			int expected = load(context, id, 0).blocks().size();
			for (int rotation = 1; rotation < 4; rotation++) {
				context.assertValueEqual(load(context, id, rotation).blocks().size(), expected, id + " rotation " + rotation);
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void sliceTemplatesHaveTheirContents(GameTestHelper context) {
		Template house = load(context, "civilizations:house/level_1", 0);
		context.assertValueEqual(house.blocks().values().stream().filter(b -> b.contains("part=head")).count(), 3L, "beds");
		context.assertTrue(count(load(context, "civilizations:warehouse/level_1", 0), "minecraft:chest") >= 2, "chests");
		Template field = load(context, "civilizations:wheat_field/level_1", 0);
		context.assertTrue(count(field, "minecraft:farmland") > 0 && count(field, "minecraft:wheat") > 0
			&& count(field, "minecraft:water") == 1, "field contents");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void missingTemplateIsEmpty(GameTestHelper context) {
		context.assertTrue(templates(context).get("civilizations:nothing/level_1", 0).isEmpty(), "unknown template");
		context.assertTrue(templates(context).get("not an id", 0).isEmpty(), "bad id");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void stationPortsMatchTrackCounts(GameTestHelper context) {
		int[] expected = {2, 2, 4, 6, 10};
		for (int level = 1; level <= 5; level++) {
			String id = "civilizations:train_station/level_" + level;
			context.assertValueEqual(load(context, id, 0).trackPorts().size(), expected[level - 1], id + " ports");
		}
		for (var port : load(context, "civilizations:train_station/level_1", 1).trackPorts()) {
			context.assertTrue(port.outward() == CardinalDir.NORTH || port.outward() == CardinalDir.SOUTH,
				"rotation 1 port faces north or south: " + port);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void twoStaffMarkersAreRead(GameTestHelper context) {
		net.minecraft.nbt.CompoundTag root = new net.minecraft.nbt.CompoundTag();
		net.minecraft.nbt.ListTag size = new net.minecraft.nbt.ListTag();
		size.add(net.minecraft.nbt.IntTag.valueOf(5));
		size.add(net.minecraft.nbt.IntTag.valueOf(3));
		size.add(net.minecraft.nbt.IntTag.valueOf(5));
		root.put("size", size);

		net.minecraft.nbt.ListTag palette = new net.minecraft.nbt.ListTag();
		net.minecraft.nbt.CompoundTag stone = new net.minecraft.nbt.CompoundTag();
		stone.putString("Name", "minecraft:stone");
		palette.add(stone);
		net.minecraft.nbt.CompoundTag marker = new net.minecraft.nbt.CompoundTag();
		marker.putString("Name", "minecraft:structure_block");
		net.minecraft.nbt.CompoundTag props = new net.minecraft.nbt.CompoundTag();
		props.putString("mode", "data");
		marker.put("Properties", props);
		palette.add(marker);
		root.put("palette", palette);

		net.minecraft.nbt.ListTag blocks = new net.minecraft.nbt.ListTag();
		blocks.add(nbtBlock(2, 0, 2, 0, null));
		blocks.add(nbtBlock(2, 1, 4, 1, "entrance"));
		blocks.add(nbtBlock(1, 1, 1, 1, "staff"));
		blocks.add(nbtBlock(3, 1, 2, 1, "staff"));
		root.put("blocks", blocks);
		root.put("entities", new net.minecraft.nbt.ListTag());

		net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate structure =
			new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
		structure.load(context.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK), root);
		Template template = TemplateLoader.convert(structure, "civilizations:staff_markers/level_1", 0).orElseThrow();
		context.assertValueEqual(template.staffSpots().size(), 2, "two staff markers read");
		for (Pos spot : template.staffSpots()) {
			context.assertTrue(!template.blocks().containsKey(spot), "staff marker replaced with air at " + spot);
		}
		context.succeed();
	}

	private static net.minecraft.nbt.CompoundTag nbtBlock(int x, int y, int z, int state, String metadata) {
		net.minecraft.nbt.CompoundTag block = new net.minecraft.nbt.CompoundTag();
		net.minecraft.nbt.ListTag pos = new net.minecraft.nbt.ListTag();
		pos.add(net.minecraft.nbt.IntTag.valueOf(x));
		pos.add(net.minecraft.nbt.IntTag.valueOf(y));
		pos.add(net.minecraft.nbt.IntTag.valueOf(z));
		block.put("pos", pos);
		block.putInt("state", state);
		if (metadata != null) {
			net.minecraft.nbt.CompoundTag nbt = new net.minecraft.nbt.CompoundTag();
			nbt.putString("id", "minecraft:structure_block");
			nbt.putString("mode", "DATA");
			nbt.putString("metadata", metadata);
			block.put("nbt", nbt);
		}
		return block;
	}
}
