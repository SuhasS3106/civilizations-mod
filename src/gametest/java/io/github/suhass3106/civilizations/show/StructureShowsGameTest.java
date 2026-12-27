package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.MovingPart;
import io.github.suhass3106.civilizations.block.MovingPartBlock;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.CraftOrder;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class StructureShowsGameTest {
	private static final int QUARTER_TURN = 1;

	@GameTest
	public void anchorSurvivesARestart(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9100, 9803);
		Building square = site.build("gunpowder_factory", 1, 0);
		site.town.workedBuildings.add(square.id());
		site.show(ShowSite.NOON);
		MovingPartBlockEntity wheel = site.part(square, MovingPart.WATER_WHEEL);
		context.assertTrue(wheel.buildingShow().works(), "the anchor knows that the factory works");
		CompoundTag saved = wheel.saveWithFullMetadata(site.level.registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(wheel.getBlockPos(), wheel.getBlockState(), saved,
			site.level.registryAccess());
		context.assertValueEqual(((MovingPartBlockEntity) loaded).buildingShow(), wheel.buildingShow(), "loaded show");
		context.succeed();
	}

	@GameTest
	public void anchorTurnsWithTheBuilding(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9200, 9805);
		Building factory = site.build("gunpowder_factory", 1, QUARTER_TURN);
		site.show(ShowSite.NOON);
		context.assertValueEqual(site.part(factory, MovingPart.WATER_WHEEL).getBlockState().getValue(MovingPartBlock.FACING), Direction.EAST,
			"facing");
		context.succeed();
	}

	@GameTest
	public void ruinShowsNoPart(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9300, 9807);
		Building radar = site.build("radar_station", 1, 0);
		site.show(ShowSite.NOON);
		context.assertFalse(site.part(radar, MovingPart.RADAR_DISH).buildingShow().isGone(), "a whole radar station shows the dish");
		StructureId id = StructureId.building(site.town.id, radar.id());
		StructureHealth.damage(site.civ.state(), id, Double.MAX_VALUE);
		TestCleanup.onFinish(context, () -> site.civ.state().military.records.siegeDamage.structures.remove(id));
		site.show(ShowSite.NOON);
		context.assertTrue(site.part(radar, MovingPart.RADAR_DISH).buildingShow().isGone(), "a ruin shows no dish");
		context.succeed();
	}

	@GameTest
	public void oldBuildingGetsItsParts(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9400, 9809);
		Building factory = site.build("gunpowder_factory", 1, QUARTER_TURN);
		BlockPos anchor = site.part(factory, MovingPart.WATER_WHEEL).getBlockPos();
		Map<Pos, String> old = MovingParts.cutBlocks(anchor, site.level.getBlockState(anchor));
		site.place(old);
		context.assertTrue(site.level.getBlockState(anchor).is(Blocks.DARK_OAK_LOG), "the axle of the old wheel");
		site.show(ShowSite.NOON);
		context.assertTrue(site.level.getBlockState(anchor).is(CivBlocks.MOVING_PART), "the old wheel is an anchor");
		long left = old.keySet().stream().map(Positions::toBlockPos)
			.filter(pos -> !pos.equals(anchor) && !site.level.getBlockState(pos).isAir()).count();
		context.assertValueEqual(left, 0L, "blocks of the old wheel");
		context.succeed();
	}

	@GameTest
	public void upgradeRemovesTheOldAnchor(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9500, 9811);
		Building factory = site.build("gunpowder_factory", 1, 0);
		BlockPos anchor = site.part(factory, MovingPart.WATER_WHEEL).getBlockPos();
		List<WorkItem> items = upgrade(site, factory);
		context.assertTrue(removes(items, anchor), "the upgrade removes the anchor");
		Map<Pos, String> old = MovingParts.cutBlocks(anchor, site.level.getBlockState(anchor));
		site.place(old);
		List<WorkItem> oldItems = upgrade(site, factory);
		context.assertTrue(old.keySet().stream().allMatch(pos -> removes(oldItems, Positions.toBlockPos(pos))),
			"the upgrade removes the wheel of an old building");
		context.succeed();
	}

	@GameTest
	public void dockCraneWorksOnlyForAnOrder(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9600, 9813);
		Building dock = site.build("dock", 1, 0);
		site.show(ShowSite.NOON);
		context.assertFalse(site.part(dock, MovingPart.DOCK_JIB).buildingShow().works(), "no order, no motion");
		CraftOrder order = new CraftOrder(9813, site.town.id, dock.id(), "civilizations:cog", 100);
		site.civ.state().military.records.craftOrders.add(order);
		TestCleanup.onFinish(context, () -> site.civ.state().military.records.craftOrders.remove(order));
		site.show(ShowSite.NOON);
		context.assertTrue(site.part(dock, MovingPart.DOCK_JIB).buildingShow().works(), "the crane works for the order");
		context.succeed();
	}

	@GameTest
	public void loftDoorsOpenForTheDay(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9700, 9815);
		Building stable = site.build("stable", 1, 0);
		site.show(ShowSite.NIGHT);
		context.assertValueEqual(openDoors(site, stable), 0L, "open loft doors at night");
		site.show(ShowSite.NOON);
		context.assertValueEqual(openDoors(site, stable), 8L, "open loft doors in the day");
		context.succeed();
	}

	private static long openDoors(ShowSite site, Building stable) {
		return site.blocks(stable).entrySet().stream().filter(entry -> entry.getValue().contains("spruce_trapdoor"))
			.filter(entry -> site.level.getBlockState(Positions.toBlockPos(entry.getKey()))
				.getValue(BlockStateProperties.OPEN)).count();
	}

	@GameTest
	public void eachStructureSoundUsesASoundOfTheGame(GameTestHelper context) {
		JsonObject sounds = JsonParser.parseReader(new InputStreamReader(
			StructureSound.class.getResourceAsStream("/assets/civilizations/sounds.json"), StandardCharsets.UTF_8))
			.getAsJsonObject();
		for (StructureSound sound : StructureSound.values()) {
			JsonObject entry = sounds.getAsJsonObject(sound.event().location().getPath());
			context.assertTrue(entry != null && entry.has("subtitle"), sound + " has an entry and a subtitle");
			entry.getAsJsonArray("sounds").forEach(one -> {
				String name = one.getAsJsonObject().get("name").getAsString();
				context.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse(name)), name + " exists");
			});
		}
		context.assertValueEqual((int) sounds.keySet().stream().filter(name -> name.startsWith("structure.")).count(),
			StructureSound.values().length, "sounds");
		context.succeed();
	}

	private static List<WorkItem> upgrade(ShowSite site, Building building) {
		Pos ground = building.origin();
		return ConstructionPlanner.planUpgrade(BuildingModels.blocks(site.level, building).blocks(),
			Map.of(ground, "minecraft:stone"), building.footprint(), building.footprint(), 0, ground.y(), Set.of(),
			new WorldTerrain(site.level));
	}

	private static boolean removes(List<WorkItem> items, BlockPos place) {
		return items.stream().anyMatch(item -> Positions.toBlockPos(item.pos()).equals(place)
			&& (item.targetBlock() == null || !MovingParts.isAnchor(item.targetBlock())));
	}

	@GameTest
	public void chimneyGoesOutWhenTheWorkStops(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9000, 9801);
		Building refinery = site.build("refinery", 1, 0);
		site.town.workedBuildings.add(refinery.id());
		site.show(ShowSite.NOON);
		context.assertValueEqual(site.burning(refinery), 1L, "fires while the refinery works");
		site.town.workedBuildings.clear();
		site.show(ShowSite.NOON);
		context.assertValueEqual(site.burning(refinery), 0L, "fires while the refinery is idle");
		site.town.workedBuildings.add(refinery.id());
		site.show(ShowSite.NIGHT);
		context.assertValueEqual(site.burning(refinery), 0L, "fires at night");
		context.succeed();
	}
}
