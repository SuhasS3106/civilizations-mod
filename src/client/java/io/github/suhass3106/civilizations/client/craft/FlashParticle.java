package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.MuzzleFlash;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class FlashParticle extends SingleQuadParticle {
	private static final int TICKS = 3;
	private static final float SMALL = 0.35F;
	private static final float LARGE = 1.6F;

	private final Vec3 speed;

	private FlashParticle(ClientLevel level, Vec3 place, Vec3 speed, TextureAtlasSprite sprite, float size) {
		super(level, place.x, place.y, place.z, sprite);
		this.speed = speed;
		quadSize = size;
		lifetime = TICKS;
		hasPhysics = false;
		roll = random.nextFloat() * Mth.TWO_PI;
		oRoll = roll;
	}

	static void register() {
		register(MuzzleFlash.SMALL, SMALL);
		register(MuzzleFlash.LARGE, LARGE);
	}

	private static void register(SimpleParticleType type, float size) {
		ParticleProviderRegistry.getInstance().register(type, sprites -> (options, level, x, y, z, xd, yd, zd, random) ->
			new FlashParticle(level, new Vec3(x, y, z), new Vec3(xd, yd, zd), sprites.get(random), size));
	}

	@Override
	public void tick() {
		xo = x;
		yo = y;
		zo = z;
		if (age++ >= lifetime) {
			remove();
			return;
		}
		setPos(x + speed.x, y + speed.y, z + speed.z);
	}

	@Override
	public float getQuadSize(float partialTick) {
		float part = Math.min(1, (age + partialTick) / lifetime);
		return quadSize * (1 - part * part);
	}

	@Override
	public int getLightCoords(float partialTick) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}
}
