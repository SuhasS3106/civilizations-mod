package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Glide;
import io.github.suhass3106.civilizations.sim.military.craft.RailMovement;
import io.github.suhass3106.civilizations.sim.military.craft.VehicleDriver;
import io.github.suhass3106.civilizations.sim.military.type.Kinds;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;

final class VehicleDriving {
	private static final double SEES_OTHERS = 24;
	private static final int LOOK_INTERVAL = 20;

	private final Map<Integer, VehicleDriver> drivers = new HashMap<>();
	private final Map<Integer, Vec3d> dangers = new HashMap<>();

	void keep(Set<Integer> crafts) {
		drivers.keySet().retainAll(crafts);
		dangers.keySet().retainAll(crafts);
	}

	boolean drive(ServerLevel level, CivWorldState state, Craft craft, CraftBody body) {
		if (body.kind() == CraftKind.RAIL) {
			driveOnRails(craft, body);
			return true;
		}
		boolean isVehicle = body.kind() == CraftKind.TRACK && !craft.isAPost()
			&& CivilizationsMod.MILITARY.catalog().unit(craft.typeId)
				.filter(type -> !type.movement().kind().equals(Kinds.TOWED)).isPresent();
		Vec3d wanted = craft.motion.position();
		if (!isVehicle || wanted.subtract(body.motion().position()).horizontalLength() > Glide.LONGEST) {
			drivers.remove(craft.id);
			return false;
		}
		if (craft.crew.isEmpty() || !CraftParts.canMove(craft)) {
			drivers.remove(craft.id);
			CraftControl nobody = new CraftControl(0, 0, body.motion().yaw(), 0, true);
			body.moveTo(CraftCollision.apart(body, body.motion(),
				body.movement().step(body.motion(), nobody, body.profile(), body.ground())));
			craft.motion = body.motion();
			return true;
		}
		look(level, state, craft, body);
		VehicleDriver driver = drivers.computeIfAbsent(craft.id,
			id -> new VehicleDriver(id, body.shape().width(), body.shape().length(), body.profile()));
		CraftMotion next = body.movement().step(body.motion(), driver.steer(body.motion(), wanted,
			Optional.ofNullable(dangers.get(craft.id)), others(level, craft, body), body.profile(), body.ground()),
			body.profile(), body.ground());
		body.moveTo(CraftCollision.apart(body, body.motion(), next));
		return true;
	}

	private static void driveOnRails(Craft craft, CraftBody body) {
		CraftMotion now = body.motion();
		boolean canDrive = !craft.crew.isEmpty() && CraftParts.canMove(craft);
		CraftControl control = canDrive ? RailMovement.steer(now, craft.motion.position(), body.profile())
			: new CraftControl(0, 0, now.yaw(), 0, true);
		body.moveTo(body.movement().step(now, control, body.profile(), body.ground()));
		if (body.motion().speed() == 0) {
			craft.motion = body.motion();
		}
	}

	private void look(ServerLevel level, CivWorldState state, Craft craft, CraftBody body) {
		if (Math.floorMod(level.getGameTime() + craft.id, LOOK_INTERVAL) != 0) {
			return;
		}
		dangers.remove(craft.id);
		if (state.military.wars.isEmpty()) {
			return;
		}
		GunTargets targets = new GunTargets(level, craft, body);
		CivilizationsMod.MILITARY.catalog().unit(craft.typeId).stream()
			.flatMap(type -> type.weapons().stream())
			.flatMap(id -> CivilizationsMod.MILITARY.catalog().weapon(id).stream())
			.filter(WeaponType::heavy)
			.flatMap(targets::inOrder)
			.findFirst()
			.ifPresent(place -> dangers.put(craft.id, new Vec3d(place.x, place.y, place.z)));
	}

	private static List<VehicleDriver.Other> others(ServerLevel level, Craft craft, CraftBody body) {
		Stream<CraftBody> near = level.getEntitiesOfClass(CraftBody.class, body.getBoundingBox().inflate(SEES_OTHERS),
			other -> other != body && !other.isRemoved()).stream();
		return near.map(other -> new VehicleDriver.Other(other.craftId().orElse(craft.id - 1), other.motion().position(),
			other.motion().yaw(), other.shape().length())).toList();
	}
}
