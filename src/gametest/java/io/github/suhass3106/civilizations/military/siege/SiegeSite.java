package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class SiegeSite {
	private static final String HOUSE = "civilizations:house";
	private static final int HOUSE_OFFSET = 10;
	private static final int CLEAR = 6;
	private static final int FIRST_ID = 40_000;

	final ServerLevel level;
	final CivServer civ;
	final BlockPos base;
	final Village town;
	final ServerPlayer shooter;
	private final Village enemyTown;
	final Kingdom defender;
	final Kingdom attacker;

	SiegeSite(GameTestHelper context, int offsetX, int number) {
		int villageId = FIRST_ID + number;
		level = context.getLevel();
		civ = CivServer.get(level.getServer());
		base = context.absolutePos(BlockPos.ZERO).offset(offsetX, 1, 0);
		shooter = MockPlayers.make(context);
		town = new Village(villageId, "Besieged " + villageId, Positions.toPos(base), 1L);
		town.buildRadius = 40;
		enemyTown = new Village(villageId + 1, "Enemy " + villageId, Positions.toPos(base.offset(0, 0, 5000)), 1L);
		defender = TestKingdoms.npc(civ.state(), town);
		attacker = TestKingdoms.ruled(civ.state(), enemyTown, new PlayerRef(shooter.getUUID()));
		TestCleanup.onFinish(context, this::forget);
	}

	void declareWar() {
		Wars.declare(civ.state(), attacker, defender, "test", 0);
	}

	void cube(Block block) {
		BlockPos.betweenClosed(base.offset(-CLEAR, 0, -CLEAR), base.offset(CLEAR, CLEAR, CLEAR))
			.forEach(pos -> level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS));
	}

	long missingFromCube() {
		return BlockPos.betweenClosedStream(base.offset(-CLEAR, 0, -CLEAR), base.offset(CLEAR, CLEAR, CLEAR))
			.filter(pos -> level.getBlockState(pos).isAir()).count();
	}

	int reputation() {
		return defender.reputation.getOrDefault(new PlayerRef(shooter.getUUID()), 0);
	}

	void ruleTheTown() {
		attacker.rulers.clear();
		defender.rulers.add(new PlayerRef(shooter.getUUID()));
	}

	Structure registerHouse() {
		return register(HOUSE);
	}

	Structure register(String definitionId) {
		Pos origin = Positions.toPos(base.offset(HOUSE_OFFSET, 0, HOUSE_OFFSET));
		Template template = CivilizationsMod.DEFINITIONS.get(definitionId).flatMap(definition -> definition.level(1))
			.flatMap(definition -> civ.templates().get(definition.template(), 0)).orElseThrow();
		Building house = new Building(town.newId(), definitionId, 1, origin, 0,
			template.footprint().stream().map(pos -> pos.offset(origin.x(), origin.y(), origin.z()))
				.collect(Collectors.toSet()), 1, 0);
		town.buildings.add(house);
		return Structures.find(level, town, StructureId.building(town.id, house.id())).orElseThrow();
	}

	void place(Structure structure) {
		structure.blocks().forEach((pos, block) -> BlockStrings.parse(block)
			.ifPresent(state -> level.setBlock(Positions.toBlockPos(pos), state, Block.UPDATE_CLIENTS)));
	}

	long missing(Structure structure) {
		return structure.blocks().entrySet().stream().filter(entry -> Structures.mayFall(entry.getValue()))
			.filter(entry -> level.getBlockState(Positions.toBlockPos(entry.getKey())).isAir()).count();
	}

	Optional<StructureDamage> damage(Structure structure) {
		return Optional.ofNullable(civ.state().military.records.siegeDamage.structures.get(structure.id()));
	}

	private void forget() {
		civ.state().military.records.siegeDamage.structures.keySet().removeIf(id -> id.villageId() == town.id);
		Wars.between(civ.state(), attacker.id, defender.id)
			.ifPresent(war -> Wars.end(civ.state(), war.id));
		TestKingdoms.remove(civ.state(), town);
		TestKingdoms.remove(civ.state(), enemyTown);
		shooter.discard();
	}

	void clear() {
		cube(Blocks.AIR);
	}
}
