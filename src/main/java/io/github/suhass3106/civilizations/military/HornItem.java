package io.github.suhass3106.civilizations.military;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class HornItem extends Item {
	public HornItem(Properties properties) {
		super(properties);
	}

	public static String toolForEra(String eraId) {
		return switch (eraId) {
			case "medieval", "early" -> "horn";
			case "gunpowder", "musket" -> "horn_and_flags";
			case "industrial", "rifle" -> "field_telephone";
			case "modern", "world_war" -> "radio";
			default -> "data_link";
		};
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			level.playSound(null, player.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.getFirst().value(),
				SoundSource.PLAYERS, 2.0F, 1.0F);
		}
		player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
		return InteractionResult.SUCCESS;
	}
}
