package io.github.suhass3106.civilizations.client.show;

import io.github.suhass3106.civilizations.block.MovingPart;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.sim.show.Activity;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class PartEffects {
	private static final int REACH = 48;
	private static final int POUR_TICKS = 300;
	private static final int POUR_LASTS = 30;
	private static final int FLAME_TICKS = 60;
	private static final int SMOKE_TICKS = 400;

	private PartEffects() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(PartEffects::tick);
	}

	private static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused() || !LoadedParts.moves()) {
			return;
		}
		Vec3 eye = client.player.getEyePosition();
		for (MovingPartBlockEntity part : List.copyOf(LoadedParts.all())) {
			if (!part.isRemoved() && !part.buildingShow().isStopped() && LoadedParts.distance(part, eye) <= REACH) {
				show(client.level, part);
			}
		}
	}

	private static void show(ClientLevel level, MovingPartBlockEntity part) {
		BuildingShow show = part.buildingShow();
		boolean works = show.works();
		long now = level.getGameTime();
		switch (part.part()) {
			case FOUNTAIN_NOISE -> puff(level, part, show.pose() == 0, 1, ParticleTypes.SPLASH, 0.6, 0.6, 0.1);
			case GRINDSTONE_NOISE, HAMMER_NOISE -> puff(level, part, works, 12, ParticleTypes.CRIT, 0.4, 0, 0.1);
			case RIVET_NOISE -> puff(level, part, works, 9, ParticleTypes.ELECTRIC_SPARK, 3, -1, 0.1);
			case STEEL_NOISE -> puff(level, part, works && now % POUR_TICKS < POUR_LASTS, 1, ParticleTypes.LAVA, 1.5, 1, 0);
			case TURBINE_NOISE -> puff(level, part, works, 25, ParticleTypes.ELECTRIC_SPARK, 2, 1, 0.1);
			case BUBBLE_NOISE -> puff(level, part, works, 6, ParticleTypes.BUBBLE_POP, 1.5, 0, 0.05);
			case PIT_CAGE -> puff(level, part, works, 8, ParticleTypes.SMOKE, 1.2, 0, 0);
			case TROLLEY_FIRST, TROLLEY_SECOND, TROLLEY_THIRD ->
				puff(level, part, works, 10, ParticleTypes.ELECTRIC_SPARK, 3, -8, 0.1);
			case PORTAL_DOOR -> puff(level, part, works, 1, ParticleTypes.PORTAL, 1.5, 1, 0.5);
			case PORTAL_CRYSTAL -> puff(level, part, part.clock().isOnATrip(), 1, ParticleTypes.WITCH, 1, 0, 0.1);
			case MORSE_KEY -> puff(level, part, part.clock().isOnATrip(), 8, ParticleTypes.ELECTRIC_SPARK, 0.1, 0.2, 0.05);
			case FIRE_BOWL -> puff(level, part, show.activity() == Activity.ALARM, 5, ParticleTypes.SMOKE, 0.3, 0.7, 0.02);
			case RAIL_FIRST, RAIL_SECOND, RAIL_THIRD, RAIL_FOURTH -> launch(level, part);
			default -> {
			}
		}
	}

	private static void launch(ClientLevel level, MovingPartBlockEntity rail) {
		boolean isTheEmptyRail = rail.part().ordinal() - MovingPart.RAIL_FIRST.ordinal() == rail.buildingShow().pose();
		puff(level, rail, isTheEmptyRail && rail.clock().cameDownInTheLast(FLAME_TICKS), 1, ParticleTypes.FLAME, 0.8, 0, 0.1);
		puff(level, rail, isTheEmptyRail && rail.clock().cameDownInTheLast(SMOKE_TICKS), 3,
			ParticleTypes.CAMPFIRE_COSY_SMOKE, 1, 0, 0.05);
	}

	private static void puff(ClientLevel level, MovingPartBlockEntity part, boolean happens, int oneIn,
			ParticleOptions particle, double spread, double up, double speed) {
		RandomSource random = level.getRandom();
		if (happens && random.nextInt(oneIn) == 0) {
			Vec3 middle = Vec3.atCenterOf(part.getBlockPos());
			level.addParticle(particle, middle.x + spread * random.nextGaussian() / 2, middle.y + up,
				middle.z + spread * random.nextGaussian() / 2, speed * random.nextGaussian(), speed * random.nextDouble(),
				speed * random.nextGaussian());
		}
	}
}
