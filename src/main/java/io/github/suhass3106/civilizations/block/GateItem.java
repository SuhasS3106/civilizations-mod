package io.github.suhass3106.civilizations.block;

import io.github.suhass3106.civilizations.military.siege.GateKeeper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class GateItem extends Item {
	public GateItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}
		if (!GateKeeper.place(player, context.getClickedPos().relative(context.getClickedFace()))) {
			return InteractionResult.FAIL;
		}
		context.getItemInHand().consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
