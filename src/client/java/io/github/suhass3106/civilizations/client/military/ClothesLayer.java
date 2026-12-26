package io.github.suhass3106.civilizations.client.military;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

final class ClothesLayer extends RenderLayer<SoldierRenderState, SoldierModel> {
	private static final int WHITE = -1;

	private record Worn(ClothesModel plain, ClothesModel dyed, Identifier texture) {
	}

	private final Map<String, Worn> wardrobe = new HashMap<>();

	ClothesLayer(RenderLayerParent<SoldierRenderState, SoldierModel> parent, EntityRendererProvider.Context context) {
		super(parent);
		Clothes.ALL.forEach(clothes -> wardrobe.put(clothes.id(),
			new Worn(new ClothesModel(context.bakeLayer(clothes.layer()), false),
				new ClothesModel(context.bakeLayer(clothes.layer()), true), clothes.texture())));
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SoldierRenderState state,
			float yaw, float pitch) {
		Worn worn = wardrobe.get(state.clothes);
		if (worn == null || state.isInvisible) {
			return;
		}
		coloredCutoutModelCopyLayerRender(worn.plain(), worn.texture(), poseStack, collector, light, state, WHITE, 1);
		coloredCutoutModelCopyLayerRender(worn.dyed(), worn.texture(), poseStack, collector, light, state,
			ARGB.opaque(state.colour), 1);
	}
}
