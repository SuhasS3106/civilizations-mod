package io.github.suhass3106.civilizations.client.military;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.client.debug.CitizenRenderer;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class SoldierRenderer extends HumanoidMobRenderer<SoldierBody, SoldierRenderState, SoldierModel> {
	private static final Identifier TEXTURE =
		Identifier.withDefaultNamespace("textures/entity/villager/villager.png");
	private static final float SHADOW = 0.5F;
	private static final double ITEMS_UNTIL = 64;

	public SoldierRenderer(EntityRendererProvider.Context context) {
		super(context, new SoldierModel(context.bakeLayer(CitizenRenderer.LAYER)), SHADOW);
		addLayer(new HumanoidArmorLayer<>(this,
			ArmorModelSet.bake(ModelLayers.ZOMBIE_VILLAGER_ARMOR, context.getModelSet(),
				HumanoidModel<SoldierRenderState>::new),
			context.getEquipmentRenderer()));
		addLayer(new ClothesLayer(this, context));
	}

	public static void register() {
		Clothes.register();
		EntityRendererRegistry.register(CivEntities.SOLDIER, SoldierRenderer::new);
	}

	@Override
	public SoldierRenderState createRenderState() {
		return new SoldierRenderState();
	}

	@Override
	public boolean shouldRender(SoldierBody soldier, Frustum frustum, double x, double y, double z) {
		return !FarSoldiers.isHidden(soldier) && super.shouldRender(soldier, frustum, x, y, z);
	}

	@Override
	public void extractRenderState(SoldierBody soldier, SoldierRenderState state, float partialTick) {
		super.extractRenderState(soldier, state, partialTick);
		state.clothes = soldier.clothes();
		state.colour = soldier.colour();
		if (Clothes.hideArmour(state.clothes)) {
			state.headEquipment = ItemStack.EMPTY;
			state.chestEquipment = ItemStack.EMPTY;
			state.legsEquipment = ItemStack.EMPTY;
			state.feetEquipment = ItemStack.EMPTY;
		}
		if (state.distanceToCameraSq > ITEMS_UNTIL * ITEMS_UNTIL) {
			state.rightHandItemState.clear();
			state.leftHandItemState.clear();
		}
	}

	@Override
	public Identifier getTextureLocation(SoldierRenderState state) {
		return TEXTURE;
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(SoldierBody soldier, HumanoidArm arm) {
		if (soldier.getItemHeldByArm(arm).is(Items.BOW)) {
			return HumanoidModel.ArmPose.BOW_AND_ARROW;
		}
		boolean offArm = arm != soldier.getMainArm();
		if (offArm && soldier.isUsingItem() && soldier.getUsedItemHand() == InteractionHand.OFF_HAND) {
			return HumanoidModel.ArmPose.BLOCK;
		}
		return super.getArmPose(soldier, arm);
	}
}
