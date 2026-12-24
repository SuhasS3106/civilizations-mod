package io.github.suhass3106.civilizations.military.gun;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.persist.AttachmentCodecs;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public record GunOrder(int villageId, long readyDay, GunBuild build) {
	private static final Codec<GunOrder> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(GunOrder::villageId),
		Codec.LONG.fieldOf("ready_day").forGetter(GunOrder::readyDay),
		AttachmentCodecs.BUILD.fieldOf("build").forGetter(GunOrder::build)
	).apply(i, GunOrder::new));

	public static final DataComponentType<GunOrder> TYPE = GunParts.register("gun_order", CODEC);

	public static void register() {
	}

	public static ItemStack slip(Village village, long today, int days, GunBuild build) {
		ItemStack slip = new ItemStack(CivItems.GUN_ORDER);
		slip.set(TYPE, new GunOrder(village.id, today + days, build));
		List<Component> lines = new ArrayList<>();
		lines.add(GunParts.item(build.weaponId()).getHoverName());
		build.attachments().values().stream().sorted().forEach(part -> lines.add(GunParts.item(part).getHoverName()));
		lines.add(Component.translatable("civilizations.gunsmith.order_ready", village.name));
		lines.add(Component.translatable("civilizations.gunsmith.order_days", days));
		slip.set(DataComponents.LORE, new ItemLore(lines));
		return slip;
	}
}
