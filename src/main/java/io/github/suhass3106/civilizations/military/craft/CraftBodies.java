package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Production;
import io.github.suhass3106.civilizations.sim.military.air.CarrierDeck;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftFuel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.DiveMovement;
import io.github.suhass3106.civilizations.sim.military.craft.Glide;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class CraftBodies {
	private static final int INTERVAL = 10;
	private static final double STRAIGHT_DOWN = 90;

	private final Map<Integer, CraftBody> bodies = new HashMap<>();
	private final CraftGuns guns = new CraftGuns();
	private final VehicleDriving vehicles = new VehicleDriving();
	private final RailCrafts onRails = new RailCrafts();

	public static void register() {
		HitReports.register();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			CivServer civ = CivServer.get(server);
			civ.craftBodies().tick(server, civ);
		});
	}

	static boolean mayBoard(ServerPlayer player, CraftBody body) {
		if (body.craftId().isEmpty()) {
			return true;
		}
		CivWorldState state = CivServer.get(player.level().getServer()).state();
		Optional<Craft> craft = Crew.craft(state, body.craftId().get()).filter(c -> c.care.isReady());
		return craft.isPresent() && (craft.get().isForEverybody()
			|| Attackers.kingdom(state, player).stream().anyMatch(kingdom -> kingdom == craft.get().kingdomId));
	}

	public Optional<CraftBody> body(int craftId) {
		return Optional.ofNullable(bodies.get(craftId)).filter(body -> !body.isRemoved());
	}

	public List<CraftBody> in(ServerLevel level) {
		return bodies.values().stream().filter(body -> !body.isRemoved() && body.level() == level).toList();
	}

	public List<CraftSections.Place> onRails() {
		return onRails.places();
	}

	public CraftGuns guns() {
		return guns;
	}

	public void tick(MinecraftServer server, CivServer civ) {
		ServerLevel level = server.overworld();
		boolean isTimeForAll = level.getGameTime() % INTERVAL == 0;
		if (isTimeForAll) {
			update(civ, level);
		}
		onRails.tick(civ, bodies, isTimeForAll);
		for (Map.Entry<Integer, CraftBody> entry : List.copyOf(bodies.entrySet())) {
			Crew.craft(civ.state(), entry.getKey()).filter(craft -> !entry.getValue().isRemoved()).ifPresent(craft -> {
				follow(level, civ, craft, entry.getValue());
				guns.tick(level, civ, craft, entry.getValue());
			});
		}
	}

	public void update(CivServer civ, ServerLevel level) {
		CivWorldState state = civ.state();
		bodies.entrySet().removeIf(entry -> {
			boolean wanted = !entry.getValue().isRemoved()
				&& Crew.craft(state, entry.getKey())
					.filter(craft -> !entry.getValue().getPassengers().isEmpty() || isActive(level, craft)).isPresent();
			if (!wanted) {
				entry.getValue().discard();
			}
			return !wanted;
		});
		vehicles.keep(bodies.keySet());
		for (Craft craft : state.military.crafts) {
			if (!bodies.containsKey(craft.id) && isActive(level, craft)) {
				CivilizationsMod.MILITARY.catalog().unit(craft.typeId)
					.flatMap(type -> CraftBody.spawn(level, CraftShape.of(type), start(level, civ, craft, type), craft.id))
					.ifPresent(body -> bodies.put(craft.id, body));
			}
			craft.bodied = bodies.containsKey(craft.id);
			craft.steered &= craft.bodied;
			if (!craft.bodied) {
				craft.playerSeats = Set.of();
			}
		}
	}

	private static boolean isActive(ServerLevel level, Craft craft) {
		Vec3d place = craft.motion.position();
		return !craft.stowed && !place.equals(Vec3d.ZERO)
			&& level.isPositionEntityTicking(BlockPos.containing(place.x(), place.y(), place.z()));
	}

	private static CraftMotion start(ServerLevel level, CivServer civ, Craft craft, UnitType type) {
		if (Production.needsRails(type)) {
			return Production.onTheRails(civ.state(), type, craft.motion, Production.RAIL_REACH)
				.orElseGet(() -> onTheGround(level, craft.motion));
		}
		if (craft.mission == null || !craft.mission.manoeuvre().flies()) {
			if (CarrierDeck.standsOnADeck(civ.state(), CivilizationsMod.MILITARY.catalog(), craft)) {
				return craft.motion;
			}
			CraftMotion ground = onTheGround(level, craft.motion);
			if (CraftKind.of(type.movement().kind()).flies()) {
				craft.motion = ground;
			}
			Vec3d placed = bodyPosition(civ, craft, ground.position().y());
			return CraftMotion.at(placed, ground.yaw());
		}
		craft.motion = AircraftFlight.start(level, craft, type);
		return craft.motion;
	}

	private static CraftMotion onTheGround(ServerLevel level, CraftMotion motion) {
		Vec3d place = motion.position();
		double height = new LevelGround(level, place.y()).height(place.x(), place.z());
		return CraftMotion.at(new Vec3d(place.x(), height, place.z()), motion.yaw());
	}

	public static Vec3d bodyPosition(CivServer civ, Craft craft, double surfaceY) {
		return DiveMovement.renderPosition(civ.state(), CivilizationsMod.MILITARY.catalog(), craft, surfaceY);
	}

	private static MotionGround diveGround(CivServer civ, Craft craft, MotionGround base) {
		return new MotionGround() {
			@Override
			public double height(double x, double z) {
				return bodyPosition(civ, craft, base.height(x, z)).y();
			}

			@Override
			public double waterDepth(double x, double z) {
				return base.waterDepth(x, z);
			}

			@Override
			public boolean ready(int chunkX, int chunkZ) {
				return base.ready(chunkX, chunkZ);
			}
		};
	}

	private Vec3d place(Craft craft) {
		return body(craft.id).map(body -> body.motion().position()).orElse(craft.motion.position());
	}

	private void follow(ServerLevel level, CivServer civ, Craft craft, CraftBody body) {
		CivilizationsMod.MILITARY.catalog().unit(craft.typeId).ifPresent(type -> {
			double capacity = type.supply().tank();
			double percent = capacity > 0 ? Math.clamp(craft.fuel / capacity, 0, 1) : 1;
			body.setFuel((float) CraftFuel.speedFactor(type, craft), (float) percent);
			body.showHealth(type, craft);
		});
		craft.playerSeats = body.seats().humanSeats();
		if (DroneControl.tick(level, civ, craft, body)) {
			return;
		}
		craft.steered = body.driver().isPresent();
		if (craft.steered) {
			craft.motion = body.motion();
			craft.boostedWay += body.takeBoostedWay();
			craft.mission = null;
			civ.markDirty();
		} else if (craft.mission != null) {
			AircraftFlight.step(level, civ.state(), craft, body);
			civ.markDirty();
		} else if (body.kind() == CraftKind.TETHER) {
			body.moveTo(body.movement().step(body.motion(), new CraftControl(0, 0, body.motion().yaw(), STRAIGHT_DOWN, true),
				body.profile(), body.ground()));
			craft.motion = body.motion();
		} else if (body.kind().flies()) {
			if (craft.crew.containsKey(Crew.DRIVER) && body.isInTheAir()) {
				AircraftFlight.circle(craft, body);
				civ.markDirty();
			} else {
				flyEmpty(level, civ, craft, body);
			}
		} else if (ShipSteering.steer(civ.state(), craft, body, guns, this::place, level.getGameTime())) {
			CraftMotion current = body.motion();
			double surface = body.ground().height(current.position().x(), current.position().z());
			Vec3d placed = bodyPosition(civ, craft, surface);
			if (placed.y() != current.position().y()) {
				body.moveTo(new CraftMotion(new Vec3d(current.position().x(), placed.y(), current.position().z()),
					current.yaw(), current.pitch(), current.roll(), current.speed()));
			}
			civ.markDirty();
		} else if (!vehicles.drive(level, civ.state(), craft, body)) {
			body.moveTo(Glide.step(body.motion(), craft.motion, diveGround(civ, craft, body.ground())));
		}
	}

	private static void flyEmpty(ServerLevel level, CivServer civ, Craft craft, CraftBody body) {
		if (!body.fliesEmpty()) {
			if (!craft.motion.equals(body.motion())) {
				body.moveTo(craft.motion);
			}
			if (CarrierDeck.standsOnADeck(civ.state(), CivilizationsMod.MILITARY.catalog(), craft)) {
				return;
			}
		}
		CraftMotion before = body.motion();
		double impact = body.flyEmpty();
		if (!before.equals(body.motion())) {
			craft.motion = body.motion();
			civ.markDirty();
		}
		Crash.into(level, civ, body, craft, impact);
	}
}
