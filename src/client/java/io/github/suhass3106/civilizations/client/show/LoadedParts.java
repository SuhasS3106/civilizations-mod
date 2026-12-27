package io.github.suhass3106.civilizations.client.show;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.sim.show.PartBudget;
import io.github.suhass3106.civilizations.sim.show.PartBudget.Candidate;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

final class LoadedParts {
	private static final int INTERVAL = 10;
	private static final Set<MovingPartBlockEntity> ALL = Collections.newSetFromMap(new IdentityHashMap<>());
	private static Set<MovingPartBlockEntity> drawn = Set.of();
	private static int ticks;

	private LoadedParts() {
	}

	static void register() {
		ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof MovingPartBlockEntity part) {
				ALL.add(part);
			}
		});
		ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof MovingPartBlockEntity part) {
				ALL.remove(part);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(LoadedParts::tick);
	}

	static Set<MovingPartBlockEntity> all() {
		return ALL;
	}

	static boolean isDrawn(MovingPartBlockEntity part) {
		return drawn.contains(part);
	}

	static double distance(MovingPartBlockEntity part, Vec3 eye) {
		return Math.sqrt(part.getBlockPos().distToCenterSqr(eye));
	}

	private static void tick(Minecraft client) {
		if (client.level == null || client.player == null) {
			ALL.clear();
			drawn = Set.of();
			return;
		}
		if (ticks++ % INTERVAL != 0) {
			return;
		}
		ALL.removeIf(part -> part.isRemoved() || part.getLevel() != client.level);
		Vec3 eye = client.player.getEyePosition();
		List<Candidate<MovingPartBlockEntity>> candidates = ALL.stream()
			.filter(part -> !part.buildingShow().isGone())
			.map(part -> new Candidate<>(part, distance(part, eye), PartMesh.faces(part.part()), part.part().reach()))
			.toList();
		Set<MovingPartBlockEntity> nearest = Collections.newSetFromMap(new IdentityHashMap<>());
		nearest.addAll(PartBudget.nearest(candidates));
		drawn = nearest;
	}

	static boolean moves() {
		return CivilizationsMod.CONFIG.structureAnimation();
	}
}
