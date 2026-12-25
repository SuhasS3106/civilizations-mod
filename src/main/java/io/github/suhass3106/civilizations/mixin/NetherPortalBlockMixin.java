package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.suhass3106.civilizations.military.portal.GuardedPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {
	@WrapMethod(method = "getExitPortal")
	private TeleportTransition civilizations$moveTheExitOfAnEnemy(ServerLevel level, Entity traveller,
			BlockPos entrance, BlockPos wanted, boolean toTheNether, WorldBorder border,
			Operation<TeleportTransition> original) {
		return GuardedPortals.exit(level, traveller, wanted, border)
			.map(exit -> original.call(level, traveller, entrance, exit, toTheNether, border))
			.orElse(null);
	}
}
