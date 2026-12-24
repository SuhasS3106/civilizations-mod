package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class GunItem extends Item {
	private static final int AIM_DURATION = 72000;
	private static final float AIM_WALK_SPEED = 0.4F;

	private final String weaponId;

	public GunItem(String weaponId, Item.Properties properties) {
		super(properties.stacksTo(1)
			.component(GunState.TYPE, GunState.EMPTY)
			.component(DataComponents.USE_EFFECTS, new UseEffects(false, true, AIM_WALK_SPEED)));
		this.weaponId = weaponId;
	}

	public static Optional<GunStats> stats(ItemStack stack) {
		return stack.getItem() instanceof GunItem gun ? CivilizationsMod.MILITARY.gun(gun.weaponId) : Optional.empty();
	}

	public static boolean isHeldBy(Player player) {
		return player.getMainHandItem().getItem() instanceof GunItem;
	}

	public static boolean isAimedBy(LivingEntity shooter) {
		return shooter.isUsingItem() && shooter.getUseItem().getItem() instanceof GunItem;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return AIM_DURATION;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.NONE;
	}

	@Override
	public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity user) {
		return false;
	}

	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
		return false;
	}
}
