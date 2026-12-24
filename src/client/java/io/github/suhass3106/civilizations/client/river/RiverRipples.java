package io.github.suhass3106.civilizations.client.river;

import io.github.suhass3106.civilizations.river.RiverCurrent;
import io.github.suhass3106.civilizations.river.RiverParticles;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.Fluids;

final class RiverRipples {
	private static final int REACH = 40;
	private static final double RIPPLES_PER_BLOCK_EACH_TICK = 0.01;
	private static final double SURFACE = 0.895;
	private static final double LAYERS = 0.01;

	private RiverRipples() {
	}

	static void register() {
		ParticleProviderRegistry.getInstance().register(RiverParticles.RIPPLE, sprites ->
			(type, level, x, y, z, xd, yd, zd, random) -> new RiverRipple(level, x, y, z, sprites.get(random)));
		ClientTickEvents.END_LEVEL_TICK.register(RiverRipples::tick);
	}

	private static void tick(ClientLevel level) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (player == null) {
			return;
		}
		RandomSource random = level.getRandom();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int attempt = attempts(client); attempt > 0; attempt--) {
			double x = player.getX() + (random.nextDouble() * 2 - 1) * REACH;
			double z = player.getZ() + (random.nextDouble() * 2 - 1) * REACH;
			pos.set(x, level.getSeaLevel() - 1, z);
			if (RiverCurrent.at(level, pos).lengthSqr() > 0 && level.getFluidState(pos).is(Fluids.WATER)
					&& level.getBlockState(pos.above()).isAir()) {
				client.particleEngine.createParticle(RiverParticles.RIPPLE,
					x, pos.getY() + SURFACE + random.nextDouble() * LAYERS, z, 0, 0, 0);
			}
		}
	}

	private static int attempts(Minecraft client) {
		int all = (int) (4 * REACH * REACH * RIPPLES_PER_BLOCK_EACH_TICK);
		return switch (client.options.particles().get()) {
			case ALL -> all;
			case DECREASED -> all / 2;
			case MINIMAL -> all / 4;
		};
	}
}
