package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.GunRelocation;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class CraftHits {
	private static final int SMOKE = 30;

	private record Struck(CivServer civ, CraftBody body, Craft craft, UnitType type) {
	}

	private CraftHits() {
	}

	static boolean hurt(ServerLevel level, CraftBody body, DamageSource source, float amount) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> craft = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		Optional<UnitType> type = craft.flatMap(c -> CivilizationsMod.MILITARY.catalog().unit(c.typeId));
		if (type.isEmpty() || !isEnemy(civ.state(), craft.get(), body, source.getEntity())) {
			return false;
		}
		List<String> parts = type.get().parts().keySet().stream()
			.filter(part -> CraftParts.health(craft.get(), part) > 0).sorted().toList();
		if (parts.isEmpty()) {
			return false;
		}
		PartResult result = CraftParts.hit(craft.get(), type.get(),
			parts.get(level.getRandom().nextInt(parts.size())), CraftParts.FRONT, amount);
		Vec3 from = source.getSourcePosition() != null ? source.getSourcePosition() : body.position();
		return settle(level, new Struck(civ, body, craft.get(), type.get()), result, source.getEntity(), from);
	}

	static boolean bullet(ServerLevel level, CraftBody body, ServerPlayer shooter, Vec3 way, double damage) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> craft = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		Optional<UnitType> type = craft.flatMap(c -> CivilizationsMod.MILITARY.catalog().unit(c.typeId));
		if (type.isEmpty() || !isEnemy(civ.state(), craft.get(), body, shooter)) {
			return false;
		}
		String side = CraftParts.sideHit(body.getYRot(), new Vec3d(way.x, way.y, way.z));
		PartResult result = CraftParts.bullet(craft.get(), type.get(), side, damage);
		return settle(level, new Struck(civ, body, craft.get(), type.get()), result, shooter, shooter.position());
	}

	static void ram(ServerLevel level, CraftBody body, CraftBody other, double share) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> craft = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		Optional<UnitType> type = craft.flatMap(c -> CivilizationsMod.MILITARY.catalog().unit(c.typeId));
		type.ifPresent(unit -> settle(level, new Struck(civ, body, craft.get(), unit),
			CraftParts.ram(craft.get(), unit, share), other, other.position()));
	}

	private static boolean settle(ServerLevel level, Struck struck, PartResult result, Entity attacker, Vec3 from) {
		if (result.healthLost() <= 0) {
			return false;
		}
		boolean isDestroyed = result.outcome() == PartResult.Outcome.DESTROYED;
		HitReports.add(player(attacker).orElse(null), struck.body(), isDestroyed);
		if (isDestroyed) {
			destroy(level, struck.civ(), struck.body(), struck.craft());
		} else {
			struck.body().showHealth(struck.type(), struck.craft());
			playHit(level, struck.body());
			GunRelocation.onHit(struck.civ().state(), struck.craft(), struck.type(), new Vec3d(from.x, from.y, from.z),
				level.getGameTime());
		}
		struck.civ().markDirty();
		return true;
	}

	private static void playHit(ServerLevel level, CraftBody body) {
		if (isOfMetal(body)) {
			CraftSounds.play(level, body.position(), CraftSound.HIT, 0.7F, 1);
		} else {
			level.playSound(null, body.blockPosition(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 0.6F,
				0.8F);
		}
	}

	private static Optional<ServerPlayer> player(Entity attacker) {
		return switch (attacker) {
			case ServerPlayer player -> Optional.of(player);
			case CraftBody body -> body.driver();
			case null, default -> Optional.empty();
		};
	}

	private static boolean isEnemy(CivWorldState state, Craft craft, CraftBody body, Entity attacker) {
		if (attacker == null || attacker == body || body.hasPassenger(attacker)) {
			return false;
		}
		if (craft.isForEverybody()) {
			return true;
		}
		OptionalInt kingdom = Attackers.kingdom(state, attacker);
		if (player(attacker).isPresent()) {
			return kingdom.isEmpty() || kingdom.getAsInt() != craft.kingdomId;
		}
		return kingdom.isPresent()
			&& Sides.relation(state, craft.kingdomId, kingdom.getAsInt()) == Relation.ENEMY;
	}

	static void destroy(ServerLevel level, CivServer civ, CraftBody body, Craft craft) {
		RandomSource random = level.getRandom();
		SeaBattles.sink(civ.state(), CivilizationsMod.MILITARY.catalog(), craft,
			() -> random.nextDouble() < Wrecks.CREW_LIVES);
		smoke(level, body);
		for (Entity passenger : List.copyOf(body.getPassengers())) {
			if (passenger instanceof ServerPlayer player) {
				CraftDriving.leaveSafely(player);
			}
		}
		body.ejectPassengers();
		body.discard();
	}

	static void smoke(ServerLevel level, CraftBody body) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, body.getX(), body.getY() + 1, body.getZ(), SMOKE,
			body.shape().width() / 2, 1, body.shape().width() / 2, 0.02);
		if (isOfMetal(body)) {
			CraftSounds.play(level, body.position(), CraftSound.CRASH, 1, 0.8F);
		} else {
			level.playSound(null, body.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 1F, 0.7F);
		}
	}

	private static boolean isOfMetal(CraftBody body) {
		return CraftEngine.of(body.shape().model()).metal();
	}
}
