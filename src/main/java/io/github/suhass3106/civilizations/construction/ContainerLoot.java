package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.storage.loot.LootTable;

public final class ContainerLoot {
	private static final int INTERVAL_TICKS = 20;
	private static final Set<String> STORAGE = Set.of("minecraft:chest", "minecraft:barrel");
	private static final Pattern TEMPLATE_LEVEL = Pattern.compile("[a-z_]+/level_\\d+");

	private ContainerLoot() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(ContainerLoot::tick);
	}

	public static boolean isStorage(String block) {
		return STORAGE.contains(BlockNames.id(block));
	}

	public static Stream<Pos> places(Map<Pos, String> blocks) {
		return blocks.entrySet().stream().filter(entry -> isStorage(entry.getValue())).map(Map.Entry::getKey);
	}

	public static Optional<ResourceKey<LootTable>> table(String templateId) {
		return Optional.ofNullable(Identifier.tryParse(templateId)).flatMap(id -> {
			Matcher level = TEMPLATE_LEVEL.matcher(id.getPath());
			return level.lookingAt() ? Optional.of(ResourceKey.create(Registries.LOOT_TABLE,
				Identifier.fromNamespaceAndPath(id.getNamespace(), "containers/" + level.group()))) : Optional.empty();
		});
	}

	public static void generate(WorldGenLevel level, ChunkPos chunk, Template template, Pos origin) {
		table(template.id()).ifPresent(table -> places(template.blocks())
			.map(pos -> Positions.toBlockPos(pos.offset(origin.x(), origin.y(), origin.z())))
			.filter(chunk::contains)
			.forEach(pos -> RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), pos, table)));
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % INTERVAL_TICKS != 0) {
			return;
		}
		CivServer civ = CivServer.get(server);
		civ.state().villages.stream().filter(village -> !village.unstocked.isEmpty())
			.forEach(village -> stock(server.overworld(), civ, village));
	}

	static void stock(ServerLevel level, CivServer civ, Village village) {
		Set<Pos> waiting = village.backlog.stream().map(WorkItem::pos).collect(Collectors.toSet());
		for (int id : List.copyOf(village.unstocked)) {
			Optional<Building> building = village.buildings.stream().filter(each -> each.id() == id).findFirst();
			if (building.isEmpty() || isStocked(level, civ, building.get(), waiting)) {
				village.unstocked.remove(id);
				civ.markDirty();
			}
		}
	}

	private static boolean isStocked(ServerLevel level, CivServer civ, Building building, Set<Pos> waiting) {
		if (!LoadedLand.isLoaded(level, building.origin())) {
			return false;
		}
		Optional<Template> template = BuildingModels.recorded(civ, building);
		if (template.isEmpty()) {
			return true;
		}
		Map<Pos, String> blocks = template.get().at(building.origin()).blocks();
		List<Pos> places = places(blocks).toList();
		if (blocks.keySet().stream().anyMatch(waiting::contains)
				|| !places.stream().allMatch(pos -> LoadedLand.isLoaded(level, pos))) {
			return false;
		}
		table(template.get().id()).ifPresent(table ->
			places.forEach(pos -> fillIfEmpty(level, Positions.toBlockPos(pos), table)));
		return true;
	}

	private static void fillIfEmpty(ServerLevel level, BlockPos pos, ResourceKey<LootTable> table) {
		if (level.getBlockEntity(pos) instanceof RandomizableContainer container && container.getLootTable() == null
				&& container.isEmpty()) {
			container.setLootTable(table, level.getRandom().nextLong());
			container.setChanged();
		}
	}
}
