package io.github.suhass3106.civilizations.mixin;

import com.mojang.datafixers.util.Pair;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import io.github.suhass3106.civilizations.worldgen.NeighbourShapes;
import io.github.suhass3106.civilizations.worldgen.RoadDecorator;
import io.github.suhass3106.civilizations.worldgen.SettlementDecorator;
import io.github.suhass3106.civilizations.worldgen.SettlementLocator;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
	@Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
	private void civilizations$keepStructuresAway(StructureSet.StructureSelectionEntry selected,
			StructureManager structures, RegistryAccess registries, RandomState state,
			StructureTemplateManager templates, long seed, ChunkAccess centre, ChunkPos source, SectionPos section,
			ResourceKey<Level> level, CallbackInfoReturnable<Boolean> callback) {
		if (selected.structure().value().step() == GenerationStep.Decoration.SURFACE_STRUCTURES
				&& PlannedLevel.of(state).filter(planned -> planned.replacesStructures(source)).isPresent()) {
			callback.setReturnValue(false);
		}
	}

	@Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
	private void civilizations$placeThePlan(WorldGenLevel level, ChunkAccess chunk, StructureManager structures,
			CallbackInfo callback) {
		WorldPlan.of(level.getLevel()).ifPresent(world -> {
			SettlementDecorator.decorate(level, chunk, world);
			RoadDecorator.decorate(level, chunk, world);
			NeighbourShapes.settle(level, chunk, world);
		});
	}

	@WrapOperation(method = "tryGenerateStructure", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/levelgen/structure/StructureStart;isValid()Z"))
	private boolean civilizations$keepPadsWhole(StructureStart start, Operation<Boolean> valid,
			@Local(argsOnly = true) RandomState state) {
		return valid.call(start) && PlannedLevel.of(state).filter(planned -> planned.breaksPlan(start)).isEmpty();
	}

	@Inject(method = "findNearestMapStructure", at = @At("HEAD"), cancellable = true)
	private void civilizations$locateSettlement(ServerLevel level, HolderSet<Structure> structures, BlockPos origin,
			int radius, boolean skipKnownStructures,
			CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> callback) {
		if (!SettlementLocator.hasCivilizationsTarget(structures)) {
			return;
		}
		Optional<Pair<BlockPos, Holder<Structure>>> found = SettlementLocator.locate(level, structures, origin);
		if (found.isPresent() || SettlementLocator.allCivilizationsTargets(structures)) {
			callback.setReturnValue(found.orElse(null));
		}
	}
}
