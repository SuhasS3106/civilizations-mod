package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.citizen.CitizenTargets;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.military.BodySides;
import java.util.Comparator;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IronGolem.class)
public abstract class IronGolemMixin {
	private static final double HOSTILE_RANGE = 24.0;

	@Inject(method = "mobInteract", at = @At("RETURN"))
	private void civilizations$recordRepair(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callback) {
		if (callback.getReturnValue().consumesAction() && player instanceof ServerPlayer serverPlayer) {
			ReputationListeners.onGolemRepaired(serverPlayer, (IronGolem) (Object) this);
		}
	}

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void civilizations$targetHostiles(CallbackInfo callback) {
		IronGolem self = (IronGolem) (Object) this;
		if (!(self.level() instanceof ServerLevel level)) {
			return;
		}
		if (self.getTarget() instanceof ServerPlayer current
				&& !CitizenTargets.isGolemHostile(self, current)
				&& !self.isAngryAt(current, level)) {
			self.setTarget(null);
		}
		if (self.getTarget() == null && self.tickCount % 10 == 0) {
			Stream.concat(level.players().stream(), level.getEntitiesOfClass(LivingEntity.class,
					self.getBoundingBox().inflate(HOSTILE_RANGE), BodySides::fights).stream())
				.filter(p -> p.distanceToSqr(self) <= HOSTILE_RANGE * HOSTILE_RANGE)
				.filter(p -> CitizenTargets.isGolemHostile(self, p))
				.filter(self::hasLineOfSight)
				.min(Comparator.comparingDouble(self::distanceToSqr))
				.ifPresent(self::setTarget);
		}
	}
}
