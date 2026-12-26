package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ParachuteBody extends Display.ItemDisplay {
	private static final Identifier MODEL = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "parachute");

	private ParachuteBody(ServerLevel level) {
		super(EntityTypes.ITEM_DISPLAY, level);
	}

	static void open(ServerLevel level, SoldierBody body) {
		ParachuteBody parachute = new ParachuteBody(level);
		ItemStack cloth = new ItemStack(Items.PAPER);
		cloth.set(DataComponents.ITEM_MODEL, MODEL);
		parachute.getSlot(0).set(cloth);
		parachute.setPos(body.getX(), body.getY() + body.getBbHeight(), body.getZ());
		if (level.addFreshEntity(parachute)) {
			parachute.startRiding(body, true, false);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!(getVehicle() instanceof SoldierBody body) || !body.hangsOnAParachute()) {
			discard();
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
