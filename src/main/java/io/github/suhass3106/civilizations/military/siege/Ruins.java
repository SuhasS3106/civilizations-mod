package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.military.siege.PowderLoss;
import io.github.suhass3106.civilizations.sim.military.siege.RuinBlocks;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class Ruins {
	private static final int INTERVAL = 20;
	private static final double LABOUR_FOR_A_BLOCK = 1;

	private Ruins() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.RUINS.isDue(server.getTickCount(), INTERVAL)) {
				showAll(server);
			}
		});
	}

	public static void showAll(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		List.copyOf(civ.state().military.records.siegeDamage.structures.values()).stream().filter(Ruins::isOld)
			.forEach(damage -> show(server.overworld(), civ, damage));
	}

	private static boolean isOld(StructureDamage damage) {
		boolean isWorse = damage.stage().compareTo(damage.shown()) > 0;
		boolean isBetter = damage.stage().compareTo(damage.shown()) < 0;
		return isWorse || isBetter && (damage.stage() != Stage.WHOLE || damage.lost() <= 0);
	}

	private static void show(ServerLevel level, CivServer civ, StructureDamage damage) {
		Optional<Village> village = Villages.byId(civ.state(), damage.id().villageId());
		Optional<Structure> structure = village.flatMap(v -> Structures.find(level, v, damage.id()));
		if (structure.isEmpty()) {
			return;
		}
		Map<Pos, String> blocks = structure.get().blocks();
		if (!blocks.keySet().stream().allMatch(pos -> level.isLoaded(Positions.toBlockPos(pos)))) {
			return;
		}
		Set<Pos> missing = RuinBlocks.missing(blocks, Structures::mayFall, damage.stage());
		if (damage.stage().compareTo(damage.shown()) > 0) {
			missing.forEach(pos -> remove(level, pos, blocks.get(pos)));
			if (PowderLoss.isBurnedStore(damage)) {
				village.get().buildings.stream().filter(building -> building.id() == damage.id().number()).findFirst()
					.ifPresent(building -> PowderStore.blast(level, village.get(), building));
			}
		} else {
			rebuild(level, village.get(), blocks, missing);
		}
		StructureHealth.show(civ.state(), damage, damage.stage());
		civ.markDirty();
	}

	private static void remove(ServerLevel level, Pos pos, String expected) {
		BlockPos place = Positions.toBlockPos(pos);
		if (BlockStrings.id(BlockStrings.of(level.getBlockState(place))).equals(BlockStrings.id(expected))) {
			level.setBlock(place, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	private static void rebuild(ServerLevel level, Village village, Map<Pos, String> blocks, Set<Pos> missing) {
		blocks.entrySet().stream()
			.filter(entry -> !missing.contains(entry.getKey()) && Structures.mayFall(entry.getValue()))
			.filter(entry -> level.getBlockState(Positions.toBlockPos(entry.getKey())).isAir())
			.sorted(Comparator.comparingInt((Map.Entry<Pos, String> entry) -> entry.getKey().y())
				.thenComparingInt(entry -> entry.getKey().x()).thenComparingInt(entry -> entry.getKey().z()))
			.forEach(entry -> village.backlog.add(new WorkItem(WorkKind.PLACE, entry.getKey(), entry.getValue(),
				LABOUR_FOR_A_BLOCK)));
	}
}
