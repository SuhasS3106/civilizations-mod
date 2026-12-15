package io.github.suhass3106.civilizations.client.debug;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.OptionalInt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;

public final class CitizenRenderer extends VillagerRenderer {
	private static final Identifier SOLID = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID,
		"textures/entity/debug_white.png");

	public static final class State extends VillagerRenderState {
		private OptionalInt debugColour = OptionalInt.empty();
	}

	public CitizenRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public VillagerRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Villager villager, VillagerRenderState state, float partialTick) {
		super.extractRenderState(villager, state, partialTick);
		if (state instanceof State citizen) {
			citizen.debugColour = BuilderDebugClient.colourOf(villager.getId());
		}
	}

	@Override
	public Identifier getTextureLocation(VillagerRenderState state) {
		return debugColour(state).isPresent() ? SOLID : super.getTextureLocation(state);
	}

	@Override
	protected int getModelTint(VillagerRenderState state) {
		OptionalInt colour = debugColour(state);
		return colour.isPresent() ? BuilderDebugClient.opaque(colour.getAsInt()) : super.getModelTint(state);
	}

	@Override
	protected boolean shouldRenderLayers(VillagerRenderState state) {
		return debugColour(state).isEmpty() && super.shouldRenderLayers(state);
	}

	private static OptionalInt debugColour(VillagerRenderState state) {
		return state instanceof State citizen ? citizen.debugColour : OptionalInt.empty();
	}
}
