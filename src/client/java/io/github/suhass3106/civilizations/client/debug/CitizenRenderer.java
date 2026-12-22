package io.github.suhass3106.civilizations.client.debug;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.citizen.CitizenModel;
import io.github.suhass3106.civilizations.client.citizen.CitizenRenderState;
import io.github.suhass3106.civilizations.client.citizen.RaisedWeaponLayer;
import java.util.OptionalInt;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.npc.BabyVillagerModel;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.client.renderer.entity.state.HoldingEntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;

public final class CitizenRenderer extends AgeableMobRenderer<Villager, VillagerRenderState, VillagerModel> {
	public static final ModelLayerLocation LAYER = layer("main");
	public static final ModelLayerLocation NO_HAT_LAYER = layer("no_hat");

	private static final Identifier SOLID = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID,
		"textures/entity/debug_white.png");
	private static final Identifier ADULT = Identifier.withDefaultNamespace("textures/entity/villager/villager.png");
	private static final Identifier BABY = Identifier.withDefaultNamespace("textures/entity/villager/villager_baby.png");
	private static final float SHADOW = 0.5F;

	public CitizenRenderer(EntityRendererProvider.Context context) {
		super(context, new CitizenModel(context.bakeLayer(LAYER)),
			new BabyVillagerModel(context.bakeLayer(ModelLayers.VILLAGER_BABY)), SHADOW);
		addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache(),
			VillagerRenderer.CUSTOM_HEAD_TRANSFORMS));
		addLayer(new VillagerProfessionLayer<>(this, context.getResourceManager(), "villager",
			new CitizenModel(context.bakeLayer(NO_HAT_LAYER)),
			new BabyVillagerModel(context.bakeLayer(ModelLayers.VILLAGER_BABY_NO_HAT))));
		addLayer(new CrossedArmsItemLayer<>(this));
		addLayer(new RaisedWeaponLayer(this));
	}

	private static ModelLayerLocation layer(String name) {
		return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "citizen"), name);
	}

	@Override
	public VillagerRenderState createRenderState() {
		return new CitizenRenderState();
	}

	@Override
	public void extractRenderState(Villager villager, VillagerRenderState state, float partialTick) {
		super.extractRenderState(villager, state, partialTick);
		HoldingEntityRenderState.extractHoldingEntityRenderState(villager, state, itemModelResolver);
		state.isUnhappy = villager.getUnhappyCounter() > 0;
		state.villagerData = villager.getVillagerData();
		if (state instanceof CitizenRenderState citizen) {
			citizen.debugColour = BuilderDebugClient.colourOf(villager.getId());
			extractWeapon(villager, citizen, partialTick);
		}
	}

	private void extractWeapon(Villager villager, CitizenRenderState citizen, float partialTick) {
		citizen.raisesWeapon = villager.isAggressive() && !villager.isBaby() && !villager.getMainHandItem().is(Items.BOW);
		citizen.swing = villager.getAttackAnim(partialTick);
		if (citizen.raisesWeapon) {
			citizen.heldItem.clear();
			itemModelResolver.updateForLiving(citizen.weapon, villager.getMainHandItem(),
				ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, villager);
		} else {
			citizen.weapon.clear();
		}
	}

	@Override
	protected float getShadowRadius(VillagerRenderState state) {
		float radius = super.getShadowRadius(state);
		return state.isBaby ? radius * 0.5F : radius;
	}

	@Override
	public Identifier getTextureLocation(VillagerRenderState state) {
		if (debugColour(state).isPresent()) {
			return SOLID;
		}
		return state.isBaby ? BABY : ADULT;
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
		return state instanceof CitizenRenderState citizen ? citizen.debugColour : OptionalInt.empty();
	}
}
