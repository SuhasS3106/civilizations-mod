package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.placement.PathWalk;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import net.minecraft.core.BlockPos;

public final class FarWalk {
	private FarWalk() {
	}

	public static Optional<BlockPos> leg(CitizenEntity body, BlockPos target) {
		return body.village().filter(village -> !village.paths.isEmpty())
			.flatMap(village -> PathWalk.next(village.paths, Positions.toPos(body.blockPosition()), Positions.toPos(target)))
			.map(Positions::toBlockPos);
	}

	public static BlockPos next(CitizenEntity body, BlockPos target) {
		return leg(body, target).orElse(target);
	}
}
