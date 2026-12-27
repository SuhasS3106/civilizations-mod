package io.github.suhass3106.civilizations.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.Exhausts;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.TetherMovement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CraftRenderer extends EntityRenderer<CraftBody, CraftRenderState> {
	private static final float MODEL_GROUND = 1.501F;
	private static final float PITCH_IN_WAVES = 10;
	private static final float ROLL_IN_WAVES = 6;
	private static final float PITCH_SPEED = 0.05F;
	private static final float ROLL_SPEED = 0.037F;
	private static final double HIGHEST_MAST = 14;
	private static final double ROPE_LEAN = 0.05;

	private record Drawn(CraftModel model, Identifier texture, boolean rocks) {
	}

	private final Map<String, Drawn> drawn = new HashMap<>();

	public CraftRenderer(EntityRendererProvider.Context context) {
		super(context);
		CraftLook.ALL.forEach(look -> drawn.put(look.model(),
			new Drawn(new CraftModel(context.bakeLayer(look.layer()), look), look.texture(), look.keys().isEmpty())));
	}

	public static void register() {
		CraftLook.register();
		EntityRendererRegistry.register(CivEntities.CRAFT, CraftRenderer::new);
	}

	@Override
	public CraftRenderState createRenderState() {
		return new CraftRenderState();
	}

	@Override
	public void extractRenderState(CraftBody entity, CraftRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.shape = entity.shape();
		state.yaw = entity.getYRot(partialTick);
		state.pitch = entity.getXRot(partialTick);
		state.roll = entity.roll(partialTick);
		state.rotation = PilotSeat.rotation(entity, partialTick);
		state.hidden = PilotSeat.isTheCockpitOf(entity);
		state.attackAge = entity.attackAge(partialTick);
		state.flame = entity.flame(partialTick);
		state.moves = entity.moves(partialTick);
		state.suspension = entity.suspension(partialTick);
		state.idle.copyFrom(entity.idleAnimationState);
		state.walk.copyFrom(entity.walkAnimationState);
		state.run.copyFrom(entity.runAnimationState);
		state.attack.copyFrom(entity.attackAnimationState);
		if (entity.kind() == CraftKind.TETHER && entity.isInTheAir()) {
			state.leashStates = List.of(rope(entity, state));
		}
	}

	private static EntityRenderState.LeashState rope(CraftBody balloon, CraftRenderState state) {
		EntityRenderState.LeashState rope = new EntityRenderState.LeashState();
		rope.start = new Vec3(state.x, state.y, state.z);
		rope.end = new Vec3(state.x, balloon.ground().height(state.x, state.z), state.z + ROPE_LEAN);
		rope.startSkyLight = balloon.level().getBrightness(LightLayer.SKY, BlockPos.containing(rope.start));
		rope.endSkyLight = balloon.level().getBrightness(LightLayer.SKY, BlockPos.containing(rope.end));
		rope.startBlockLight = balloon.level().getBrightness(LightLayer.BLOCK, BlockPos.containing(rope.start));
		rope.endBlockLight = balloon.level().getBrightness(LightLayer.BLOCK, BlockPos.containing(rope.end));
		rope.slack = false;
		return rope;
	}

	@Override
	public void submit(CraftRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		if (state.hidden) {
			return;
		}
		Drawn look = drawn.getOrDefault(state.shape.model(), drawn.get(CraftLook.standIn(state.shape.kind())));
		poseStack.pushPose();
		if (state.shape.kind().hasAPilot()) {
			float middle = (float) state.shape.height();
			poseStack.translate(0, middle, 0);
			poseStack.mulPose(state.rotation);
			poseStack.translate(0, -middle, 0);
		} else {
			turn(state, poseStack, look.rocks() && state.shape.kind() == CraftKind.HULL);
		}
		poseStack.scale(-1, -1, 1);
		poseStack.translate(0, -MODEL_GROUND, 0);
		collector.submitModel(look.model(), state, poseStack, RenderTypes.entityCutout(look.texture()),
			state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		Exhausts.of(state.shape.model()).ifPresent(exhausts ->
			FlameRenderer.submit(poseStack, collector, exhausts, state.flame, state.ageInTicks));
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static void turn(CraftRenderState state, PoseStack poseStack, boolean rocks) {
		float pitch = rocks ? wave(state.ageInTicks * PITCH_SPEED, PITCH_IN_WAVES, state.shape.length()) : 0;
		float roll = rocks ? wave(state.ageInTicks * ROLL_SPEED, ROLL_IN_WAVES, state.shape.width()) : 0;
		float shotYaw = (state.yaw + state.moves.aimYaw()) * Mth.DEG_TO_RAD;
		float back = state.suspension.back();
		poseStack.translate(Mth.sin(shotYaw) * back, 0, -Mth.cos(shotYaw) * back);
		poseStack.mulPose(Axis.YP.rotationDegrees(180 - state.yaw));
		poseStack.mulPose(Axis.XP.rotationDegrees(pitch - state.pitch - state.suspension.pitch()));
		poseStack.mulPose(Axis.ZP.rotationDegrees(roll - state.roll));
	}

	private static float wave(float time, float size, double span) {
		return Mth.sin(time) * size / (float) span;
	}

	@Override
	protected AABB getBoundingBoxForCulling(CraftBody entity) {
		double reach = entity.length() / 2.0 + 2;
		if (entity.kind() == CraftKind.TETHER) {
			return entity.getBoundingBox().inflate(reach, HIGHEST_MAST, reach).expandTowards(0, -TetherMovement.ROPE, 0);
		}
		return entity.getBoundingBox().inflate(reach, HIGHEST_MAST, reach);
	}
}
