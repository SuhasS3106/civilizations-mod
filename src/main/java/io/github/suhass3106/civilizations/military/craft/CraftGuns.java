package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.GunCrew.Shell;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftSight;
import io.github.suhass3106.civilizations.network.CraftPayloads.Load;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.GunRelocation;
import io.github.suhass3106.civilizations.sim.military.craft.GunSide;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.craft.SeatWork;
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
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class CraftGuns {
	public static final double FRIENDS_AWAY = 6;
	private static final double SPREAD = 1.5;
	private static final double FLAT_SPREAD = 0.6;
	private static final double SALVO_SPREAD = 8;
	private static final int SIGHT_INTERVAL = 2;
	private static final int LOOK_INTERVAL = 10;
	private static final int TARGETS_IN_A_LOOK = 6;
	private static final int BURST_TICKS = 5;
	private static final int QUIET_TICKS = 60;
	private static final String LOADER = "loader";

	private record Gun(int craftId, String weaponId, GunSide side) {
	}

	private record Shot(Shell shell, GunSide side) {
		Shot at(WeaponType weapon, Vec3 target) {
			return new Shot(shell.at(weapon, target), side);
		}
	}

	private final Map<Gun, Long> readyAt = new HashMap<>();
	private final Map<Integer, Long> burstAt = new HashMap<>();
	private final Map<Integer, Long> firedByHandAt = new HashMap<>();
	private final Map<Integer, Long> crewAimsUntil = new HashMap<>();

	void tick(ServerLevel level, CivServer civ, Craft craft, CraftBody body) {
		long now = level.getGameTime();
		if (hasPlayerGunner(body) || now > crewAimsUntil.getOrDefault(craft.id, Long.MIN_VALUE)) {
			aimingPlayer(body).ifPresent(player -> laidWeapon(craft, body).ifPresent(weapon ->
				body.gunCrew().order(weapon, GunSight.target(body, player, weapon))));
		}
		body.gunCrew().tick();
		if (now % SIGHT_INTERVAL == 0) {
			for (Entity passenger : body.getPassengers()) {
				if (passenger instanceof ServerPlayer player) {
					showTheSight(craft, body, player, now);
				}
			}
		}
		if (craft.steered && !crewFiresForTheDriver(craft, body, now) || hasPlayerGunner(body)
				|| Math.floorMod(now + craft.id, LOOK_INTERVAL) != 0 || !isAtWar(civ.state(), craft)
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
				Optional<Shot> best = targets.inOrder(weapon).limit(TARGETS_IN_A_LOOK)
					.flatMap(target -> shot(body, craft, weapon, target, now).stream())
					.filter(shot -> targets.isSafe(shot.shell().from(), shot.shell().target(), weapon)).findFirst();
				best.ifPresent(shot -> crewAimsUntil.put(craft.id, now + LOOK_INTERVAL));
				best.filter(shot -> isTurnedTo(body, weapon, shot))
					.ifPresent(shot -> {
						launch(level, civ, craft, body, weapon,
							shot.at(weapon, spread(level.getRandom(), shot.shell().target(), weapon, craft)));
						crewAimsUntil.put(craft.id, now + reloadInterval(craft, body, weapon) + LOOK_INTERVAL);
					});
			}
		}
	}

	private boolean crewFiresForTheDriver(Craft craft, CraftBody body, long now) {
		return !body.kind().hasAPilot() && craft.crew.keySet().stream().anyMatch(SeatWork::isGunner)
			&& now - firedByHandAt.getOrDefault(craft.id, now - QUIET_TICKS) >= QUIET_TICKS;
	}

	private void takeTheGun(Craft craft, long now) {
		firedByHandAt.put(craft.id, now);
		crewAimsUntil.remove(craft.id);
	}

	private static Optional<ServerPlayer> aimingPlayer(CraftBody body) {
		for (String seat : body.seats().humanSeats()) {
			if (SeatWork.isGunner(seat)) {
				Optional<ServerPlayer> gunner = body.seats().playerIn(seat);
				if (gunner.isPresent()) {
					return gunner;
				}
			}
		}
		return body.driver();
	}

	private static boolean hasPlayerGunner(CraftBody body) {
		return body.seats().humanSeats().stream().anyMatch(SeatWork::isGunner);
	}

	private static boolean hasLoader(Craft craft, CraftBody body) {
		return craft.crew.containsKey(LOADER) || body.seats().hasHumanIn(LOADER);
	}

	private static int reloadInterval(Craft craft, CraftBody body, WeaponType weapon) {
		return SeatWork.reload(weapon.meanInterval(), hasLoader(craft, body), !body.seats().humanSeats().isEmpty());
	}

	private static Set<String> seatWeaponIds(Craft craft, CraftBody body, ServerPlayer player) {
		String seat = body.seats().seatOf(player).orElse(Crew.DRIVER);
		boolean gunnerIsAPlayer = hasPlayerGunner(body);
		return CivilizationsMod.MILITARY.catalog().unit(craft.typeId)
			.map(type -> Set.copyOf(SeatWork.weapons(type, seat, gunnerIsAPlayer)))
			.orElseGet(Set::of);
	}

	private static boolean isTurnedTo(CraftBody body, WeaponType weapon, Shot shot) {
		if (!moves(body, weapon)) {
			return true;
		}
		body.gunCrew().order(weapon, shot.shell().target());
		return !hasATurret(body) || body.gunCrew().isAimedAt(weapon, shot.shell().target());
	}

	private static boolean moves(CraftBody body, WeaponType weapon) {
		return GunPlaces.of(body.shape().model(), weapon.id()).stream().anyMatch(barrel -> barrel.mount().moves());
	}

	private static boolean hasATurret(CraftBody body) {
		return GunPlaces.main(body.shape().model()).filter(barrel -> barrel.mount() == Barrel.Mount.TURRET).isPresent();
	}

	private static Optional<WeaponType> laidWeapon(Craft craft, CraftBody body) {
		return allWeapons(craft).filter(weapon -> moves(body, weapon)).findFirst();
	}

	private static Optional<Shell> shell(Craft craft, CraftBody body, WeaponType weapon, Vec3 target) {
		return body.gunCrew().byHand(weapon, laidWeapon(craft, body).orElse(weapon), target);
	}

	private void showTheSight(Craft craft, CraftBody body, ServerPlayer player, long now) {
		if (!ServerPlayNetworking.canSend(player, CraftSight.TYPE)) {
			return;
		}
		Set<String> allowed = seatWeaponIds(craft, body, player);
		List<WeaponType> all = allWeapons(craft)
			.filter(weapon -> allowed.contains(weapon.id()) && !hitsOnlyGates(weapon)).toList();
		Optional<Vec3> impact = all.stream().filter(weapon -> !weapon.guided())
			.filter(weapon -> weapon.heavy() || !body.kind().hasAPilot()).findFirst()
			.flatMap(weapon -> shell(craft, body, weapon, GunSight.target(body, player, weapon))
				.flatMap(shell -> GunSight.impact(body, weapon, shell)));
		float radius = all.stream().filter(weapon -> !weapon.guided()).findFirst().flatMap(WeaponType::blast)
			.map(blast -> (float) blast.power()).orElse(0F);
		ServerPlayNetworking.send(player, new CraftSight(body.getId(), impact, radius,
			all.stream().map(weapon -> load(craft, body, weapon, now)).toList()));
	}

	private Load load(Craft craft, CraftBody body, WeaponType weapon, long now) {
		int left = weapon.aim().fromTheSides()
			? Math.min(ticksLeft(craft, weapon, GunSide.LEFT, now), ticksLeft(craft, weapon, GunSide.RIGHT, now))
			: ticksLeft(craft, weapon, GunSide.ALL_AROUND, now);
		int ammunition = weapon.heavy() ? craft.heavyAmmunition : craft.lightAmmunition;
		return new Load(weapon.id(), left, reloadInterval(craft, body, weapon),
			ammunition / Math.max(1, weapon.ammunitionPerShot()), weapon.guided());
	}

	private int ticksLeft(Craft craft, WeaponType weapon, GunSide side, long now) {
		return (int) Math.max(0, readyAt.getOrDefault(new Gun(craft.id, weapon.id(), side), now) - now);
	}

	private static boolean isAtWar(CivWorldState state, Craft craft) {
		return state.kingdoms.stream().anyMatch(enemy -> Wars.atWar(state, craft.kingdomId, enemy.id));
	}

	static boolean fire(ServerPlayer player, int entityId) {
		return fire(player, entityId, Trigger.CLICK);
	}

	static boolean fire(ServerPlayer player, int entityId, Trigger trigger) {
		if (MissileControl.isSteering(player)) {
			return false;
		}
		CraftBody body = player.getVehicle() instanceof CraftBody ridden && ridden.getId() == entityId
			? ridden
			: DroneControl.bodyOf(player).filter(drone -> drone.getId() == entityId).orElse(null);
		if (body == null) {
			return false;
		}
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> found = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		if (found.isEmpty()) {
			return false;
		}
		Craft craft = found.get();
		Set<String> allowed = seatWeaponIds(craft, body, player);
		if (allowed.isEmpty()) {
			return false;
		}
		CraftGuns guns = civ.craftBodies().guns();
		guns.takeTheGun(craft, level.getGameTime());
		List<WeaponType> seatAll = allWeapons(craft).filter(weapon -> allowed.contains(weapon.id())).toList();
		boolean hasAGun = seatAll.stream().anyMatch(weapon -> !weapon.heavy());
		boolean hasHeavyWeapons = seatAll.stream().anyMatch(WeaponType::heavy);
		if (trigger.firesTheGun(body.kind(), hasAGun, hasHeavyWeapons)) {
			return lightWeapons(craft).stream().filter(weapon -> allowed.contains(weapon.id()))
				.anyMatch(weapon -> guns.fireTheGun(level, civ, player, craft, body, weapon));
		}
		boolean firesAll = trigger.firesHeavyWeapons(body.kind(), hasAGun);
		boolean followsATarget = trigger == Trigger.SECOND && !body.kind().hasAPilot();
		return weapons(craft).stream()
			.filter(weapon -> allowed.contains(weapon.id()))
			.filter(weapon -> firesAll || followsATarget && weapon.guided())
			.anyMatch(weapon -> guns.fire(level, civ, player, craft, body, weapon, trigger));
	}

	private boolean fireTheGun(ServerLevel level, CivServer civ, ServerPlayer pilot, Craft craft, CraftBody body,
			WeaponType weapon) {
		Optional<Shell> shell = shell(craft, body, weapon, GunSight.target(body, pilot, weapon));
		if (shell.isEmpty() || !isLoaded(craft, weapon, GunSide.ALL_AROUND, level.getGameTime())) {
			return false;
		}
		reload(level, craft, body, weapon, GunSide.ALL_AROUND);
		craft.lightAmmunition -= weapon.ammunitionPerShot();
		civ.markDirty();
		AircraftGunFire.launch(level, pilot, weapon, shell.get());
		body.gunCrew().fired();
		showTheShot(level, craft, body, weapon, shell.get());
		return true;
	}

	private boolean fire(ServerLevel level, CivServer civ, ServerPlayer player, Craft craft, CraftBody body,
			WeaponType weapon, Trigger trigger) {
		long now = level.getGameTime();
		if (hitsOnlyGates(weapon)) {
			return isLoaded(craft, weapon, GunSide.ALL_AROUND, now) && strikeTheGate(level, civ, craft, body, weapon);
		}
		Vec3 seen = GunSight.target(body, player, weapon);
		Vec3 aim = weapon.guided() ? new GunTargets(level, craft, body)
			.inSight(weapon, player.getEyePosition(), player.getLookAngle()).orElse(seen) : seen;
		Optional<Shot> shot = sideOfAPlayer(body, weapon, aim).filter(side -> isLoaded(craft, weapon, side, now))
			.flatMap(side -> shell(craft, body, weapon, aim).map(shell -> new Shot(shell, side)));
		shot.ifPresent(s -> launch(level, civ, craft, body, weapon, s, player, trigger));
		return shot.isPresent();
	}

	private static Optional<GunSide> sideOfAPlayer(CraftBody body, WeaponType weapon, Vec3 target) {
		if (!weapon.aim().fromTheSides()) {
			return Optional.of(GunSide.ALL_AROUND);
		}
		double yaw = yawTo(body, target);
		if (!moves(body, weapon)) {
			return GunSide.of(body.getYRot(), yaw);
		}
		return Optional.of(Mth.wrapDegrees(yaw - body.getYRot()) < 0 ? GunSide.LEFT : GunSide.RIGHT);
	}

	private static double yawTo(CraftBody body, Vec3 target) {
		return Formations.yaw(place(body), GunCrew.sim(target));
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
				.filter(crew -> craft.crew.size() + craft.playerSeats.size() >= crew.minimum()).isPresent();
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
		Optional<GunSide> side = weapon.aim().fromTheSides() ? GunSide.of(body.getYRot(), yawTo(body, target))
			: Optional.of(GunSide.ALL_AROUND);
		boolean turns = side.filter(GunSide.ALL_AROUND::equals).isPresent() && turnsForAShot(craft, body);
		return side.filter(s -> isLoaded(craft, weapon, s, now))
			.flatMap(s -> body.gunCrew().byTheComputer(weapon, target, turns).map(shell -> new Shot(shell, s)));
	}

	private static boolean turnsForAShot(Craft craft, CraftBody body) {
		return !craft.steered && craft.motion.speed() == 0 && !hasATurret(body);
	}

	private void reload(ServerLevel level, Craft craft, CraftBody body, WeaponType weapon, GunSide side) {
		readyAt.put(new Gun(craft.id, weapon.id(), side), level.getGameTime() + reloadInterval(craft, body, weapon));
	}

	private void use(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon, GunSide side) {
		reload(level, craft, body, weapon, side);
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
		launch(level, civ, craft, body, weapon, shot, null, Trigger.SECOND);
	}

	private void launch(ServerLevel level, CivServer civ, Craft craft, CraftBody body, WeaponType weapon, Shot shot,
			ServerPlayer operator, Trigger trigger) {
		use(level, civ, craft, body, weapon, shot.side());
		Shell shell = shot.shell();
		if (shot.side() == GunSide.ALL_AROUND && turnsForAShot(craft, body)) {
			turnTo(craft, shell.target());
		}
		if (weapon.guided()) {
			if (operator != null && trigger == Trigger.CLICK && MissileControl.isSteerableLauncher(body, weapon)) {
				MissileProjectile.launchSteered(level, shell, weapon, body, operator);
			} else {
				MissileProjectile.launch(level, shell, weapon, body,
					new GunTargets(level, craft, body).followed(weapon, shell.target()));
			}
		} else if (weapon.aim().flat()) {
			BallProjectile.launch(level, shell.from(), shell.velocity(), weapon, body);
		} else {
			fireASalvo(level, body, weapon, shell);
		}
		body.gunCrew().fired();
		showTheShot(level, craft, body, weapon, shell);
	}

	private void showTheShot(ServerLevel level, Craft craft, CraftBody body, WeaponType weapon, Shell shell) {
		CraftSound sound = CraftSound.shotOf(weapon);
		MuzzleFlash.show(level, shell, sound, body.motion().velocity());
		long now = level.getGameTime();
		if (sound != CraftSound.SHOT_MACHINE_GUN || now - burstAt.getOrDefault(craft.id, 0L) >= BURST_TICKS) {
			burstAt.put(craft.id, now);
			CraftSounds.play(level, shell.from(), sound, 1, 1);
		}
		if (sound == CraftSound.SHOT_CATAPULT) {
			level.playSound(null, body.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 2F, 0.5F);
		}
	}

	private static void fireASalvo(ServerLevel level, CraftBody body, WeaponType weapon, Shell shell) {
		RandomSource random = level.getRandom();
		Vec3d straight = shell.at(weapon, shell.target()).velocity();
		for (int rocket = 0; rocket < weapon.aim().salvo(); rocket++) {
			double wide = rocket == 0 ? 0 : SALVO_SPREAD;
			Vec3 place = shell.target().add((random.nextDouble() * 2 - 1) * wide, 0,
				(random.nextDouble() * 2 - 1) * wide);
			Vec3d aside = shell.at(weapon, place).velocity().subtract(straight);
			StoneProjectile.lob(level, shell.from(), shell.velocity().add(aside), weapon, body);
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
}
