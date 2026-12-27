package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.SeatPlaces;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class HiddenPilotMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void civilizations$hidePilots(Entity entity, Frustum frustum, double x, double y, double z,
			CallbackInfoReturnable<Boolean> info) {
		if (!(entity.getVehicle() instanceof CraftBody body)) {
			return;
		}
		boolean inside = body.seats().seatOf(entity)
			.flatMap(seat -> SeatPlaces.of(body.shape().model(), seat))
			.map(SeatPlaces.SeatPlace::inside)
			.orElse(body.kind().hasAPilot());
		if (inside) {
			info.setReturnValue(false);
		}
	}
}
