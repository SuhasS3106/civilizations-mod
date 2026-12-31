package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.military.siege.PowderLoss;
import io.github.suhass3106.civilizations.sim.military.siege.RuinBlocks;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class Ruins {
	private static final int INTERVAL = 20;

	private Ruins() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.RUINS.isDue(server.getTickCount(), INTERVAL)) {
				showAll(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RepairWork.clear());
	}

	public static void showAll(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		RepairWork.kings(server.overworld(), civ);
		List<StructureDamage> all = List.copyOf(civ.state().military.records.siegeDamage.structures.values());
		RepairWork.forgetOrdersExcept(all.stream().filter(StructureDamage::repairing).map(StructureDamage::id)
			.collect(Collectors.toSet()));
		all.stream().filter(damage -> damage.repairing() || isWorse(damage))
			.forEach(damage -> show(server.overworld(), civ, damage));
	}

	private static boolean isWorse(StructureDamage damage) {
		return damage.stage().compareTo(damage.shown()) > 0;
	}

	private static void show(ServerLevel level, CivServer civ, StructureDamage damage) {
		Optional<Village> village = Villages.byId(civ.state(), damage.id().villageId());
		Optional<Structure> structure = village.flatMap(v -> Structures.find(level, v, damage.id()));
		if (structure.isEmpty()) {
			return;
		}
		Map<Pos, String> blocks = structure.get().blocks();
		if (!DamageSurvey.isLoaded(level, blocks)) {
			return;
		}
		if (damage.repairing()) {
			RepairWork.step(civ, damage, level, village.get(), blocks);
			return;
		}
		RuinBlocks.missing(blocks, Structures::mayFall, damage.stage())
			.forEach(pos -> remove(level, pos, blocks.get(pos)));
		if (PowderLoss.isBurnedStore(damage)) {
			village.get().buildings.stream().filter(building -> building.id() == damage.id().number()).findFirst()
				.ifPresent(building -> PowderStore.blast(level, village.get(), building));
		}
		StructureHealth.show(civ.state(), damage, damage.stage());
		civ.markDirty();
	}

	private static void remove(ServerLevel level, Pos pos, String expected) {
		BlockPos place = Positions.toBlockPos(pos);
		if (BlockNames.id(BlockStrings.of(level.getBlockState(place))).equals(BlockNames.id(expected))) {
			level.setBlock(place, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}
}
