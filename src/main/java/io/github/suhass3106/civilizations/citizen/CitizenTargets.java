package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Hostility;
import io.github.suhass3106.civilizations.sim.Hostility.Reaction;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TerritoryService;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;

public final class CitizenTargets {
	public static final double GUARD_VISION = 24.0;
	public static final double CITIZEN_VISION = 12.0;
	public static final double MONSTER_RANGE = 16.0;
	public static final int LEAVE_MARGIN = 32;

	private static final int[][] OFFSETS = {
		{0, 0}, {LEAVE_MARGIN, 0}, {-LEAVE_MARGIN, 0}, {0, LEAVE_MARGIN}, {0, -LEAVE_MARGIN}
	};

	private CitizenTargets() {
	}

	public static boolean hasBow(CitizenEntity body) {
		Optional<Village> village = body.village();
		if (village.isEmpty()) {
			return false;
		}
		List<Integer> guards = village.get().citizens.stream()
			.filter(c -> !c.dead && c.job == Job.GUARD)
			.map(c -> c.id)
			.sorted()
			.toList();
		int idx = guards.indexOf(body.citizenId());
		return idx >= 0 && idx % 3 == 2;
	}

	public static Optional<ServerPlayer> findTargetPlayer(CitizenEntity body) {
		return findPlayer(body, Reaction.ATTACK);
	}

	public static Optional<ServerPlayer> findThreatPlayer(CitizenEntity body) {
		return findPlayer(body, Reaction.FLEE);
	}

	private static Optional<ServerPlayer> findPlayer(CitizenEntity body, Reaction wanted) {
		if (!(body.level() instanceof ServerLevel level)) {
			return Optional.empty();
		}
		Optional<Citizen> record = body.record();
		if (record.isEmpty() || record.get().dead) {
			return Optional.empty();
		}
		Optional<Kingdom> kingdom = kingdomOf(body);
		if (kingdom.isEmpty()) {
			return Optional.empty();
		}
		double range = body.job() == Job.GUARD ? GUARD_VISION : CITIZEN_VISION;
		double rangeSq = range * range;
		CivServer civ = CivServer.get(level.getServer());
		boolean healthy = body.getHealth() > body.getMaxHealth() * 0.5F;
		return level.players().stream()
			.filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative())
			.filter(player -> player.distanceToSqr(body) <= rangeSq)
			.filter(player -> reaction(civ, kingdom.get(), record.get(), healthy, player) == wanted)
			.min(Comparator.comparingDouble(body::distanceToSqr));
	}

	public static Optional<Mob> findMonster(CitizenEntity body) {
		if (body.job() != Job.GUARD) {
			return Optional.empty();
		}
		boolean bow = hasBow(body);
		double rangeSq = MONSTER_RANGE * MONSTER_RANGE;
		return body.level().getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(MONSTER_RANGE),
				mob -> mob instanceof Enemy && mob.isAlive() && mob.distanceToSqr(body) <= rangeSq
					&& (!(mob instanceof Creeper) || bow))
			.stream()
			.min(Comparator.comparingDouble(body::distanceToSqr));
	}

	public static boolean keepTarget(CitizenEntity body, LivingEntity target) {
		if (target == null || !target.isAlive() || !(body.level() instanceof ServerLevel level)) {
			return false;
		}
		if (target instanceof ServerPlayer player) {
			if (player.isSpectator() || player.isCreative()) {
				return false;
			}
			Optional<Citizen> record = body.record();
			Optional<Kingdom> kingdom = kingdomOf(body);
			if (record.isEmpty() || record.get().dead || kingdom.isEmpty()) {
				return false;
			}
			CivServer civ = CivServer.get(level.getServer());
			boolean healthy = body.getHealth() > body.getMaxHealth() * 0.5F;
			if (reaction(civ, kingdom.get(), record.get(), healthy, player) != Reaction.ATTACK) {
				return false;
			}
			return nearTerritory(civ, level, kingdom.get(), player.blockPosition(), LEAVE_MARGIN);
		}
		if (body.job() != Job.GUARD) {
			return false;
		}
		if (target instanceof Creeper && !hasBow(body)) {
			return false;
		}
		return target.distanceToSqr(body) <= GUARD_VISION * GUARD_VISION;
	}

	public static boolean isGolemHostile(IronGolem golem, LivingEntity candidate) {
		if (!(candidate instanceof ServerPlayer player) || !player.isAlive()
				|| player.isSpectator() || player.isCreative()) {
			return false;
		}
		if (!(golem.level() instanceof ServerLevel level)) {
			return false;
		}
		CivServer civ = CivServer.get(level.getServer());
		Optional<Kingdom> kingdom = kingdomAt(civ, level, golem.blockPosition());
		if (kingdom.isEmpty()) {
			return false;
		}
		PlayerRef ref = new PlayerRef(player.getUUID());
		int rep = kingdom.get().reputation.getOrDefault(ref, 0);
		if (Standing.of(rep, civ.kingdomSettings()) != Standing.HOSTILE && !kingdom.get().exiles.contains(ref)) {
			return false;
		}
		int margin = golem.getTarget() == candidate ? LEAVE_MARGIN : 0;
		return nearTerritory(civ, level, kingdom.get(), player.blockPosition(), margin);
	}

	private static Reaction reaction(CivServer civ, Kingdom kingdom, Citizen citizen, boolean healthy,
			ServerPlayer player) {
		PlayerRef ref = new PlayerRef(player.getUUID());
		int rep = kingdom.reputation.getOrDefault(ref, 0);
		Standing standing = Standing.of(rep, civ.kingdomSettings());
		boolean exile = kingdom.exiles.contains(ref);
		return Hostility.reaction(citizen, healthy, standing, exile);
	}

	private static Optional<Kingdom> kingdomOf(CitizenEntity body) {
		if (!(body.level() instanceof ServerLevel level)) {
			return Optional.empty();
		}
		CivServer civ = CivServer.get(level.getServer());
		Optional<Kingdom> byVillage = body.village().flatMap(v -> Kingdoms.of(civ.state(), v.id));
		if (byVillage.isPresent()) {
			return byVillage;
		}
		return kingdomAt(civ, level, body.blockPosition());
	}

	private static Optional<Kingdom> kingdomAt(CivServer civ, ServerLevel level, BlockPos pos) {
		Optional<Kingdom> byVillage = Villages.containing(civ.state(), Positions.toPos(pos))
			.flatMap(v -> Kingdoms.of(civ.state(), v.id));
		if (byVillage.isPresent()) {
			return byVillage;
		}
		return TerritoryService.holderAt(level, pos)
			.map(Holder::kingdomId)
			.flatMap(id -> Kingdoms.byId(civ.state(), id));
	}

	private static boolean nearTerritory(CivServer civ, ServerLevel level, Kingdom kingdom, BlockPos pos, int margin) {
		for (int villageId : kingdom.villageIds) {
			Optional<Village> found = Villages.byId(civ.state(), villageId);
			if (found.isPresent()) {
				Village v = found.get();
				double reach = v.buildRadius + margin;
				double dx = pos.getX() - v.centre.x();
				double dz = pos.getZ() - v.centre.z();
				if (dx * dx + dz * dz <= reach * reach) {
					return true;
				}
			}
		}
		if (margin == 0) {
			return TerritoryService.holderAt(level, pos)
				.map(Holder::kingdomId)
				.filter(id -> id == kingdom.id)
				.isPresent();
		}
		for (int[] offset : OFFSETS) {
			if (TerritoryService.holderAt(level, pos.offset(offset[0], 0, offset[1]))
					.map(Holder::kingdomId)
					.filter(id -> id == kingdom.id)
					.isPresent()) {
				return true;
			}
		}
		return false;
	}
}
