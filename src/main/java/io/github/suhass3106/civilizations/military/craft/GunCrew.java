package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel.Mount;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.GunAim;
import io.github.suhass3106.civilizations.sim.military.siege.Lob;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.phys.Vec3;

final class GunCrew {
	private static final int TICKS_OF_AN_ORDER = 200;
	private static final double AIMED_WITHIN = 10;

	record Shell(Vec3 from, Vec3d velocity, Vec3 target) {
		Shell at(WeaponType weapon, Vec3 newTarget) {
			return new Shell(from, GunCrew.velocity(weapon, sim(from), sim(newTarget)), newTarget);
		}
	}

	private record Order(WeaponType weapon, Vec3 target) {
	}

	private final CraftBody body;
	private Optional<Order> order = Optional.empty();
	private GunAim aim;
	private int ticksLeft;
	private int shots;

	GunCrew(CraftBody body) {
		this.body = body;
	}

	private Optional<Barrel> main() {
		return GunPlaces.main(body.shape().model());
	}

	void order(WeaponType weapon, Vec3 target) {
		order = Optional.of(new Order(weapon, target));
		ticksLeft = TICKS_OF_AN_ORDER;
	}

	void tick() {
		if (ticksLeft-- <= 0) {
			order = Optional.empty();
		}
		main().ifPresent(barrel -> {
			GunAim wanted = order.map(now -> wanted(barrel, now.weapon(), now.target())).orElse(rest(barrel));
			aim = aim(barrel).towards(barrel.limited(wanted), barrel.turnSpeed());
			body.showTheAim(aim.yaw(), aim.pitch() - barrel.rest());
		});
	}

	private static GunAim rest(Barrel barrel) {
		return new GunAim(0, barrel.rest());
	}

	private GunAim aim(Barrel barrel) {
		return aim == null ? rest(barrel) : aim;
	}

	Barrel.Hull hull() {
		return hull(body.getYRot());
	}

	private Barrel.Hull hull(double yaw) {
		CraftMotion motion = body.motion();
		boolean narrow = body.kind() == CraftKind.HULL || GunPlaces.of(body.shape().model()).stream()
			.filter(barrel -> barrel.mount() == Mount.TURRET).count() > 1;
		return new Barrel.Hull(sim(body.position()), Attitude.of(yaw, motion.pitch(), motion.roll()),
			body.kind() == CraftKind.WING ? body.shape().height() : 0, narrow);
	}

	private GunAim wanted(Barrel barrel, WeaponType weapon, Vec3 target) {
		Barrel.Hull hull = hull();
		Vec3d from = hull.narrow() ? sim(body.position().add(0, body.shape().height() / 2, 0)) : barrel.axis(hull);
		GunAim wanted = GunAim.along(hull.attitude().local(velocity(weapon, from, sim(target))));
		return barrel.elevates() ? wanted : new GunAim(wanted.yaw(), barrel.rest());
	}

	boolean isAimedAt(WeaponType weapon, Vec3 target) {
		return main().filter(barrel -> !aim(barrel)
			.missedBy(barrel.limited(wanted(barrel, weapon, target))).isWithin(AIMED_WITHIN)).isEmpty();
	}

	void fired() {
		shots++;
	}

	Optional<Shell> byHand(WeaponType weapon, WeaponType laidFor, Vec3 target) {
		Barrel.Hull hull = hull();
		return barrel(weapon, hull, target).map(barrel -> {
			GunAim used = used(barrel, target);
			Vec3d from = barrel.end(hull, used, endOf(weapon));
			Vec3d velocity = velocity(weapon, from, sim(target));
			if (barrel.mount().moves()) {
				GunAim missed = used.missedBy(wanted(barrel, laidFor, target));
				Attitude attitude = hull.attitude();
				velocity = ahead(attitude.world(missed.applyTo(attitude.local(velocity))), attitude.world(used.way()));
			} else if (weapon.weaponClass() == WeaponClass.BOMB) {
				velocity = body.motion().velocity();
			} else if (barrel.mount() == Mount.FIXED) {
				velocity = ahead(velocity, hull.attitude().nose());
			}
			return new Shell(world(from), velocity, target);
		});
	}

	Optional<Shell> byTheComputer(WeaponType weapon, Vec3 target, boolean turnsToTheTarget) {
		GunAim way = GunAim.along(sim(target.subtract(body.position())));
		Barrel.Hull hull = turnsToTheTarget ? hull(way.yaw()) : hull();
		return barrel(weapon, hull, target).map(barrel -> {
			Vec3d from = barrel.end(hull, used(barrel, target), endOf(weapon));
			return new Shell(world(from), velocity(weapon, from, sim(target)), target);
		});
	}

	private Optional<Barrel> barrel(WeaponType weapon, Barrel.Hull hull, Vec3 target) {
		List<Barrel> barrels = GunPlaces.of(body.shape().model(), weapon.id()).stream()
			.filter(barrel -> barrel.bears(used(barrel, target).yaw(), hull.narrow())).toList();
		return barrels.isEmpty() ? Optional.empty() : Optional.of(barrels.get(shots % barrels.size()));
	}

	private int endOf(WeaponType weapon) {
		return shots / Math.max(1, GunPlaces.of(body.shape().model(), weapon.id()).size());
	}

	private GunAim used(Barrel barrel, Vec3 target) {
		return barrel.mount().moves() ? aim(barrel)
			: GunAim.along(sim(target.subtract(body.position()))).turned(-body.getYRot());
	}

	private static Vec3d ahead(Vec3d velocity, Vec3d way) {
		return velocity.dot(way) > 0 ? velocity : way.scale(velocity.length());
	}

	static Vec3d velocity(WeaponType weapon, Vec3d from, Vec3d to) {
		if (weapon.guided() || !weapon.heavy()) {
			return to.subtract(from).normalize();
		}
		return weapon.aim().flat() ? Lob.flat(from, to) : Lob.velocity(from, to);
	}

	static Vec3d sim(Vec3 place) {
		return new Vec3d(place.x, place.y, place.z);
	}

	static Vec3 world(Vec3d place) {
		return new Vec3(place.x(), place.y(), place.z());
	}
}
