package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.LegacyBuildings.LegacyPiece;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class LegacyScan {
	public static final int LEGACY_HEIGHT = 24;

	private LegacyScan() {
	}

	public static Optional<String> classify(String elementId) {
		if (!elementId.contains("/houses/")) {
			return Optional.empty();
		}
		return Optional.of(elementId.contains("farm") ? Building.WHEAT_FIELD : Building.HOUSE);
	}

	public static List<LegacyPiece> pieces(ServerLevel level, Village village, CivServer civ) {
		int chunkRadius = civ.discoveryRadius() / 16 + 1;
		ChunkPos centre = new ChunkPos(village.centre.x() >> 4, village.centre.z() >> 4);
		Set<StructureStart> starts = new LinkedHashSet<>();
		for (int cx = centre.x() - chunkRadius; cx <= centre.x() + chunkRadius; cx++) {
			for (int cz = centre.z() - chunkRadius; cz <= centre.z() + chunkRadius; cz++) {
				starts.addAll(level.structureManager().startsForStructure(new ChunkPos(cx, cz), structure -> true));
			}
		}
		Effects fieldEffects = civ.definitions().get(Building.WHEAT_FIELD)
			.map(definition -> definition.levels().get(0).effects())
			.orElse(Effects.NONE);
		Set<Pos> seen = new HashSet<>();
		List<LegacyPiece> pieces = new ArrayList<>();
		for (StructureStart start : starts) {
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof PoolElementStructurePiece pool) {
					BoundingBox box = pool.getBoundingBox();
					Pos origin = new Pos(box.minX(), box.minY(), box.minZ());
					Optional<String> definition = classify(pool.getElement().toString());
					double distance = village.centre.horizontalDistance(
						new Pos((box.minX() + box.maxX()) / 2, 0, (box.minZ() + box.maxZ()) / 2));
					if (definition.isPresent() && distance <= civ.discoveryRadius() && seen.add(origin)) {
						Effects effects = definition.get().equals(Building.HOUSE)
							? new Effects(countBeds(level, box), 0, 0, 0, false, 0)
							: fieldEffects;
						pieces.add(new LegacyPiece(definition.get(), origin, footprint(box), effects));
					}
				}
			}
		}
		pieces.sort(Comparator.comparingInt((LegacyPiece p) -> p.origin().x())
			.thenComparingInt(p -> p.origin().z())
			.thenComparingInt(p -> p.origin().y()));
		return pieces;
	}

	public static Map<Pos, String> blocks(ServerLevel level, Building building, Set<Pos> network) {
		Map<Pos, String> blocks = new HashMap<>();
		for (Pos column : building.footprint()) {
			for (int y = column.y(); y <= column.y() + LEGACY_HEIGHT; y++) {
				BlockPos at = new BlockPos(column.x(), y, column.z());
				BlockState state = level.getBlockState(at);
				Pos pos = new Pos(column.x(), y, column.z());
				if (!state.isAir() && !state.is(WorldTerrain.NATURAL_GROUND) && !network.contains(pos)) {
					blocks.put(pos, BlockStrings.of(state));
				}
			}
		}
		return blocks;
	}

	private static Set<Pos> footprint(BoundingBox box) {
		Set<Pos> footprint = new HashSet<>();
		for (int x = box.minX(); x <= box.maxX(); x++) {
			for (int z = box.minZ(); z <= box.maxZ(); z++) {
				footprint.add(new Pos(x, box.minY(), z));
			}
		}
		return footprint;
	}

	private static int countBeds(ServerLevel level, BoundingBox box) {
		int beds = 0;
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			BlockState state = level.getBlockState(p);
			if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) {
				beds++;
			}
		}
		return beds;
	}
}
