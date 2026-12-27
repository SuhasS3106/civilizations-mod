package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.suhass3106.civilizations.military.craft.CraftCollision;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerMixin {
	@ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
	private boolean civilizations$standsOnADeck(boolean floats, Entity entity) {
		return floats && !CraftCollision.standsOnACraft(entity);
	}
}
