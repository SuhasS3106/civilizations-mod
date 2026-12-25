package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.military.portal.NpcPortals;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityPortalMixin {
	@Inject(method = "canUsePortal", at = @At("HEAD"), cancellable = true)
	private void civilizations$keepNpcsHere(boolean ignorePassenger, CallbackInfoReturnable<Boolean> callback) {
		if (NpcPortals.blocked((Entity) (Object) this)) {
			callback.setReturnValue(false);
		}
	}
}
