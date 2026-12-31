package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.military.craft.HullBoxes;
import io.github.suhass3106.civilizations.sim.military.craft.HullPush;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.craft.Ramming;
import io.github.suhass3106.civilizations.sim.military.craft.Ramming.Mover;
import io.github.suhass3106.civilizations.sim.military.craft.TrainHit;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.train.TrainEntity;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CraftCollision {
	private static final double LONGEST_CARRY = 4;
	private static final double STANDS_STILL = 0.02;
	private static final double HIGHEST_STEP = 1;
	private static final double SAME_DEPTH = 1.0E-6;
	private static final Map<Level, Set<CraftBody>> SOLID = Collections.synchronizedMap(new WeakHashMap<>());

	private CraftCollision() {
	}

	static void know(CraftBody body) {
		if (HullBoxes.isSolid(body.shape())) {
			SOLID.computeIfAbsent(body.level(), level -> Collections.newSetFromMap(new WeakHashMap<>())).add(body);
		}
	}

	static void forget(CraftBody body) {
		Set<CraftBody> known = SOLID.get(body.level());
		if (known != null) {
			known.remove(body);
		}
	}

	private static Stream<CraftBody> near(Level level, AABB area) {
		Set<CraftBody> known = SOLID.get(level);
		return known == null ? Stream.empty() : known.stream()
			.filter(body -> !body.isRemoved() && area(body).intersects(area));
	}

	private static AABB area(CraftBody body) {
		double reach = (body.length() + body.shape().width()) / 2;
		return AABB.ofSize(body.position(), 2 * reach, 2 * body.shape().height() + 4, 2 * reach);
	}

	public static boolean isStopped(Entity entity) {
		return !(entity instanceof ServerPlayer) && isSolidFor(entity);
	}

	private static boolean isSolidFor(Entity entity) {
		return (entity instanceof LivingEntity || entity instanceof ItemEntity) && !entity.isPassenger()
			&& !entity.isSpectator() && !entity.noPhysics
			&& !EntityType.getKey(entity.getType()).getNamespace().equals(CivilizationsMod.MOD_ID);
	}

	public static List<VoxelShape> with(Level level, Entity source, AABB area, List<VoxelShape> others) {
		if (source == null || !isStopped(source)) {
			return others;
		}
		List<VoxelShape> all = new ArrayList<>();
		Vec3 middle = area.getCenter();
		double reach = Math.max(area.getXsize(), area.getZsize());
		near(level, area).forEach(body ->
			HullBoxes.near(body.shape(), placement(body), new Vec3d(middle.x, middle.y, middle.z), reach).stream()
				.map(box -> new AABB(box.low().x(), box.low().y(), box.low().z(), box.high().x(), box.high().y(),
					box.high().z()))
				.filter(area::intersects).map(Shapes::create).forEach(all::add));
		if (all.isEmpty()) {
			return others;
		}
		all.addAll(others);
		return all;
	}

	static CraftMotion placement(CraftBody body) {
		return CraftMotion.at(new Vec3d(body.getX(), body.getY(), body.getZ()), body.getYRot());
	}

	public static boolean standsOnACraft(Entity entity) {
		return near(entity.level(), entity.getBoundingBox().inflate(1)).anyMatch(body ->
			HullBoxes.standsOn(body.shape(), placement(body), Vectors.of(entity.position()), entity.getBbWidth() / 2 + 1));
	}

	static boolean standsOn(CraftBody body, Entity entity) {
		return HullBoxes.isSolid(body.shape())
			&& HullBoxes.standsOn(body.shape(), placement(body), Vectors.of(entity.position()), entity.getBbWidth() / 2);
	}

	static void carry(CraftBody body, CraftMotion before) {
		CraftMotion after = placement(body);
		if (before == null || before.equals(after) || !HullBoxes.isSolid(body.shape())
				|| before.position().subtract(after.position()).length() > LONGEST_CARRY) {
			return;
		}
		body.level().getEntities(body, area(body).inflate(1), CraftCollision::isMovedHere)
			.forEach(entity -> carry(entity, body.shape(), before, after));
		body.shape().deck().ifPresent(deck -> carryAircraft(body, deck, before, after));
	}

	private static void carryAircraft(CraftBody ship, FlightDeck deck, CraftMotion before, CraftMotion after) {
		double deckY = before.position().y() + deck.height();
		double turn = Mth.wrapDegrees(after.yaw() - before.yaw());
		for (CraftBody other : ship.level().getEntitiesOfClass(CraftBody.class, area(ship).inflate(4),
				c -> c != ship && c.isAlive() && c.kind().flies())) {
			if (Math.abs(other.getY() - deckY) > 1.2 || Math.abs(other.motion().speed()) > 0.1) {
				continue;
			}
			DeckSpot spot = DeckSpot.at(other.motion().position(), before.position(), before.yaw());
			if (!deck.contains(spot, ship.shape().length())) {
				continue;
			}
			Vec3d nextPos = spot.world(after.position(), after.yaw(), deck.height());
			CraftMotion next = new CraftMotion(nextPos, Mth.wrapDegrees(other.motion().yaw() + turn),
				other.motion().pitch(), other.motion().roll(), other.motion().speed());
			other.moveTo(next);
			if (ship.level() instanceof ServerLevel level) {
				other.craftId().flatMap(id -> Crew.craft(CivServer.get(level.getServer()).state(), id))
					.ifPresent(craft -> craft.motion = next);
			}
		}
	}

	private static boolean isMovedHere(Entity entity) {
		return isStopped(entity) && (!entity.level().isClientSide()
			|| entity instanceof Player player && player.isLocalPlayer());
	}

	private static void carry(Entity entity, CraftShape shape, CraftMotion before, CraftMotion after) {
		double half = entity.getBbWidth() / 2;
		if (HullBoxes.standsOn(shape, before, Vectors.of(entity.position()), half)) {
			place(entity, HullBoxes.carried(shape, before, after, Vectors.of(entity.position())));
			float turn = (float) Mth.wrapDegrees(after.yaw() - before.yaw());
			entity.setYRot(entity.getYRot() + turn);
			entity.setYHeadRot(entity.getYHeadRot() + turn);
			return;
		}
		HullBoxes.pushedOut(shape, after, Vectors.of(entity.position()), half, entity.getBbHeight())
			.ifPresent(free -> place(entity, free));
	}

	private static void place(Entity entity, Vec3d place) {
		AABB there = entity.getBoundingBox().move(place.x() - entity.getX(), place.y() - entity.getY(),
			place.z() - entity.getZ());
		if (entity.level().noBlockCollision(entity, there.deflate(1.0E-5))) {
			entity.setPos(place.x(), place.y(), place.z());
		}
	}

	static List<CraftBody> others(CraftBody body) {
		return near(body.level(), area(body)).filter(other -> other != body).toList();
	}

	public static Flight stopped(CraftBody body, Flight before, Flight after) {
		boolean isBlocked = HullBoxes.isSolid(body.shape()) && others(body).stream()
			.anyMatch(other -> goesDeeper(body, before.motion(), after.motion(), other));
		return isBlocked ? before.stopped() : after;
	}

	private static boolean goesDeeper(CraftBody body, CraftMotion before, CraftMotion after, CraftBody other) {
		CraftMotion place = other.motion();
		if (Ramming.standsOnTheDeck(new Mover(body.shape(), after, Vec3d.ZERO),
				new Mover(other.shape(), place, Vec3d.ZERO))) {
			return false;
		}
		return goesDeeper(body, before, after, other.shape(), place);
	}

	private static boolean goesDeeper(CraftBody body, CraftMotion before, CraftMotion after, CraftShape other,
			CraftMotion place) {
		double depth = HullPush.apart(body.shape(), before, other, place).length();
		return depth > 0 && HullPush.apart(body.shape(), after, other, place).length() > depth + SAME_DEPTH;
	}

	static List<TrainEntity> trains(CraftBody body) {
		return body.level().getEntitiesOfClass(TrainEntity.class, area(body).inflate(CarKind.LOCOMOTIVE.length()),
			car -> !car.isRemoved());
	}

	static CraftMotion placement(TrainEntity car) {
		return CraftMotion.at(Vectors.of(car.position()), car.getYRot());
	}

	private static boolean goesIntoATrain(CraftBody body, CraftMotion before, CraftMotion after) {
		return trains(body).stream()
			.anyMatch(car -> goesDeeper(body, before, after, TrainHit.shape(car.kind()), placement(car)));
	}

	public static CraftMotion apart(CraftBody body, CraftMotion before, CraftMotion now) {
		if (body.kind() == CraftKind.RAIL && goesIntoATrain(body, before, now)) {
			return CraftMotion.at(before.position(), before.yaw());
		}
		boolean givesWay = body.kind() == CraftKind.TRACK || body.kind() == CraftKind.HULL;
		if (!givesWay || !HullBoxes.isSolid(body.shape())) {
			return now;
		}
		Vec3d push = near(body.level(), area(body)).filter(other -> other != body)
			.filter(other -> moves(now) || moves(other.motion()))
			.map(other -> HullPush.on(body.shape(), now, other.shape(), other.motion()))
			.reduce(Vec3d.ZERO, Vec3d::add);
		CraftMotion pushed = HullPush.pushed(before, now, push, body.profile().maxSpeed());
		return isFree(body, now.position(), pushed.position()) ? pushed : now;
	}

	private static boolean isFree(CraftBody body, Vec3d from, Vec3d to) {
		MotionGround ground = body.ground();
		return ground.height(to.x(), to.z()) - ground.height(from.x(), from.z()) <= HIGHEST_STEP
			&& (body.kind() != CraftKind.HULL || ground.waterDepth(to.x(), to.z()) >= body.shape().waterDepth());
	}

	private static boolean moves(CraftMotion motion) {
		return Math.abs(motion.speed()) > STANDS_STILL;
	}
}
