package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.air.AirBase;
import io.github.suhass3106.civilizations.sim.military.air.Flight;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequests;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class AircraftFlight {
	private static final int TICKS_BETWEEN_BOMBS = 10;
	private static final double BOMBS_FROM = 100;
	private static final double APPROACH_SPEED = 1.1;
	private static final double TOUCHES = 0.01;
	private static final double CIRCLE_TURN = 25;
	private static final double CIRCLE_HEIGHT = 40;
	private static final double CIRCLE_CLIMB = -10;

	private record LoadedGround(MotionGround ground) implements MotionGround {
		@Override
		public double height(double x, double z) {
			return ground.height(x, z);
		}

		@Override
		public double waterDepth(double x, double z) {
			return ground.waterDepth(x, z);
		}

		@Override
		public boolean ready(int chunkX, int chunkZ) {
			return true;
		}
	}

	private AircraftFlight() {
	}

	static CraftMotion start(ServerLevel level, Craft craft, UnitType type) {
		Vec3d place = craft.motion.position();
		if (craft.mission.manoeuvre().usesTheRunway()) {
			return new CraftMotion(place, craft.motion.yaw(), 0, 0, type.movement().minimumSpeed() * APPROACH_SPEED);
		}
		double height = new LevelGround(level, level.getMinY()).height(place.x(), place.z()) + Missions.cruiseHeight(type);
		return new CraftMotion(new Vec3d(place.x(), Math.max(place.y(), height), place.z()), craft.motion.yaw(), 0, 0,
			type.movement().speed());
	}

	static void circle(Craft craft, CraftBody body) {
		MotionGround ground = new LoadedGround(body.ground());
		CraftMotion now = body.motion();
		CraftControl control;
		if (body.kind() == CraftKind.HOVER) {
			control = new CraftControl(0, 0, now.yaw(), 0, true);
		} else {
			double altitude = now.position().y() - ground.height(now.position().x(), now.position().z());
			double pitch = altitude < CIRCLE_HEIGHT ? CIRCLE_CLIMB : 0;
			double yaw = Mth.wrapDegrees(now.yaw() + CIRCLE_TURN);
			control = new CraftControl(1, 0, yaw, pitch, false);
		}
		craft.motion = body.movement().step(now, control, body.profile(), ground);
		body.moveTo(craft.motion);
	}

	static void step(ServerLevel level, CivWorldState state, Craft craft, CraftBody body) {
		Optional<UnitType> type = CivilizationsMod.MILITARY.catalog().unit(craft.typeId);
		Optional<AirBase> home = AirBase.homeOf(state, CivilizationsMod.MILITARY.catalog(), craft);
		if (type.isEmpty() || home.isEmpty()) {
			return;
		}
		if (craft.mission.manoeuvre() == Manoeuvre.WAIT) {
			body.moveTo(craft.motion);
			return;
		}
		MotionGround ground = new LoadedGround(body.ground());
		Manoeuvre next = Missions.next(state, craft, type.get(), home.get(), ground);
		craft.mission = craft.mission.now(next);
		CraftControl control = Missions.steer(craft, type.get(), home.get(), body.profile(), ground);
		craft.motion = body.movement().step(craft.motion, control, body.profile(), ground);
		body.moveTo(craft.motion);
		if (Missions.falls(craft, type.get())) {
			if (isOnTheGround(craft, ground)) {
				Missions.landHere(state, craft, type.get(), craft.motion.position());
			}
			return;
		}
		if (next == Manoeuvre.ATTACK_RUN) {
			if (craft.mission.kind() != Mission.Kind.PICK_UP) {
				attack(level, state, craft, type.get(), body);
			} else if (isOnTheGround(craft, ground)) {
				AirDrop.board(state, craft);
			}
		}
		if (Flight.hasLanded(next, craft.motion, ground)) {
			Missions.finish(state, CivilizationsMod.MILITARY.catalog(), craft, home.get());
			body.moveTo(craft.motion);
		}
	}

	private static boolean isOnTheGround(Craft craft, MotionGround ground) {
		Vec3d at = craft.motion.position();
		return at.y() - ground.height(at.x(), at.z()) <= TOUCHES;
	}

	private static boolean dropsBombs(CivWorldState state, Craft craft) {
		return craft.mission.kind() == Mission.Kind.STRIKE
			|| craft.mission.kind() == Mission.Kind.SUPPORT && HelpRequests.answeredBy(state, craft).isPresent();
	}

	private static void fireMissile(ServerLevel level, CivWorldState state, Craft craft, UnitType type, CraftBody body) {
		Missions.missile(CivilizationsMod.MILITARY.catalog(), craft, type)
			.filter(weapon -> level.getGameTime() % weapon.interval() == 0)
			.filter(weapon -> HelpRequests.answeredBy(state, craft).isPresent()).ifPresent(weapon -> {
				craft.heavyAmmunition -= weapon.ammunitionPerShot();
				Vec3d at = craft.motion.position();
				Vec3d target = craft.mission.target();
				MissileProjectile.launch(level, new Vec3(at.x(), at.y() - 1, at.z()),
					new Vec3(target.x(), target.y(), target.z()), weapon, body, Optional.empty());
			});
	}

	private static void attack(ServerLevel level, CivWorldState state, Craft craft, UnitType type, CraftBody body) {
		Mission.Kind kind = craft.mission.kind();
		if (kind == Mission.Kind.TRANSPORT || kind == Mission.Kind.FEED) {
			boolean loaded = craft.mission.cargo() > 0;
			Missions.deliver(state, CivilizationsMod.MILITARY.catalog(), craft);
			if (loaded && craft.mission.cargo() == 0) {
				Vec3d at = craft.motion.position();
				StoneProjectile.parcel(level, new Vec3(at.x(), at.y() - 1, at.z()), body);
			}
			return;
		}
		Vec3d way = craft.mission.target().subtract(craft.motion.position());
		if (kind == Mission.Kind.DROP) {
			if (way.horizontalLength() <= BOMBS_FROM) {
				AirDrop.release(state, craft, new DryGround(level));
			}
			return;
		}
		if (kind == Mission.Kind.SUPPORT && body.kind() == CraftKind.HOVER) {
			fireMissile(level, state, craft, type, body);
			return;
		}
		if (!dropsBombs(state, craft) || level.getGameTime() % TICKS_BETWEEN_BOMBS != 0
				|| way.horizontalLength() > BOMBS_FROM) {
			return;
		}
		Missions.bomb(CivilizationsMod.MILITARY.catalog(), craft, type).ifPresent(bomb -> {
			craft.heavyAmmunition -= bomb.ammunitionPerShot();
			Vec3d at = craft.motion.position();
			StoneProjectile.drop(level, new Vec3(at.x(), at.y() - 1, at.z()),
				new Vec3(craft.mission.target().x(), craft.mission.target().y(), craft.mission.target().z()),
				bomb, body);
		});
	}
}
