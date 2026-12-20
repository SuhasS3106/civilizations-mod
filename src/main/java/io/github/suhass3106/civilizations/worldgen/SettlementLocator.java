package io.github.suhass3106.civilizations.worldgen;

import com.mojang.datafixers.util.Pair;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.command.WorldPlanCommands;
import io.github.suhass3106.civilizations.sim.world.SettlementQuery;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class SettlementLocator {
	private record Entry(Holder<Structure> holder, SettlementQuery query) {
	}

	private SettlementLocator() {
	}

	public static boolean hasCivilizationsTarget(HolderSet<Structure> structures) {
		for (Holder<Structure> holder : structures) {
			if (isCivilizations(holder)) {
				return true;
			}
		}
		return false;
	}

	public static boolean allCivilizationsTargets(HolderSet<Structure> structures) {
		boolean any = false;
		for (Holder<Structure> holder : structures) {
			any = true;
			if (!isCivilizations(holder)) {
				return false;
			}
		}
		return any;
	}

	public static Optional<Pair<BlockPos, Holder<Structure>>> locate(ServerLevel level,
			HolderSet<Structure> structures, BlockPos origin) {
		if (!level.getServer().getWorldGenSettings().options().generateStructures()) {
			return Optional.empty();
		}
		List<Entry> entries = entries(structures);
		if (entries.isEmpty()) {
			return Optional.empty();
		}
		Optional<WorldPlan> plan = WorldPlan.of(level);
		if (plan.isEmpty()) {
			return Optional.empty();
		}
		List<SettlementQuery> queries = entries.stream().map(Entry::query).toList();
		return SettlementQuery.findNearest(plan.get().sites(), origin.getX(), origin.getZ(),
			WorldPlan.SEARCH_CELLS, queries).flatMap(site -> match(entries, site)
				.map(holder -> Pair.of(WorldPlanCommands.locatePos(site), holder)));
	}

	private static List<Entry> entries(HolderSet<Structure> structures) {
		List<Entry> entries = new ArrayList<>();
		for (Holder<Structure> holder : structures) {
			identifier(holder)
				.filter(id -> id.getNamespace().equals(CivilizationsMod.MOD_ID))
				.flatMap(id -> SettlementQuery.parse(id.getPath()))
				.ifPresent(query -> entries.add(new Entry(holder, query)));
		}
		return entries;
	}

	private static Optional<Holder<Structure>> match(List<Entry> entries, SettlementSite site) {
		Holder<Structure> wildcard = null;
		for (Entry entry : entries) {
			if (entry.query().matches(site)) {
				if (entry.query().biome() != null) {
					return Optional.of(entry.holder());
				}
				if (wildcard == null) {
					wildcard = entry.holder();
				}
			}
		}
		return Optional.ofNullable(wildcard);
	}

	private static boolean isCivilizations(Holder<Structure> holder) {
		return identifier(holder).map(id -> id.getNamespace().equals(CivilizationsMod.MOD_ID)).orElse(false);
	}

	private static Optional<Identifier> identifier(Holder<Structure> holder) {
		return holder.unwrapKey().map(key -> key.identifier());
	}
}
