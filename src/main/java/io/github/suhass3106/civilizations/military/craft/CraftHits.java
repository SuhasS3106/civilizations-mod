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

	private CraftHits() {
	}

	static boolean hurt(ServerLevel level, CraftBody body, DamageSource source, float amount) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> craft = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		Optional<UnitType> type = craft.flatMap(c -> CivilizationsMod.MILITARY.catalog().unit(c.typeId));
		if (type.isEmpty() || !isEnemy(civ.state(), craft.get(), body, source.getEntity())) {
			return false;
		}
		RandomSource random = level.getRandom();
		List<String> parts = type.get().parts().keySet().stream().sorted().toList();
		PartResult result = CraftParts.hit(craft.get(), type.get(), parts.get(random.nextInt(parts.size())),
			CraftParts.FRONT, amount);
		if (result.outcome() == PartResult.Outcome.DESTROYED) {
			destroy(level, civ, body, craft.get());
		} else if (result.healthLost() > 0) {
			if (isOfMetal(body)) {
				CraftSounds.play(level, body.position(), CraftSound.HIT, 0.7F, 1);
			} else {
				level.playSound(null, body.blockPosition(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 0.6F,
					0.8F);
			}
			Vec3 from = source.getSourcePosition() != null ? source.getSourcePosition() : body.position();
			GunRelocation.onHit(civ.state(), craft.get(), type.get(), new Vec3d(from.x, from.y, from.z),
				level.getGameTime());
		}
		civ.markDirty();
		return result.healthLost() > 0;
	}

	private static boolean isEnemy(CivWorldState state, Craft craft, CraftBody body, Entity attacker) {
		if (craft.isForEverybody()) {
			return attacker != null && attacker != body && !body.hasPassenger(attacker);
		}
		return Attackers.kingdom(state, attacker).stream()
			.anyMatch(kingdom -> Sides.relation(state, craft.kingdomId, kingdom) == Relation.ENEMY);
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
