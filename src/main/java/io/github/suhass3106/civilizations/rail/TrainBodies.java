package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.CarPose;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections;
import io.github.suhass3106.civilizations.sim.rail.train.Lookahead;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.train.TrainEntity;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TrainBodies {
	private static final double PUSH = 0.3;
	private static final double PUSH_REACH = 1.6 * CarKind.SCALE;
	private static final double PUSH_HEIGHT = 3 * CarKind.SCALE;

	public record Car(int trainId, int carIndex) {
	}

	public record Placed(CarPose pose, CarKind kind, RouteChain chain) {
	}

	private final Map<Car, UUID> entities = new HashMap<>();
	private final TrainRiders riders = new TrainRiders();

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> CivServer.find(server)
			.ifPresent(civ -> civ.trainBodies().tick(server, civ)));
	}

	public static Optional<RouteChain> chain(RailNetwork network, TrainState train) {
		if (!train.route.isEmpty()) {
			return TrainDispatch.chain(network, train.route);
		}
		if (train.platformEdgeId == TrainState.NONE) {
			return Optional.empty();
		}
		return TrainDispatch.chain(network, TrainDispatch.dockedParts(network, train));
	}

	public static double front(RailNetwork network, TrainState train) {
		return train.route.isEmpty() ? TrainDispatch.dockedFront(network, train) : train.distance;
	}

	public static Optional<Placed> place(RailNetwork network, TrainState train, int carIndex) {
		return chain(network, train).map(chain -> {
			CarKind kind = train.cars.get(carIndex);
			double ahead = front(network, train) - train.distance;
			double s = train.carCentre(carIndex) + ahead;
			return new Placed(CarPose.of(chain, s, kind.halfWheelbase()), kind, chain);
		});
	}

	public Optional<TrainEntity> entity(ServerLevel level, int trainId, int carIndex) {
		UUID id = entities.get(new Car(trainId, carIndex));
		return id == null ? Optional.empty()
			: Optional.ofNullable(level.getEntity(id)).filter(TrainEntity.class::isInstance).map(TrainEntity.class::cast)
				.filter(Entity::isAlive);
	}

	public void tick(MinecraftServer server, CivServer civ) {
		ServerLevel level = server.overworld();
		RailNetwork network = civ.state().rail;
		Set<Car> live = new HashSet<>();
		for (TrainState train : network.trains) {
			for (int i = 0; i < train.cars.size(); i++) {
				Optional<Placed> placed = place(network, train, i);
				if (placed.isEmpty()) {
					continue;
				}
				Car car = new Car(train.id, i);
				Vec3d p = placed.get().pose().position();
				if (!level.isPositionEntityTicking(BlockPos.containing(p.x(), p.y(), p.z()))) {
					continue;
				}
				live.add(car);
				TrainEntity entity = entity(level, train.id, i).orElseGet(() -> spawn(level, car, placed.get().kind()));
				if (entity == null) {
					live.remove(car);
					continue;
				}
				CarPose pose = placed.get().pose();
				entity.snapTo(p.x(), p.y(), p.z(), pose.yaw(), pose.pitch());
				entity.showPhase(train.phase);
				if (i == 0) {
					push(level, pose, placed.get().kind(), train);
				}
			}
		}
		riders.tick(server, civ);
		riders.placeAnchors(level, network);
		for (TrainState train : network.trains) {
			train.maxDistance = Math.min(CraftSections.limit(network, train, civ.craftBodies().onRails()),
				riders.ridden(train.id) ? limit(level, network, train, civ) : Double.POSITIVE_INFINITY);
		}
		for (Car car : Set.copyOf(entities.keySet())) {
			if (!live.contains(car)) {
				entity(level, car.trainId(), car.carIndex()).ifPresent(Entity::discard);
				entities.remove(car);
			}
		}
	}

	public TrainRiders riders() {
		return riders;
	}

	private static double limit(ServerLevel level, RailNetwork network, TrainState train, CivServer civ) {
		if (train.route.isEmpty()) {
			return Double.POSITIVE_INFINITY;
		}
		Optional<RouteChain> chain = TrainDispatch.chain(network, train.route);
		List<RailEdge> parts = train.route.stream().map(p -> network.edge(p.edgeId()).orElse(null)).toList();
		if (chain.isEmpty() || parts.contains(null)) {
			return train.distance;
		}
		RailSettings settings = civ.railSettings();
		return Lookahead.limit(chain.get(), parts, train.distance, settings.maxSpeed(), settings.deceleration(),
			chunk -> level.isPositionEntityTicking(new BlockPos((chunk.x() << 4) + 8, level.getMinY(), (chunk.z() << 4) + 8)));
	}

	private TrainEntity spawn(ServerLevel level, Car car, CarKind kind) {
		TrainEntity entity = CivEntities.TRAIN.create(level, EntitySpawnReason.EVENT);
		if (entity == null) {
			return null;
		}
		entity.bind(car.trainId(), car.carIndex(), kind);
		level.addFreshEntity(entity);
		entities.put(car, entity.getUUID());
		return entity;
	}

	private static void push(ServerLevel level, CarPose pose, CarKind kind, TrainState train) {
		if (train.velocity <= 0) {
			return;
		}
		Vec3d nose = pose.toWorld(kind.length() / 2, 0, 0);
		AABB box = new AABB(nose.x(), nose.y(), nose.z(), nose.x(), nose.y() + PUSH_HEIGHT, nose.z()).inflate(PUSH_REACH, 0, PUSH_REACH);
		Vec3d right = pose.toWorld(0, 0, 1).subtract(pose.position());
		for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box, e -> !e.isPassenger())) {
			Vec3d off = new Vec3d(mob.getX(), mob.getY(), mob.getZ()).subtract(pose.position());
			double side = off.dot(right) >= 0 ? PUSH : -PUSH;
			mob.push(new Vec3(right.x() * side, 0.05, right.z() * side));
			mob.hurtMarked = true;
		}
	}
}
