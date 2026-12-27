package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.MovingPartBlock;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

final class ShowSite {
	static final long NOON = 6000;
	static final long NIGHT = 18000;
	private static final int STAFF = 12;

	final ServerLevel level;
	final CivServer civ;
	final Village town;
	private final BlockPos base;

	ShowSite(GameTestHelper context, int offsetX, int villageId) {
		level = context.getLevel();
		civ = CivServer.get(level.getServer());
		base = context.absolutePos(BlockPos.ZERO).offset(offsetX, 1, 0);
		town = new Village(villageId, "Show " + villageId, Positions.toPos(base), 1L);
		town.buildRadius = 40;
		for (int i = 0; i < STAFF; i++) {
			Citizen citizen = new Citizen(town.newId(), "S" + i, false, false);
			citizen.job = Job.STAFF;
			town.citizens.add(citizen);
		}
		TestKingdoms.npc(civ.state(), town);
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(civ.state(), town));
	}

	Building build(String name, int number, int rotation) {
		return build(name, number, rotation, true);
	}

	Building build(String name, int number, int rotation, boolean placed) {
		String definitionId = "civilizations:" + name;
		LevelDefinition definition = CivilizationsMod.DEFINITIONS.get(definitionId)
			.flatMap(found -> found.level(number)).orElseThrow();
		Template template = civ.templates().get(definition.template(), rotation).orElseThrow();
		Pos origin = Positions.toPos(base);
		Building building = new Building(town.newId(), definitionId, number, origin, rotation,
			template.footprint().stream().map(pos -> pos.offset(origin.x(), origin.y(), origin.z()))
				.collect(Collectors.toSet()), 0, 0, definition.template());
		town.buildings.add(building);
		Effects effects = definition.effects();
		town.buildingEffects.put(building.id(), effects);
		Staffing.assign(town);
		if (placed) {
			place(blocks(building));
		}
		return building;
	}

	Map<Pos, String> blocks(Building building) {
		return civ.templates().get(building.model(), building.rotation()).orElseThrow().at(building.origin()).blocks();
	}

	void place(Map<Pos, String> blocks) {
		blocks.forEach((pos, block) -> BlockStrings.parse(block)
			.ifPresent(state -> level.setBlock(Positions.toBlockPos(pos), state,
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)));
	}

	long burning(Building building) {
		return blocks(building).entrySet().stream().filter(entry -> entry.getValue().contains("campfire"))
			.filter(entry -> BlockStrings.of(level.getBlockState(Positions.toBlockPos(entry.getKey()))).contains("lit=true"))
			.count();
	}

	MovingPartBlockEntity part(Building building) {
		return blocks(building).entrySet().stream().filter(entry -> MovingParts.isAnchor(entry.getValue()))
			.map(entry -> level.getBlockEntity(Positions.toBlockPos(entry.getKey())))
			.filter(MovingPartBlockEntity.class::isInstance).map(MovingPartBlockEntity.class::cast)
			.filter(part -> part.getBlockState().getValue(MovingPartBlock.PART).hasAShape())
			.findFirst().orElseThrow();
	}

	void show(long dayTime) {
		StructureShows.showNow(level, town, dayTime);
	}
}
