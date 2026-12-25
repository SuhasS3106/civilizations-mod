package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.rail.TrackPorts;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class TemplateLoader {
	public static final String ENTRANCE_METADATA = "entrance";
	public static final String STAFF_METADATA = "staff";

	private TemplateLoader() {
	}

	public static Optional<Template> load(StructureTemplateManager manager, String id, int rotation) {
		Identifier identifier = Identifier.tryParse(id);
		if (identifier == null) {
			return Optional.empty();
		}
		return manager.get(identifier).flatMap(structure -> convert(structure, id, rotation));
	}

	public static Map<BlockPos, BlockState> solidBlocks(StructureTemplate structure, int rotation) {
		CompoundTag saved = structure.save(new CompoundTag());
		List<BlockState> palette = palette(saved);
		ListTag blocks = saved.getListOrEmpty("blocks");
		Map<BlockPos, BlockState> placed = new HashMap<>();
		for (int i = 0; i < blocks.size(); i++) {
			CompoundTag block = blocks.getCompoundOrEmpty(i);
			BlockState state = palette.get(block.getIntOr("state", 0));
			if (!state.isAir() && !state.is(Blocks.STRUCTURE_VOID) && !state.is(Blocks.STRUCTURE_BLOCK)) {
				placed.put(position(block, rotation), TemplateTransform.rotate(state, rotation));
			}
		}
		return placed;
	}

	private static List<BlockState> palette(CompoundTag saved) {
		ListTag paletteTag = saved.getListOrEmpty("palette");
		List<BlockState> palette = new ArrayList<>();
		for (int i = 0; i < paletteTag.size(); i++) {
			palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, paletteTag.getCompoundOrEmpty(i)));
		}
		return palette;
	}

	private static BlockPos position(CompoundTag block, int rotation) {
		ListTag raw = block.getListOrEmpty("pos");
		return TemplateTransform.rotate(new BlockPos(raw.getIntOr(0, 0), raw.getIntOr(1, 0), raw.getIntOr(2, 0)),
			rotation);
	}

	static Optional<Template> convert(StructureTemplate structure, String id, int rotation) {
		CompoundTag saved = structure.save(new CompoundTag());
		List<BlockState> palette = palette(saved);
		ListTag blocks = saved.getListOrEmpty("blocks");
		Map<Pos, String> placed = new HashMap<>();
		List<Pos> entrances = new ArrayList<>();
		List<Pos> staffSpots = new ArrayList<>();
		Pos ledger = null;
		for (int i = 0; i < blocks.size(); i++) {
			CompoundTag block = blocks.getCompoundOrEmpty(i);
			Pos position = Positions.toPos(position(block, rotation));
			BlockState state = palette.get(block.getIntOr("state", 0));
			String metadata = block.getCompoundOrEmpty("nbt").getStringOr("metadata", "");
			boolean entrance = ENTRANCE_METADATA.equals(metadata);
			if (entrance) {
				entrances.add(position);
			}
			if (STAFF_METADATA.equals(metadata)) {
				staffSpots.add(position);
				continue;
			}
			if (entrance && state.is(Blocks.STRUCTURE_BLOCK)) {
				continue;
			}
			if (!state.isAir() && !state.is(Blocks.STRUCTURE_VOID)) {
				placed.put(position, BlockStateParser.serialize(TemplateTransform.rotate(state, rotation)));
				if (ledger == null && state.is(Blocks.LECTERN)) {
					ledger = position;
				}
			}
		}
		if (entrances.size() != 1) {
			return Optional.empty();
		}
		Set<Pos> footprint = TemplateTransform.footprint(structure.getSize(), rotation);
		return Optional.of(new Template(id, placed, footprint, entrances.get(0), Optional.ofNullable(ledger),
			TrackPorts.find(placed, footprint), staffSpots));
	}
}
