package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.BodySides;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.military.siege.Structures;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.news.SquadSight;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequests;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class GunTargets {
	static final double NEAREST_SHOT = 8;
	private static final double NEAR_THE_TARGET = 3;
	private static final double BESIDE_THE_LINE = 1;
	private static final double CHEST = 1;
	private static final double OBSERVER_SIGHT = 48;
	private static final double SIGHT_FOR_A_LOCK = Math.cos(Math.toRadians(10));

	private final ServerLevel level;
	private final CivWorldState state;
	private final Craft craft;
	private final CraftBody body;

	GunTargets(ServerLevel level, Craft craft, CraftBody body) {
		this.level = level;
		this.state = CivServer.get(level.getServer()).state();
		this.craft = craft;
		this.body = body;
	}

	Stream<Vec3> inOrder(WeaponType weapon) {
		if (weapon.guided()) {
			return craft.isAPost() ? crafts(weapon) : Stream.concat(crafts(weapon), building(weapon).stream());
		}
		return Stream.concat(gate(weapon), Stream.concat(units(weapon),
			building(weapon).stream()));
	}

	private Stream<Vec3> gate(WeaponType weapon) {
		return Gates.enemyNear(state, craft.kingdomId, place(), weapon.reach())
			.filter(gate -> gate.distance(place()) >= NEAREST_SHOT)
			.map(gate -> new Vec3(gate.middle().x(), gate.middle().y(), gate.middle().z())).stream();
	}

	private Stream<Vec3> units(WeaponType weapon) {
		boolean soldiersFirst = HelpRequests.answeredBy(state, craft)
			.filter(request -> request.target() == HelpRequest.Target.SOLDIERS).isPresent();
		return soldiersFirst ? Stream.concat(soldiers(weapon), crafts(weapon))
			: Stream.concat(crafts(weapon), soldiers(weapon));
	}

	private Vec3 middle() {
		return HelpRequests.answeredBy(state, craft).map(HelpRequest::place)
			.map(place -> new Vec3(place.x(), place.y(), place.z())).orElse(body.position());
	}

	private Stream<Vec3> crafts(WeaponType weapon) {
		Vec3 middle = middle();
		return enemyCrafts(weapon).sorted(Comparator.comparingDouble(other -> other.distanceToSqr(middle)))
			.map(GunTargets::middle);
	}

	private Stream<CraftBody> enemyCrafts(WeaponType weapon) {
		return level.getEntitiesOfClass(CraftBody.class, body.getBoundingBox().inflate(weapon.reach()), this::isEnemy)
			.stream().filter(other -> isInReach(other.position(), weapon) && isSeen(other) && mayFollow(other, weapon));
	}

	private static Vec3 middle(CraftBody other) {
		return other.position().add(0, other.shape().height() / 2, 0);
	}

	private boolean mayFollow(CraftBody other, WeaponType weapon) {
		return !weapon.guided() || !craft.isAPost()
			|| other.craftId().filter(id -> Radar.isAContact(state, craft.kingdomId, id)).isPresent();
	}

	Optional<Craft> followed(WeaponType weapon, Vec3 target) {
		return enemyCrafts(weapon).filter(other -> middle(other).distanceTo(target) <= NEAR_THE_TARGET)
			.min(Comparator.comparingDouble(other -> middle(other).distanceToSqr(target)))
			.flatMap(CraftBody::craftId).flatMap(id -> Crew.craft(state, id));
	}

	Optional<Vec3> inSight(WeaponType weapon, Vec3 eyes, Vec3 look) {
		return enemyCrafts(weapon).map(GunTargets::middle)
			.filter(place -> place.subtract(eyes).normalize().dot(look) >= SIGHT_FOR_A_LOCK)
			.max(Comparator.comparingDouble(place -> place.subtract(eyes).normalize().dot(look)));
	}

	private boolean isSeen(CraftBody other) {
		return other.craftId().flatMap(id -> Crew.craft(state, id))
			.filter(found -> !SeaSight.sees(state, CivilizationsMod.MILITARY.catalog(), craft.kingdomId, found)).isEmpty();
	}

	private boolean isEnemy(Entity entity) {
		if (craft.isForEverybody()) {
			return entity != body && entity instanceof CraftBody other
				&& other.craftId().flatMap(id -> Crew.craft(state, id)).filter(Craft::isForEverybody).isPresent();
		}
		return Attackers.kingdom(state, entity).stream()
			.anyMatch(kingdom -> Sides.relation(state, craft.kingdomId, kingdom) == Relation.ENEMY);
	}

	private Stream<Vec3> soldiers(WeaponType weapon) {
		Vec3 middle = middle();
		return level.getEntitiesOfClass(SoldierBody.class, body.getBoundingBox().inflate(weapon.reach()),
				soldier -> soldier.isAlive() && BodySides.isEnemyOf(state, craft.kingdomId, soldier)).stream()
			.filter(soldier -> isInReach(soldier.position(), weapon))
			.sorted(Comparator.comparingDouble(soldier -> soldier.distanceToSqr(middle)))
			.map(soldier -> soldier.position().add(0, weapon.aim().flat() ? CHEST : 0, 0));
	}

	private Optional<Vec3> building(WeaponType weapon) {
		LevelGround ground = new LevelGround(level, body.getY());
		return enemyTowns()
			.flatMap(town -> Bombardment.nearest(state, town, place()).stream())
			.map(building -> building.origin())
			.map(origin -> new Vec3(origin.x() + 0.5, ground.height(origin.x() + 0.5, origin.z() + 0.5) + CHEST,
				origin.z() + 0.5))
			.filter(place -> isInReach(place, weapon))
			.min(Comparator.comparingDouble(place -> place.distanceToSqr(body.position())));
	}

	private Stream<Village> enemyTowns() {
		return List.copyOf(state.villages).stream().filter(this::isEnemyTown);
	}

	private boolean isEnemyTown(Village village) {
		return Kingdoms.of(state, village.id).filter(owner -> Wars.atWar(state, owner.id, craft.kingdomId)).isPresent();
	}

	private Vec3d place() {
		return new Vec3d(body.getX(), body.getY(), body.getZ());
	}

	private boolean isInReach(Vec3 place, WeaponType weapon) {
		double distance = Math.hypot(place.x - body.getX(), place.z - body.getZ());
		return distance >= NEAREST_SHOT && distance <= weapon.reach();
	}

	boolean isSafe(Vec3 from, Vec3 target, WeaponType weapon) {
		return !isNearAFriend(target) && (!weapon.aim().observed() || isObserved(target))
			&& (!weapon.aim().flat() || isFree(from, target) && !isAFriendBetween(from, target));
	}

	private boolean isObserved(Vec3 target) {
		return isSpottedFromTheAir(target) || isObservedFromTheGround(target);
	}

	private boolean isSpottedFromTheAir(Vec3 target) {
		return SquadSight.spotters(state, CivilizationsMod.MILITARY.catalog(), craft.kingdomId,
				new Vec3d(target.x, target.y, target.z)).stream()
			.anyMatch(spotter -> isFree(new Vec3(spotter.x(), spotter.y(), spotter.z()), target));
	}

	private boolean isObservedFromTheGround(Vec3 target) {
		double size = 2 * OBSERVER_SIGHT;
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(target, size, size, size),
				observer -> BodySides.fights(observer) && isFriend(observer)).stream()
			.map(LivingEntity::getEyePosition)
			.filter(eye -> eye.distanceTo(target) <= OBSERVER_SIGHT)
			.anyMatch(eye -> isFree(eye, target));
	}

	private boolean isFree(Vec3 from, Vec3 target) {
		BlockHitResult hit = level.clip(new ClipContext(from, target, ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, body));
		return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(target) <= NEAR_THE_TARGET
			|| isOfTheEnemy(Positions.toPos(hit.getBlockPos()));
	}

	private boolean isOfTheEnemy(Pos block) {
		return Villages.containing(state, block).filter(this::isEnemyTown)
			.filter(town -> Structures.of(level, town).stream().anyMatch(structure -> structure.contains(block)))
			.isPresent();
	}

	private boolean isNearAFriend(Vec3 place) {
		double size = 2 * CraftGuns.FRIENDS_AWAY;
		return !level.getEntities(body, AABB.ofSize(place, size, size, size), this::isFriend).isEmpty();
	}

	private boolean isAFriendBetween(Vec3 from, Vec3 target) {
		return level.getEntities(body, new AABB(from, target).inflate(BESIDE_THE_LINE), this::isFriend).stream()
			.filter(friend -> !(friend instanceof CraftPart part && part.isPartOf(body)))
			.anyMatch(friend -> friend.getBoundingBox().inflate(BESIDE_THE_LINE).clip(from, target).isPresent());
	}

	private boolean isFriend(Entity entity) {
		return Attackers.kingdom(state, entity).stream()
			.mapToObj(kingdom -> Sides.relation(state, craft.kingdomId, kingdom))
			.anyMatch(relation -> relation == Relation.SELF || relation == Relation.ALLY);
	}
}
