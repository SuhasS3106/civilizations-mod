package io.github.suhass3106.civilizations.client.citizen;

import java.util.OptionalInt;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public final class CitizenRenderState extends VillagerRenderState {
	public final ItemStackRenderState weapon = new ItemStackRenderState();
	public OptionalInt debugColour = OptionalInt.empty();
	public boolean raisesWeapon;
	public float swing;
}
