package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.military.craft.GunCrew.Shell;
import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.siege.Lob;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class GunSight {
	private static final double LOOK_FOR_THE_NEAREST = 20;
	private static final double LOOK_FOR_THE_FARTHEST = -40;
	private static final double NEAREST = 8;
	private static final int LONGEST_FLIGHT = 400;

	private GunSight() {
	}

	public static Optional<Vec3> eye(CraftBody body, Vec3 place, float bodyYaw, float yaw, float pitch) {
		if (body.kind() == CraftKind.HULL) {
			return Optional.empty();
		}
		return GunPlaces.main(body.shape().model()).flatMap(barrel -> {
			boolean turns = barrel.mount() == Barrel.Mount.TURRET;
			Barrel.Hull hull = new Barrel.Hull(Vectors.of(place), Attitude.of(bodyYaw, 0, 0), 0, false);
			return barrel.eye(hull, turns ? Mth.wrapDegrees(yaw - bodyYaw) : 0, pitch).map(Vectors::of);
		});
	}

	static Vec3 eye(CraftBody body, Entity gunner) {
		return eye(body, body.position(), body.getYRot(), gunner.getYRot(), gunner.getXRot())
			.orElse(gunner.getEyePosition());
	}

	static double distance(double reach, double pitch) {
		double part = Math.clamp((LOOK_FOR_THE_NEAREST - pitch) / (LOOK_FOR_THE_NEAREST - LOOK_FOR_THE_FARTHEST), 0, 1);
		return NEAREST + (reach - NEAREST) * part;
	}

	static Vec3 target(CraftBody body, Entity gunner, WeaponType weapon) {
		if (body.kind().hasAPilot()) {
			Vec3 middle = body.position().add(0, body.shape().height(), 0);
			Vec3d nose = body.gunCrew().hull().attitude().nose();
			return seen(body, middle, Vectors.of(nose), weapon.reach());
		}
		Vec3 eye = eye(body, gunner);
		if (weapon.heavy() && !weapon.guided() && !weapon.aim().flat()) {
			Vec3 level = Vec3.directionFromRotation(0, gunner.getYRot());
			Vec3 place = body.position().add(level.scale(distance(weapon.reach(), gunner.getXRot())));
			return new Vec3(place.x, body.ground().height(place.x, place.z), place.z);
		}
		return seen(body, eye, gunner.getLookAngle(), weapon.reach());
	}

	private static Vec3 seen(CraftBody body, Vec3 eye, Vec3 way, double reach) {
		return clip(body.level(), body, eye, eye.add(way.scale(reach))).getLocation();
	}

	private static BlockHitResult clip(Level level, Entity body, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, body));
	}

	static Optional<Vec3> impact(CraftBody body, WeaponType weapon, Shell shell) {
		if (weapon.guided()) {
			return Optional.of(shell.target());
		}
		if (!weapon.heavy()) {
			return Optional.of(seen(body, shell.from(), Vectors.of(shell.velocity().normalize()), weapon.reach()));
		}
		Vec3 at = shell.from();
		Vec3d velocity = shell.velocity();
		for (int tick = 0; tick < LONGEST_FLIGHT && body.level().isLoaded(BlockPos.containing(at)); tick++) {
			velocity = Lob.next(velocity);
			Vec3 next = at.add(velocity.x(), velocity.y(), velocity.z());
			BlockHitResult hit = clip(body.level(), body, at, next);
			if (hit.getType() != HitResult.Type.MISS) {
				return Optional.of(hit.getLocation());
			}
			at = next;
		}
		return Optional.empty();
	}
}
