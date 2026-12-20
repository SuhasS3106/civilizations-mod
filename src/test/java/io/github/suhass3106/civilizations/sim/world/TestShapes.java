package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.rail.TrackPorts;
import io.github.suhass3106.civilizations.tools.TemplateContract;
import io.github.suhass3106.civilizations.tools.TemplateContract.Size;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public final class TestShapes implements TemplateShapes {
	private static final String NAMESPACE = "civilizations:";
	private static final String RAIL = "minecraft:rail[shape=";

	private record Key(String id, int rotation) {
	}

	private record Source(Size size, Pos entrance, Map<Pos, String> blocks) {
	}

	private final Map<Key, Template> templates = new HashMap<>();
	private final Map<String, Source> sources = new HashMap<>();
	private final Map<String, List<String>> variants = new HashMap<>();

	TestShapes box(String id, int width, int depth) {
		sources.put(id, box(new Size(width, 2, depth)));
		return this;
	}

	TestShapes variants(String definitionId, String... ids) {
		variants.put(definitionId, List.of(ids));
		return this;
	}

	@Override
	public Template get(String templateId, int rotation) {
		return templates.computeIfAbsent(new Key(templateId, rotation), key -> rotated(templateId, rotation));
	}

	@Override
	public List<String> templates(String definitionId, int level) {
		return variants.getOrDefault(definitionId, List.of(definitionId + "/level_" + level));
	}

	@Override
	public int buffer(String definitionId) {
		if (definitionId.equals(Building.TOWN_SQUARE)) {
			return 0;
		}
		return definitionId.equals(Building.TOWN_HALL) || definitionId.equals(Building.TRAIN_STATION) ? 3 : 2;
	}

	private Template rotated(String id, int rotation) {
		Source source = sources.computeIfAbsent(id, TestShapes::load);
		Map<Pos, String> blocks = new HashMap<>();
		source.blocks().forEach((pos, block) -> blocks.put(rotate(pos, rotation), rotate(block, rotation)));
		Set<Pos> footprint = new HashSet<>();
		for (int x = 0; x < source.size().x(); x++) {
			for (int z = 0; z < source.size().z(); z++) {
				footprint.add(rotate(new Pos(x, 0, z), rotation));
			}
		}
		return new Template(id, blocks, footprint, rotate(source.entrance(), rotation), Optional.empty(),
			TrackPorts.find(blocks, footprint));
	}

	private static Source load(String id) {
		String name = id.substring(NAMESPACE.length());
		return TemplateContract.structure(name).map(TestShapes::read).orElseGet(() -> standIn(name));
	}

	private static Source standIn(String name) {
		Size size = TemplateContract.SIZES.get(name);
		Source box = box(size);
		if (name.startsWith("gate/")) {
			box.blocks().keySet().removeIf(TemplateContract::inPassage);
		}
		return box;
	}

	private static Source box(Size size) {
		Map<Pos, String> blocks = new HashMap<>();
		for (int x = 0; x < size.x(); x++) {
			for (int y = 0; y < size.y(); y++) {
				for (int z = 0; z < size.z(); z++) {
					blocks.put(new Pos(x, y, z), "minecraft:stone");
				}
			}
		}
		return new Source(size, new Pos(size.x() / 2, 1, size.z() - 1), blocks);
	}

	private static Source read(CompoundTag baked) {
		ListTag palette = baked.getListOrEmpty("palette");
		ListTag saved = baked.getListOrEmpty("blocks");
		Map<Pos, String> blocks = new HashMap<>();
		Pos entrance = null;
		for (int i = 0; i < saved.size(); i++) {
			CompoundTag block = saved.getCompoundOrEmpty(i);
			Pos pos = TemplateContract.position(block);
			if (block.getCompoundOrEmpty("nbt").getStringOr("metadata", "").equals("entrance")) {
				entrance = pos;
			}
			String name = name(palette.getCompoundOrEmpty(block.getIntOr("state", 0)));
			if (TemplateContract.solid(name)) {
				blocks.put(pos, name);
			}
		}
		return new Source(TemplateContract.size(baked), entrance, blocks);
	}

	private static String name(CompoundTag state) {
		String name = state.getStringOr("Name", "");
		String shape = state.getCompoundOrEmpty("Properties").getStringOr("shape", "");
		return name.endsWith("rail") ? RAIL + shape + "]" : name;
	}

	private static Pos rotate(Pos pos, int rotation) {
		return switch (rotation) {
			case 1 -> new Pos(-pos.z(), pos.y(), pos.x());
			case 2 -> new Pos(-pos.x(), pos.y(), -pos.z());
			case 3 -> new Pos(pos.z(), pos.y(), -pos.x());
			default -> pos;
		};
	}

	private static String rotate(String block, int rotation) {
		if (!block.startsWith(RAIL) || rotation % 2 == 0) {
			return block;
		}
		return RAIL + (block.contains("east_west") ? "north_south]" : "east_west]");
	}
}
