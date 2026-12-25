package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.PowderLoss;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class PowderStore {
	private static final Blast BLAST = new Blast(4, Blasts.LARGEST_RADIUS, Blasts.MOST_BLOCKS);
	private static final double HEIGHT = 1.5;

	private PowderStore() {
	}

	public static boolean blast(ServerLevel level, Village village, Building building) {
		CivServer civ = CivServer.get(level.getServer());
		if (PowderLoss.burn(village) == 0) {
			return false;
		}
		civ.markDirty();
		Kingdoms.of(civ.state(), village.id).ifPresent(owner -> civ.state().kingdoms.stream()
			.filter(enemy -> Wars.atWar(civ.state(), owner.id, enemy.id)).findFirst()
			.ifPresent(enemy -> Blasts.explode(level, middle(building), BLAST, enemy.id)));
		return true;
	}

	private static Vec3 middle(Building building) {
		double x = building.footprint().stream().mapToDouble(Pos::x).average().orElse(building.origin().x());
		double z = building.footprint().stream().mapToDouble(Pos::z).average().orElse(building.origin().z());
		return new Vec3(x + 0.5, building.origin().y() + HEIGHT, z + 0.5);
	}
}
