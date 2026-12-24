package io.github.suhass3106.civilizations.client.river;

import io.github.suhass3106.civilizations.river.RiverCurrent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

final class RiverRipple extends SingleQuadParticle {
	private static final double BLOCKS_PER_TICK = 0.16;
	private static final double PIXELS = 16;
	private static final float HALF_BLOCK = 0.5F;
	private static final int SHORTEST_LIFE = 40;
	private static final int EXTRA_LIFE = 50;
	private static final int FADE_TICKS = 12;
	private static final FacingCameraMode FLAT = (rotation, camera, partialTick) -> rotation.rotationX(-Mth.HALF_PI);

	private final boolean mirrored;
	private double exactX;
	private double exactZ;

	RiverRipple(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
		super(level, x, y, z, sprite);
		mirrored = random.nextBoolean();
		exactX = x;
		exactZ = z;
		quadSize = HALF_BLOCK;
		lifetime = SHORTEST_LIFE + random.nextInt(EXTRA_LIFE);
		hasPhysics = false;
		int water = BiomeColors.getAverageWaterColor(level, BlockPos.containing(x, y, z));
		setColor(ARGB.redFloat(water), ARGB.greenFloat(water), ARGB.blueFloat(water));
		setAlpha(0);
		snapToPixels();
	}

	@Override
	public void tick() {
		if (age++ >= lifetime) {
			remove();
			return;
		}
		BlockPos pos = BlockPos.containing(exactX, y, exactZ);
		Vec3 current = level.getFluidState(pos).is(Fluids.WATER) ? RiverCurrent.at(level, pos) : Vec3.ZERO;
		if (current.lengthSqr() == 0) {
			lifetime = Math.min(lifetime, age + FADE_TICKS);
		}
		exactX += current.x * BLOCKS_PER_TICK;
		exactZ += current.z * BLOCKS_PER_TICK;
		snapToPixels();
		setAlpha(Mth.clamp(Math.min(age, lifetime - age) / (float) FADE_TICKS, 0, 1));
	}

	private void snapToPixels() {
		setPos(Math.round(exactX * PIXELS) / PIXELS, y, Math.round(exactZ * PIXELS) / PIXELS);
		xo = x;
		yo = y;
		zo = z;
	}

	@Override
	protected float getU0() {
		return mirrored ? super.getU1() : super.getU0();
	}

	@Override
	protected float getU1() {
		return mirrored ? super.getU0() : super.getU1();
	}

	@Override
	public FacingCameraMode getFacingCameraMode() {
		return FLAT;
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}
}
