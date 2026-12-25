package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.BodySides;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CraftGuns {
	public static final double FRIENDS_AWAY = 6;
	private static final double NEAREST_SHOT = 8;
	private static final double SPREAD = 1.5;
	private static final int LOOK_INTERVAL = 10;

	private final Map<Integer, Long> readyAt = new HashMap<>();

	void tick(ServerLevel level, CivServer civ, Craft craft, CraftBody body) {
		long now = level.getGameTime();
		if (craft.steered || Math.floorMod(now + craft.id, LOOK_INTERVAL) != 0 || !isLoaded(craft.id, now)) {
			return;
		}
		CivWorldState state = civ.state();
		if (state.kingdoms.stream().noneMatch(enemy -> Wars.atWar(state, craft.kingdomId, enemy.id))) {
			return;
		}
		weapon(craft).filter(weapon -> isManned(craft)).ifPresent(weapon -> {
			if (hitsOnlyGates(weapon)) {
				strikeTheGate(level, civ, craft, body, weapon);
			} else {
				target(level, state, craft, body, weapon).filter(place -> !isNearAFriend(level, state, craft, place))
					.ifPresent(place -> launch(level, civ, craft, body, weapon, spread(level.getRandom(), place)));
			}
		});
	}

	static boolean fire(ServerPlayer player, int entityId) {
		if (!(player.getVehicle() instanceof CraftBody body) || body.getId() != entityId) {
			return false;
		}
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> craft = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		Optional<WeaponType> weapon = craft.flatMap(CraftGuns::weapon);
		CraftGuns guns = civ.craftBodies().guns();
		if (weapon.isEmpty() || !guns.isLoaded(craft.get().id, level.getGameTime())) {
			return false;
		}
		return hitsOnlyGates(weapon.get())
			? guns.strikeTheGate(level, civ, craft.get(), body, weapon.get())
			: guns.launch(level, civ, craft.get(), body, weapon.get(), aim(level, player, body, weapon.get()));
	}

	private boolean isLoaded(int craftId, long now) {
		return readyAt.getOrDefault(craftId, Long.MIN_VALUE) <= now;
	}

	private static boolean isManned(Craft craft) {
		return CivilizationsMod.MILITARY.catalog().unit(craft.typeId).map(UnitType::crew)
			.filter(crew -> craft.crew.size() >= crew.minimum()).isPresent();
	}

	private static Optional<WeaponType> weapon(Craft craft) {
		if (CraftParts.health(craft, CraftParts.WEAPON) <= 0) {
			return Optional.empty();
		}
		return CivilizationsMod.MILITARY.catalog().unit(craft.typeId).stream().flatMap(unit -> unit.weapons().stream())
			.flatMap(id -> CivilizationsMod.MILITARY.catalog().weapon(id).stream())
			.filter(weapon -> weapon.heavy() && craft.heavyAmmunition >= weapon.ammunitionPerShot())
			.findFirst();
	}

	private static boolean hitsOnlyGates(WeaponType weapon) {
		return weapon.reach() <= Bombardment.SHORT_REACH;
	}

	private void use(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon) {
		readyAt.put(craft.id, level.getGameTime() + weapon.meanInterval());
		craft.heavyAmmunition -= weapon.ammunitionPerShot();
		body.showAttack();
		civ.markDirty();
	}

	private boolean strikeTheGate(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon) {
		Optional<Gate> gate = Gates.enemyNear(civ.state(), craft.kingdomId, place(body), weapon.reach());
		gate.ifPresent(hit -> {
			use(level, civ, craft, body, weapon);
			Gates.damage(civ.state(), hit.id(), Bombardment.damage(weapon.blast().orElseThrow()));
			Vec3d middle = hit.middle();
			level.playSound(null, middle.x(), middle.y(), middle.z(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
				SoundSource.BLOCKS, 2F, 0.5F);
		});
		return gate.isPresent();
	}

	private boolean launch(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon, Vec3 target) {
		use(level, civ, craft, body, weapon);
		StoneProjectile.launch(level, new Vec3(body.getX(), body.getY() + body.shape().height(), body.getZ()), target,
			weapon.blast().orElseThrow(), body);
		level.playSound(null, body.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 2F, 0.5F);
		return true;
	}

	private static Vec3d place(Entity body) {
		return new Vec3d(body.getX(), body.getY(), body.getZ());
	}

	private static Vec3 spread(RandomSource random, Vec3 place) {
		return place.add((random.nextDouble() * 2 - 1) * SPREAD, 0, (random.nextDouble() * 2 - 1) * SPREAD);
	}

	private static Vec3 aim(ServerLevel level, ServerPlayer player, CraftBody body, WeaponType weapon) {
		Vec3 eyes = player.getEyePosition();
		Vec3 end = eyes.add(player.getLookAngle().scale(weapon.reach()));
		HitResult hit = level.clip(new ClipContext(eyes, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
		if (hit.getType() != HitResult.Type.MISS) {
			return hit.getLocation();
		}
		return new Vec3(end.x, body.ground().height(end.x, end.z), end.z);
	}

	private static Optional<Vec3> target(ServerLevel level, CivWorldState state, Craft craft, CraftBody body,
			WeaponType weapon) {
		Optional<Vec3> gate = Gates.enemyNear(state, craft.kingdomId, place(body), weapon.reach())
			.filter(g -> g.distance(place(body)) >= NEAREST_SHOT)
			.map(g -> new Vec3(g.middle().x(), g.middle().y(), g.middle().z()));
		return gate.or(() -> soldier(level, state, craft, body, weapon))
			.or(() -> building(level, state, craft, body, weapon));
	}

	private static Optional<Vec3> soldier(ServerLevel level, CivWorldState state, Craft craft, CraftBody body,
			WeaponType weapon) {
		return level.getEntitiesOfClass(SoldierBody.class, body.getBoundingBox().inflate(weapon.reach()),
				soldier -> soldier.isAlive() && BodySides.isEnemyOf(state, craft.kingdomId, soldier)).stream()
			.filter(soldier -> isInReach(body, soldier.position(), weapon))
			.min(Comparator.comparingDouble(soldier -> soldier.distanceToSqr(body)))
			.map(Entity::position);
	}

	private static Optional<Vec3> building(ServerLevel level, CivWorldState state, Craft craft, CraftBody body,
			WeaponType weapon) {
		LevelGround ground = new LevelGround(level, body.getY());
		return enemyTowns(state, craft)
			.flatMap(town -> Bombardment.nearest(state, town, place(body)).stream())
			.map(building -> building.origin())
			.map(origin -> new Vec3(origin.x() + 0.5, ground.height(origin.x() + 0.5, origin.z() + 0.5), origin.z() + 0.5))
			.filter(place -> isInReach(body, place, weapon))
			.min(Comparator.comparingDouble(place -> place.distanceToSqr(body.position())));
	}

	private static Stream<Village> enemyTowns(CivWorldState state, Craft craft) {
		return List.copyOf(state.villages).stream().filter(village -> Kingdoms.of(state, village.id)
			.filter(owner -> Wars.atWar(state, owner.id, craft.kingdomId)).isPresent());
	}

	private static boolean isInReach(CraftBody body, Vec3 place, WeaponType weapon) {
		double distance = Math.hypot(place.x - body.getX(), place.z - body.getZ());
		return distance >= NEAREST_SHOT && distance <= weapon.reach();
	}

	private static boolean isNearAFriend(ServerLevel level, CivWorldState state, Craft craft, Vec3 place) {
		AABB area = AABB.ofSize(place, 2 * FRIENDS_AWAY, 2 * FRIENDS_AWAY, 2 * FRIENDS_AWAY);
		return !level.getEntities((Entity) null, area, entity -> isFriend(state, craft, entity)).isEmpty();
	}

	private static boolean isFriend(CivWorldState state, Craft craft, Entity entity) {
		return Attackers.kingdom(state, entity).stream()
			.mapToObj(kingdom -> Sides.relation(state, craft.kingdomId, kingdom))
			.anyMatch(relation -> relation == Relation.SELF || relation == Relation.ALLY);
	}
}
