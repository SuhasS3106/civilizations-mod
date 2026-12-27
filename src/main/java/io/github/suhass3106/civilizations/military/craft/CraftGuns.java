package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.GunRelocation;
import io.github.suhass3106.civilizations.sim.military.craft.GunSide;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.craft.Trigger;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CraftGuns {
	public static final double FRIENDS_AWAY = 6;
	private static final double SPREAD = 1.5;
	private static final double FLAT_SPREAD = 0.6;
	private static final double SALVO_SPREAD = 8;
	private static final double HEIGHT_OF_A_BARREL = 0.7;
	private static final double BEFORE_THE_CRAFT = 0.5;
	private static final float HIGH_ARC = -45;
	private static final int LOOK_INTERVAL = 10;
	private static final int TARGETS_IN_A_LOOK = 6;
	private static final int SMOKE = 12;

	private record Gun(int craftId, String weaponId, GunSide side) {
	}

	private record Shot(Vec3 from, Vec3 target, GunSide side) {
	}

	private final Map<Gun, Long> readyAt = new HashMap<>();

	void tick(ServerLevel level, CivServer civ, Craft craft, CraftBody body) {
		long now = level.getGameTime();
		if (craft.steered || Math.floorMod(now + craft.id, LOOK_INTERVAL) != 0 || !isAtWar(civ.state(), craft)
				|| !isManned(civ.state(), craft) && !flies(craft)) {
			return;
		}
		List<WeaponType> weapons = weapons(craft).stream()
			.filter(weapon -> weapon.guided() || isManned(civ.state(), craft)).toList();
		for (WeaponType weapon : weapons) {
			if (hitsOnlyGates(weapon)) {
				if (isLoaded(craft, weapon, GunSide.ALL_AROUND, now)) {
					strikeTheGate(level, civ, craft, body, weapon);
				}
			} else if (isAnySideLoaded(craft, weapon, now)) {
				GunTargets targets = new GunTargets(level, craft, body);
				targets.inOrder(weapon).limit(TARGETS_IN_A_LOOK)
					.flatMap(target -> shot(body, craft, weapon, target, now).stream())
					.filter(shot -> targets.isSafe(shot.from(), shot.target(), weapon)).findFirst()
					.filter(shot -> isTurnedTo(craft, body, weapon, shot))
					.ifPresent(shot -> launch(level, civ, craft, body, weapon,
						new Shot(shot.from(), spread(level.getRandom(), shot.target(), weapon, craft), shot.side())));
			}
		}
	}

	private static boolean isTurnedTo(Craft craft, CraftBody body, WeaponType weapon, Shot shot) {
		if (shot.side() != GunSide.ALL_AROUND || !hasATurret(craft)) {
			return true;
		}
		float yaw = (float) Formations.yaw(place(body), new Vec3d(shot.target().x, shot.target().y, shot.target().z));
		boolean turned = body.isAimedAt(yaw);
		body.aim(yaw, pitch(weapon, shot));
		return turned;
	}

	private static float pitch(WeaponType weapon, Shot shot) {
		if (!weapon.aim().flat() && !weapon.guided()) {
			return HIGH_ARC;
		}
		Vec3 way = shot.target().subtract(shot.from());
		return (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
	}

	private static boolean hasATurret(Craft craft) {
		return CivilizationsMod.MILITARY.catalog().unit(craft.typeId).filter(type -> type.body().turret()).isPresent();
	}

	private static boolean isAtWar(CivWorldState state, Craft craft) {
		return state.kingdoms.stream().anyMatch(enemy -> Wars.atWar(state, craft.kingdomId, enemy.id));
	}

	static boolean fire(ServerPlayer player, int entityId) {
		return fire(player, entityId, Trigger.CLICK);
	}

	static boolean fire(ServerPlayer player, int entityId, Trigger trigger) {
		if (!(player.getVehicle() instanceof CraftBody body) || body.getId() != entityId) {
			return false;
		}
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> found = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		if (found.isEmpty()) {
			return false;
		}
		Craft craft = found.get();
		CraftGuns guns = civ.craftBodies().guns();
		boolean hasAGun = allWeapons(craft).anyMatch(weapon -> !weapon.heavy());
		boolean hasHeavyWeapons = allWeapons(craft).anyMatch(WeaponType::heavy);
		if (trigger.firesTheGun(body.kind(), hasAGun, hasHeavyWeapons)) {
			return lightWeapons(craft).stream().anyMatch(weapon -> guns.fireTheGun(level, civ, player, craft, weapon));
		}
		return trigger.firesHeavyWeapons(body.kind(), hasAGun) && weapons(craft).stream()
			.anyMatch(weapon -> guns.fire(level, civ, player, craft, body, weapon));
	}

	private boolean fireTheGun(ServerLevel level, CivServer civ, ServerPlayer pilot, Craft craft, WeaponType weapon) {
		if (!isLoaded(craft, weapon, GunSide.ALL_AROUND, level.getGameTime())) {
			return false;
		}
		reload(level, craft, weapon, GunSide.ALL_AROUND);
		craft.lightAmmunition -= weapon.ammunitionPerShot();
		civ.markDirty();
		AircraftGunFire.launch(level, pilot, weapon);
		return true;
	}

	private boolean fire(ServerLevel level, CivServer civ, ServerPlayer player, Craft craft, CraftBody body,
			WeaponType weapon) {
		long now = level.getGameTime();
		if (hitsOnlyGates(weapon)) {
			return isLoaded(craft, weapon, GunSide.ALL_AROUND, now) && strikeTheGate(level, civ, craft, body, weapon);
		}
		Vec3 aim = weapon.guided() ? new GunTargets(level, craft, body)
			.inSight(weapon, player.getEyePosition(), player.getLookAngle()).orElseGet(() -> aim(level, player, body, weapon))
			: aim(level, player, body, weapon);
		Optional<Shot> shot = shot(body, craft, weapon, aim, now);
		shot.ifPresent(s -> launch(level, civ, craft, body, weapon, s));
		return shot.isPresent();
	}

	private boolean isLoaded(Craft craft, WeaponType weapon, GunSide side, long now) {
		return readyAt.getOrDefault(new Gun(craft.id, weapon.id(), side), Long.MIN_VALUE) <= now;
	}

	private boolean isAnySideLoaded(Craft craft, WeaponType weapon, long now) {
		return weapon.aim().fromTheSides()
			? isLoaded(craft, weapon, GunSide.LEFT, now) || isLoaded(craft, weapon, GunSide.RIGHT, now)
			: isLoaded(craft, weapon, GunSide.ALL_AROUND, now);
	}

	public boolean isSideLoaded(Craft craft, GunSide side, long now) {
		return weapons(craft).stream().filter(weapon -> weapon.aim().fromTheSides())
			.anyMatch(weapon -> isLoaded(craft, weapon, side, now));
	}

	private static boolean isManned(CivWorldState state, Craft craft) {
		return craft.isAPost() ? Posts.isManned(state, craft)
			: CivilizationsMod.MILITARY.catalog().unit(craft.typeId).map(UnitType::crew)
				.filter(crew -> craft.crew.size() >= crew.minimum()).isPresent();
	}

	private static boolean flies(Craft craft) {
		return craft.mission != null && craft.mission.manoeuvre().flies();
	}

	private static List<WeaponType> weapons(Craft craft) {
		return usableWeapons(craft)
			.filter(weapon -> weapon.heavy() && craft.heavyAmmunition >= weapon.ammunitionPerShot()).toList();
	}

	private static List<WeaponType> lightWeapons(Craft craft) {
		return usableWeapons(craft)
			.filter(weapon -> !weapon.heavy() && craft.lightAmmunition >= weapon.ammunitionPerShot()).toList();
	}

	private static Stream<WeaponType> usableWeapons(Craft craft) {
		return CraftParts.health(craft, CraftParts.WEAPON) <= 0 ? Stream.empty() : allWeapons(craft);
	}

	private static Stream<WeaponType> allWeapons(Craft craft) {
		return CivilizationsMod.MILITARY.catalog().unit(craft.typeId).stream().flatMap(unit -> unit.weapons().stream())
			.flatMap(id -> CivilizationsMod.MILITARY.catalog().weapon(id).stream());
	}

	private static boolean hitsOnlyGates(WeaponType weapon) {
		return weapon.reach() <= Bombardment.SHORT_REACH;
	}

	private Optional<Shot> shot(CraftBody body, Craft craft, WeaponType weapon, Vec3 target, long now) {
		double yaw = Formations.yaw(place(body), new Vec3d(target.x, target.y, target.z));
		Optional<GunSide> side = weapon.aim().fromTheSides() ? GunSide.of(body.getYRot(), yaw)
			: Optional.of(GunSide.ALL_AROUND);
		return side.filter(s -> isLoaded(craft, weapon, s, now)).map(s -> new Shot(muzzle(body, target, weapon, s),
			target, s));
	}

	private static Vec3 muzzle(CraftBody body, Vec3 target, WeaponType weapon, GunSide side) {
		if (!weapon.aim().flat() || weapon.guided()) {
			return new Vec3(body.getX(), body.getY() + body.shape().height(), body.getZ());
		}
		double reach = (side == GunSide.ALL_AROUND ? body.length() : body.shape().width()) / 2 + BEFORE_THE_CRAFT;
		Vec3 way = new Vec3(target.x - body.getX(), 0, target.z - body.getZ()).normalize().scale(reach);
		return new Vec3(body.getX() + way.x, body.getY() + body.shape().height() * HEIGHT_OF_A_BARREL,
			body.getZ() + way.z);
	}

	private void reload(ServerLevel level, Craft craft, WeaponType weapon, GunSide side) {
		readyAt.put(new Gun(craft.id, weapon.id(), side), level.getGameTime() + weapon.meanInterval());
	}

	private void use(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon, GunSide side) {
		reload(level, craft, weapon, side);
		craft.heavyAmmunition -= weapon.ammunitionPerShot();
		SeaSight.showAfterAShot(civ.state(), craft);
		body.showAttack();
		civ.markDirty();
	}

	private boolean strikeTheGate(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon) {
		Optional<Gate> gate = Gates.enemyNear(civ.state(), craft.kingdomId, place(body), weapon.reach());
		gate.ifPresent(hit -> {
			use(level, civ, craft, body, weapon, GunSide.ALL_AROUND);
			Gates.damage(civ.state(), hit.id(), Bombardment.damage(weapon.blast().orElseThrow()));
			Vec3d middle = hit.middle();
			level.playSound(null, middle.x(), middle.y(), middle.z(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
				SoundSource.BLOCKS, 2F, 0.5F);
		});
		return gate.isPresent();
	}

	private void launch(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon, Shot shot) {
		use(level, civ, craft, body, weapon, shot.side());
		if (shot.side() == GunSide.ALL_AROUND && !craft.steered && craft.motion.speed() == 0
				&& !hasATurret(craft)) {
			turnTo(craft, shot.target());
		}
		if (weapon.guided()) {
			MissileProjectile.launch(level, shot.from(), shot.target(), weapon, body,
				new GunTargets(level, craft, body).followed(weapon, shot.target()));
		} else if (weapon.aim().flat()) {
			BallProjectile.launch(level, shot.from(), shot.target(), weapon, body);
		} else {
			fireASalvo(level, body, weapon, shot.from(), shot.target());
		}
		if (weapon.ammunition().equals(WeaponType.NO_AMMUNITION)) {
			level.playSound(null, body.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 2F, 0.5F);
		} else {
			level.playSound(null, body.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4F, 1.4F);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, shot.from().x, shot.from().y, shot.from().z, SMOKE, 0.4, 0.3,
				0.4, 0.03);
		}
	}

	static void fireASalvo(ServerLevel level, CraftBody body, WeaponType weapon, Vec3 from, Vec3 target) {
		RandomSource random = level.getRandom();
		for (int rocket = 0; rocket < weapon.aim().salvo(); rocket++) {
			double wide = rocket == 0 ? 0 : SALVO_SPREAD;
			StoneProjectile.lob(level, from, target.add((random.nextDouble() * 2 - 1) * wide, 0,
				(random.nextDouble() * 2 - 1) * wide), weapon, body);
		}
	}

	private static void turnTo(Craft craft, Vec3 target) {
		Vec3d place = craft.motion.position();
		craft.motion = CraftMotion.at(place, Formations.yaw(place, new Vec3d(target.x, target.y, target.z)));
	}

	private static Vec3d place(Entity body) {
		return new Vec3d(body.getX(), body.getY(), body.getZ());
	}

	private static Vec3 spread(RandomSource random, Vec3 place, WeaponType weapon, Craft craft) {
		if (weapon.guided()) {
			return place;
		}
		double base = weapon.aim().flat() ? FLAT_SPREAD : SPREAD;
		double factor = CivilizationsMod.MILITARY.catalog().unit(craft.typeId)
			.map(type -> GunRelocation.movingSpreadFactor(craft, type)).orElse(1.0);
		double spread = base * factor;
		return place.add((random.nextDouble() * 2 - 1) * spread, 0, (random.nextDouble() * 2 - 1) * spread);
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
}
