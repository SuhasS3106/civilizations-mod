package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.suhass3106.civilizations.military.craft.RemoteView;
import io.github.suhass3106.civilizations.worldgen.GeneratorSampler;
import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
	@Shadow
	@Final
	private ServerLevel level;
	@Shadow
	@Final
	private RandomState randomState;

	@Shadow
	protected abstract ChunkGenerator generator();

	@Inject(method = "<init>", at = @At("TAIL"))
	private void civilizations$planOverworld(CallbackInfo callback) {
		if (level.dimension() == Level.OVERWORLD && generator() instanceof NoiseBasedChunkGenerator noise) {
			GeneratorSampler sampler = new GeneratorSampler(noise, level, randomState);
			new PlannedLevel(WorldPlan.create(level, sampler), sampler).attach(randomState);
		}
	}

	@WrapOperation(method = "updateChunkTracking", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerPlayer;chunkPosition()Lnet/minecraft/world/level/ChunkPos;"))
	private ChunkPos civilizations$trackChunksAroundRemoteEye(ServerPlayer player, Operation<ChunkPos> original) {
		return RemoteView.eye(player).map(Entity::chunkPosition).orElseGet(() -> original.call(player));
	}

	@WrapOperation(method = {"move", "updatePlayerPos"}, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/core/SectionPos;of(Lnet/minecraft/world/level/entity/EntityAccess;)Lnet/minecraft/core/SectionPos;"))
	private SectionPos civilizations$moveSectionToRemoteEye(EntityAccess entity, Operation<SectionPos> original) {
		if (entity instanceof ServerPlayer player) {
			return RemoteView.eye(player).map(SectionPos::of).orElseGet(() -> original.call(entity));
		}
		return original.call(entity);
	}
}
