package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarInterior;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.CarPose;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import io.github.suhass3106.civilizations.sim.rail.train.RiderMode;
import io.github.suhass3106.civilizations.sim.rail.train.RiderSpot;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainMotion;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.train.TrainAnchor;
import io.github.suhass3106.civilizations.train.TrainEntity;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

public final class TrainRiders {
	public static final double BEHIND_LAST_CAR = 4 * CarKind.SCALE;
	private static final double STEP_DOWN = 1 / 16.0;

	private final Map<UUID, RiderSpot> spots = new HashMap<>();
	private final Map<UUID, UUID> anchors = new HashMap<>();
	private final Map<UUID, Input> lastInput = new HashMap<>();
	private final Set<UUID> shiftUsed = new HashSet<>();

	public static void register() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CivServer.find(server)
			.ifPresent(civ -> civ.trainBodies().riders().dismountOntoTrack(handler.getPlayer(), civ)));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> CivServer.find(server).ifPresent(civ ->
			server.getPlayerList().getPlayers().forEach(p -> civ.trainBodies().riders().dismountOntoTrack(p, civ))));
	}

	public Map<UUID, RiderSpot> spots() {
		return spots;
	}

	public Optional<RiderSpot> spot(UUID player) {
		return Optional.ofNullable(spots.get(player));
	}

	public Optional<TrainAnchor> anchor(ServerLevel level, UUID player) {
		UUID id = anchors.get(player);
		return id == null ? Optional.empty()
			: Optional.ofNullable(level.getEntity(id)).filter(TrainAnchor.class::isInstance).map(TrainAnchor.class::cast);
	}

	public InteractionResult interact(ServerPlayer player, TrainEntity car, CivServer civ) {
		Optional<TrainState> found = civ.state().rail.train(car.trainId());
		if (found.isEmpty()) {
			return InteractionResult.PASS;
		}
		TrainState train = found.get();
		RiderSpot current = spots.get(player.getUUID());
		if (current != null) {
			return current.trainId() == train.id ? sit(player, current, car.carIndex(), civ) : InteractionResult.PASS;
		}
		if (train.phase != TrainPhase.DOCKED) {
			return InteractionResult.FAIL;
		}
		return switch (car.kind()) {
			case COACH -> board(player, new RiderSpot(train.id, car.carIndex(), 0, 0, RiderMode.WALKING, RiderSpot.NO_SEAT));
			case LOCOMOTIVE -> {
				boolean drive = train.driverNotch == TrainState.NONE && canDrive(civ.state(), train, player);
				if (drive) {
					train.driverNotch = 0;
				}
				yield board(player, new RiderSpot(train.id, car.carIndex(), CarInterior.cabCentre(), 0,
					drive ? RiderMode.DRIVING : RiderMode.WALKING, RiderSpot.NO_SEAT));
			}
			case WAGON -> InteractionResult.PASS;
		};
	}

	private static boolean canDrive(CivWorldState state, TrainState train, ServerPlayer player) {
		return RailRules.canDrive(state, train, player.getUUID());
	}

	public InteractionResult board(ServerPlayer player, RiderSpot spot) {
		ServerLevel level = (ServerLevel) player.level();
		TrainAnchor anchor = CivEntities.TRAIN_ANCHOR.create(level, EntitySpawnReason.EVENT);
		if (anchor == null) {
			return InteractionResult.FAIL;
		}
		anchor.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
		anchor.show(spot);
		level.addFreshEntity(anchor);
		if (!player.startRiding(anchor, true, true)) {
			anchor.discard();
			return InteractionResult.FAIL;
		}
		spots.put(player.getUUID(), spot);
		anchors.put(player.getUUID(), anchor.getUUID());
		lastInput.put(player.getUUID(), player.getLastClientInput());
		return InteractionResult.SUCCESS;
	}

	private InteractionResult sit(ServerPlayer player, RiderSpot spot, int carIndex, CivServer civ) {
		if (spot.mode() != RiderMode.WALKING || spot.carIndex() != carIndex) {
			return InteractionResult.PASS;
		}
		Optional<TrainState> train = civ.state().rail.train(spot.trainId());
		if (train.isEmpty()) {
			return InteractionResult.PASS;
		}
		CarKind kind = train.get().cars.get(carIndex);
		Set<Integer> taken = spots.values().stream()
			.filter(s -> s.trainId() == spot.trainId() && s.carIndex() == carIndex && s.mode() == RiderMode.SEATED)
			.map(RiderSpot::seat)
			.collect(Collectors.toSet());
		int seats = civ.railSettings().coachSeats();
		OptionalInt seat = CarInterior.nearestFreeSeat(spot, kind, seats, taken);
		if (seat.isEmpty()) {
			return InteractionResult.FAIL;
		}
		double[] at = CarInterior.seats(kind, seats).get(seat.getAsInt());
		spots.put(player.getUUID(), spot.at(carIndex, at[0], at[1]).as(RiderMode.SEATED, seat.getAsInt()));
		return InteractionResult.SUCCESS;
	}

	public boolean mayDismount(ServerPlayer player, CivServer civ) {
		RiderSpot spot = spots.get(player.getUUID());
		if (spot == null) {
			return true;
		}
		boolean docked = civ.state().rail.train(spot.trainId()).map(t -> t.phase == TrainPhase.DOCKED).orElse(true);
		return spot.mode() != RiderMode.SEATED && docked && !shiftUsed.contains(player.getUUID());
	}

	public void tick(MinecraftServer server, CivServer civ) {
		RailNetwork network = civ.state().rail;
		for (UUID id : Set.copyOf(spots.keySet())) {
			ServerPlayer player = server.overworld().getPlayerByUUID(id) instanceof ServerPlayer p ? p : null;
			RiderSpot spot = spots.get(id);
			Optional<TrainState> train = network.train(spot.trainId());
			boolean riding = player != null && player.getVehicle() instanceof TrainAnchor anchor
				&& anchor.getUUID().equals(anchors.get(id));
			if (!riding || train.isEmpty()) {
				if (riding) {
					player.stopRiding();
				}
				forget(id, train.orElse(null));
				continue;
			}
			Input input = player.getLastClientInput();
			Input before = lastInput.getOrDefault(id, Input.EMPTY);
			lastInput.put(id, input);
			if (!input.shift()) {
				shiftUsed.remove(id);
			}
			spots.put(id, steer(player, spot, train.get(), input, before, network, civ));
		}
	}

	private RiderSpot steer(ServerPlayer player, RiderSpot spot, TrainState train, Input input, Input before,
			RailNetwork network, CivServer civ) {
		return switch (spot.mode()) {
			case SEATED -> {
				if (input.shift() && !before.shift()) {
					shiftUsed.add(player.getUUID());
					yield spot.at(spot.carIndex(), spot.localX(), 0).as(RiderMode.WALKING, RiderSpot.NO_SEAT);
				}
				yield spot;
			}
			case WALKING -> {
				Optional<TrainBodies.Placed> placed = TrainBodies.place(network, train, spot.carIndex());
				if (placed.isEmpty()) {
					yield spot;
				}
				double[] step = CarInterior.walkStep(player.getYRot(), placed.get().pose().yaw(), input.forward(),
					input.backward(), input.left(), input.right());
				yield CarInterior.move(train.cars, spot, step[0], step[1]);
			}
			case DRIVING -> {
				int change = (input.forward() && !before.forward() ? 1 : 0) - (input.backward() && !before.backward() ? 1 : 0);
				train.driverNotch = Math.max(0, Math.min(TrainMotion.MAX_NOTCH, Math.max(0, train.driverNotch) + change));
				player.sendOverlayMessage(Component.translatable("civilizations.rail.driver_notch",
					train.driverNotch, TrainMotion.MAX_NOTCH,
					String.format(Locale.ROOT, "%.1f", train.velocity * 20),
					Math.round(toStop(network, train))));
				yield spot;
			}
		};
	}

	private static double toStop(RailNetwork network, TrainState train) {
		if (train.route.isEmpty()) {
			return 0;
		}
		double end = TrainDispatch.chain(network, train).map(c -> TrainDispatch.stopDistance(network, train, c))
			.orElse(train.distance);
		return Math.max(0, Math.min(end, train.maxDistance) - train.distance);
	}

	public void placeAnchors(ServerLevel level, RailNetwork network) {
		for (Map.Entry<UUID, RiderSpot> entry : spots.entrySet()) {
			RiderSpot spot = entry.getValue();
			Optional<TrainState> train = network.train(spot.trainId());
			Optional<TrainAnchor> anchor = anchor(level, entry.getKey());
			if (train.isEmpty() || anchor.isEmpty()) {
				continue;
			}
			TrainBodies.place(network, train.get(), spot.carIndex()).ifPresent(placed -> {
				Vec3d at = CarInterior.world(placed.pose(), spot);
				anchor.get().snapTo(at.x(), at.y(), at.z(), placed.pose().yaw(), 0);
				anchor.get().show(spot);
				Vec3d track = placed.pose().position();
				anchor.get().dismountAt(new Vec3(track.x(), track.y() + STEP_DOWN, track.z()));
			});
		}
	}

	public void dismountOntoTrack(ServerPlayer player, CivServer civ) {
		RiderSpot spot = spots.get(player.getUUID());
		if (spot == null || !(player.getVehicle() instanceof TrainAnchor anchor)) {
			return;
		}
		Optional<TrainState> train = civ.state().rail.train(spot.trainId());
		train.flatMap(t -> TrainDispatch.chain(civ.state().rail, t).map(chain -> {
			double s = TrainDispatch.front(civ.state().rail, t) - t.length() - BEHIND_LAST_CAR;
			return CarPose.pointAt(chain, s);
		})).ifPresent(p -> anchor.dismountAt(new Vec3(p.x(), p.y() + STEP_DOWN, p.z())));
		player.stopRiding();
		forget(player.getUUID(), train.orElse(null));
	}

	private void forget(UUID id, TrainState train) {
		RiderSpot spot = spots.remove(id);
		anchors.remove(id);
		lastInput.remove(id);
		shiftUsed.remove(id);
		if (spot != null && spot.mode() == RiderMode.DRIVING && train != null) {
			train.driverNotch = TrainState.NONE;
		}
	}

	public boolean ridden(int trainId) {
		return spots.values().stream().anyMatch(s -> s.trainId() == trainId);
	}
}
