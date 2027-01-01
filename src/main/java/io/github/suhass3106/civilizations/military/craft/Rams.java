package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.HullBoxes;
import io.github.suhass3106.civilizations.sim.military.craft.Ramming;
import io.github.suhass3106.civilizations.sim.military.craft.Ramming.Mover;
import io.github.suhass3106.civilizations.sim.military.craft.TrainHit;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.train.TrainEntity;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerLevel;

final class Rams {
	private Rams() {
	}

	static void check(ServerLevel level, CraftBody body) {
		if (body.driver().isEmpty() && !body.fliesEmpty() || !HullBoxes.isSolid(body.shape())) {
			return;
		}
		if (body.kind() == CraftKind.RAIL) {
			checkTrains(level, body);
		}
		for (CraftBody other : CraftCollision.others(body)) {
			if (body.isRemoved()) {
				return;
			}
			if (Ramming.touches(body.mover(), other.mover()) && body.startsToTouch(other)) {
				hit(level, body, other);
			}
		}
	}

	private static void hit(ServerLevel level, CraftBody body, CraftBody other) {
		Mover one = body.mover();
		Mover two = other.mover();
		double speed = Ramming.hitSpeed(one, two);
		CraftHits.ram(level, other, body, Ramming.lostShare(two.shape(), one.shape(), speed));
		CraftHits.ram(level, body, other, Ramming.lostShare(one.shape(), two.shape(), speed));
	}

	private static void checkTrains(ServerLevel level, CraftBody body) {
		RailNetwork network = CivServer.get(level.getServer()).state().rail;
		for (TrainEntity car : CraftCollision.trains(body)) {
			network.train(car.trainId()).ifPresent(train -> {
				Mover one = body.mover();
				Mover two = new Mover(TrainHit.shape(car.kind()), CraftCollision.placement(car), velocity(network, train));
				if (Ramming.touches(one, two) && body.startsToTouch(car)) {
					double speed = Ramming.hitSpeed(one, two);
					CivServer civ = CivServer.get(level.getServer());
					TrainHit.on(civ.state(), train, Ramming.lostShare(two.shape(), one.shape(), speed));
					RailMaintenance.hit(civ.state(), RailEdge.NONE, new Vec3d(car.getX(), car.getY(), car.getZ()),
						RailMaintenance.GAP_RADIUS);
					civ.markDirty();
					CraftHits.ram(level, body, car, Ramming.lostShare(one.shape(), two.shape(), speed));
				}
			});
		}
	}

	private static Vec3d velocity(RailNetwork network, TrainState train) {
		return TrainDispatch.chain(network, train)
			.map(chain -> chain.tangentAt(TrainDispatch.front(network, train)).scale(train.velocity)).orElse(Vec3d.ZERO);
	}
}
