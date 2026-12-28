package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.suhass3106.civilizations.military.craft.CraftCollision;
import io.github.suhass3106.civilizations.military.craft.RemoteView;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerMixin {
	@Shadow
	public ServerPlayer player;

	@ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
	private boolean civilizations$standsOnADeck(boolean floats, Entity entity) {
		return floats && !CraftCollision.standsOnACraft(entity);
	}

	@Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
	private void civilizations$ignoreMoveDuringRemoteView(ServerboundMovePlayerPacket packet, CallbackInfo info) {
		if (RemoteView.isOn(player)) {
			info.cancel();
		}
	}
}
