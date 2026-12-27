package io.github.suhass3106.civilizations.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.craft.Exhausts;
import io.github.suhass3106.civilizations.military.craft.StoneProjectile;
import io.github.suhass3106.civilizations.sim.military.craft.ExhaustFlame;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ShotRenderer<T extends StoneProjectile> extends ThrownItemRenderer<T> {
	private static final float STONE_SIZE = 2;
	private static final float BALL_SIZE = 1;
	private static final float MISSILE_SIZE = 1.5F;

	private record Drawn(ModelPart model, ShotLook look) {
	}

	private final Map<ShotLook, Drawn> drawn = new HashMap<>();

	private ShotRenderer(EntityRendererProvider.Context context, float itemSize, boolean glows) {
		super(context, itemSize, glows);
		ShotLook.ALL.forEach(look -> drawn.put(look, new Drawn(context.bakeLayer(look.layer()), look)));
	}

	public static void register() {
		ShotLook.register();
		EntityRendererRegistry.register(CivEntities.STONE, context -> new ShotRenderer<>(context, STONE_SIZE, false));
		EntityRendererRegistry.register(CivEntities.CANNON_BALL, context -> new ShotRenderer<>(context, BALL_SIZE, false));
		EntityRendererRegistry.register(CivEntities.MISSILE, context -> new ShotRenderer<>(context, MISSILE_SIZE, true));
	}

	static float yaw(Vec3 way) {
		return (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
	}

	static float pitch(Vec3 way) {
		return (float) (Mth.atan2(-way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
	}

	@Override
	public ThrownItemRenderState createRenderState() {
		return new ShotRenderState();
	}

	@Override
	public void extractRenderState(T shot, ThrownItemRenderState state, float partialTick) {
		super.extractRenderState(shot, state, partialTick);
		if (state instanceof ShotRenderState seen) {
			Vec3 way = shot.getDeltaMovement();
			seen.load = shot.load();
			seen.yaw = yaw(way);
			seen.pitch = pitch(way);
		}
	}

	@Override
	public void submit(ThrownItemRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		if (state instanceof ShotRenderState seen) {
			ShotLook.of(seen.load).map(drawn::get).ifPresentOrElse(look -> draw(look, seen, poseStack, collector),
				() -> super.submit(state, poseStack, collector, camera));
		}
	}

	private static void draw(Drawn shot, ShotRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
		poseStack.pushPose();
		if (shot.look().pointsAhead()) {
			poseStack.mulPose(Axis.YP.rotationDegrees(180 - state.yaw));
			poseStack.mulPose(Axis.XP.rotationDegrees(-state.pitch));
		}
		poseStack.scale(-1, -1, 1);
		poseStack.translate(0, -shot.model().getChild("body").y / 16, 0);
		collector.submitModelPart(shot.model(), poseStack, RenderTypes.entityCutout(shot.look().texture()),
			state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		Exhausts.of(shot.look().model()).ifPresent(exhausts ->
			FlameRenderer.submit(poseStack, collector, exhausts, ExhaustFlame.ROCKET, state.ageInTicks));
		poseStack.popPose();
	}
}
