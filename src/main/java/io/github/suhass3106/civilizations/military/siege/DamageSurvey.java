package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.military.siege.RepairPrice;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class DamageSurvey {
	public record Row(Structure structure, StructureDamage damage, double share) {
		public List<Cost> price() {
			return RepairPrice.of(structure.price(), share);
		}
	}

	private DamageSurvey() {
	}

	public static List<Row> of(ServerLevel level, CivWorldState state, Village village) {
		return state.military.records.siegeDamage.structures.values().stream()
			.filter(damage -> damage.id().villageId() == village.id)
			.flatMap(damage -> Structures.find(level, village, damage.id())
				.map(structure -> new Row(structure, damage, share(level, structure, damage))).stream())
			.sorted(Comparator.comparingDouble(Row::share).reversed()).toList();
	}

	public static double share(ServerLevel level, Structure structure, StructureDamage damage) {
		Map<Pos, String> blocks = structure.blocks();
		if (!isLoaded(level, blocks)) {
			return damage.share();
		}
		long all = blocks.values().stream().filter(Structures::mayFall).count();
		return Math.max(damage.share(), (double) missing(level, blocks).size() / Math.max(1, all));
	}

	static boolean isLoaded(ServerLevel level, Map<Pos, String> blocks) {
		return blocks.keySet().stream().allMatch(pos -> level.isLoaded(Positions.toBlockPos(pos)));
	}

	static Map<Pos, String> missing(ServerLevel level, Map<Pos, String> blocks) {
		return blocks.entrySet().stream()
			.filter(entry -> Structures.mayFall(entry.getValue()))
			.filter(entry -> isEmpty(level.getBlockState(Positions.toBlockPos(entry.getKey()))))
			.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}

	private static boolean isEmpty(BlockState state) {
		return state.isAir() || state.getBlock() instanceof LiquidBlock;
	}
}
