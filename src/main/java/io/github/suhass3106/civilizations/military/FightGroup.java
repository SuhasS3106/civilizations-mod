package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.EnemyClaims;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Kind;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.military.mind.SquadPlan;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.AABB;

public final class FightGroup {
	private static final double HEARING = 16;
	private static final double HEARING_HEIGHT = 3;
	private static final int LOOKERS_FOR_ONE_ENEMY = 3;
	private static final double AIR_BELOW = 3;
	private static final int CHANGE_TICKS = 20;

	private final KnownEnemies enemies = new KnownEnemies();
	private final EnemyClaims claims = new EnemyClaims();
	private final Map<Integer, SquadMind> minds = new HashMap<>();
	private final Map<Integer, SquadPlan> plans = new HashMap<>();
	private final Map<SoldierId, BlockPos> slots = new HashMap<>();
	private final Map<BlockPos, Long> changes = new HashMap<>();
	private long lastBlockChange;
	private boolean useNetworks;

	public void useNetworks(boolean networks) {
		useNetworks = networks;
	}

	public KnownEnemies enemies() {
		return enemies;
	}

	public EnemyClaims claims() {
		return claims;
	}

	public Map<SoldierId, BlockPos> slots() {
		return slots;
	}

	public Optional<SquadMind> mind(Squad squad) {
		return Optional.ofNullable(minds.get(squad.id));
	}

	public Optional<SquadPlan> plan(Squad squad) {
		return Optional.ofNullable(plans.get(squad.id));
	}

	public boolean look(ServerLevel level, Collection<? extends Mob> lookers, double vision,
			Predicate<LivingEntity> hostile, long tick) {
		forgetThoseWhoAreNoEnemies(level, hostile);
		if (lookers.isEmpty()) {
			return false;
		}
		AABB area = lookers.stream().map(Mob::getBoundingBox).reduce(AABB::minmax).orElseThrow().inflate(vision);
		boolean seen = false;
		for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, area, hostile)) {
			List<? extends Mob> near = lookers.stream()
				.filter(looker -> looker.distanceToSqr(candidate) <= vision * vision)
				.sorted(Comparator.comparingDouble(looker -> looker.distanceToSqr(candidate)))
				.limit(LOOKERS_FOR_ONE_ENEMY)
				.toList();
			boolean inSight = near.stream().anyMatch(looker -> looker.hasLineOfSight(candidate));
			if (inSight || near.stream().anyMatch(looker -> hears(looker, candidate))) {
				see(candidate, tick);
			}
			seen |= inSight;
		}
		return seen;
	}

	private static boolean hears(Mob looker, LivingEntity candidate) {
		return candidate.position().subtract(looker.position()).horizontalDistance() <= HEARING
			&& Math.abs(candidate.getY() - looker.getY()) <= HEARING_HEIGHT;
	}

	private void forgetThoseWhoAreNoEnemies(ServerLevel level, Predicate<LivingEntity> hostile) {
		for (Enemy enemy : enemies.all()) {
			if (level.getEntity(enemy.id()) instanceof LivingEntity entity && hostile.test(entity)) {
				continue;
			}
			enemies.forget(enemy.id());
			claims.dead(enemy.id());
		}
	}

	public void see(LivingEntity entity, long tick) {
		enemies.see(new Enemy(entity.getId(), LevelGround.vector(entity.position()), tick,
			entity.getHealth() / entity.getMaxHealth(), kind(entity), danger(entity)));
	}

	private static Kind kind(LivingEntity entity) {
		boolean strong = HeroCounters.isStrong(entity);
		boolean flies = !entity.onGround()
			&& entity.level().noCollision(entity, entity.getBoundingBox().expandTowards(0, -AIR_BELOW, 0));
		boolean hasAGun = entity.getMainHandItem().getItem() instanceof GunItem;
		boolean shoots = hasAGun || entity.getMainHandItem().getItem() instanceof ProjectileWeaponItem
			|| entity instanceof RangedAttackMob && entity.getMainHandItem().isEmpty();
		return new Kind(strong, entity instanceof Creeper, flies, shoots, strong && HeroCounters.against(entity),
			entity.getMainHandItem().is(ItemTags.SPEARS), hasAGun);
	}

	private static double danger(LivingEntity entity) {
		return entity instanceof Mob mob && mob.getTarget() instanceof CitizenEntity citizen
			&& !BodySides.fights(citizen) ? 1 : 0;
	}

	public void plan(List<Squad> squads, Set<SoldierId> offDuty, LevelGround ground, Vec3d retreat, long tick) {
		for (Squad squad : squads) {
			plan(squad, offDuty, ground, retreat, Optional.empty(), tick);
		}
		keepOnly(squads, tick);
	}

	public void plan(Squad squad, Set<SoldierId> offDuty, LevelGround ground, Vec3d retreat, Optional<Vec3d> goal,
			long tick) {
		SquadMind mind = minds.computeIfAbsent(squad.id, id -> new SquadMind(claims, retreat));
		mind.retreatTo(retreat);
		mind.goal(goal);
		mind.offDuty(offDuty);
		mind.useNetworks(useNetworks);
		plans.put(squad.id, mind.plan(squad, enemies, ground, tick));
	}

	public void keepOnly(List<Squad> squads, long tick) {
		changes.values().removeIf(changed -> tick - changed > CHANGE_TICKS);
		Set<Integer> ids = new HashSet<>();
		Set<SoldierId> members = new HashSet<>();
		for (Squad squad : squads) {
			ids.add(squad.id);
			squad.members.forEach(member -> members.add(member.id));
		}
		minds.keySet().retainAll(ids);
		plans.keySet().retainAll(ids);
		slots.keySet().retainAll(members);
	}

	public long lastBlockChange() {
		return lastBlockChange;
	}

	public void blockChanged(BlockPos pos, long tick) {
		lastBlockChange = tick;
		changes.put(pos.immutable(), tick);
		minds.values().forEach(mind -> mind.blockChanged(middle(pos)));
	}

	public List<Vec3d> changesSince(long tick) {
		return changes.entrySet().stream().filter(change -> change.getValue() >= tick)
			.map(change -> middle(change.getKey())).toList();
	}

	private static Vec3d middle(BlockPos pos) {
		return new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
	}

	public void leave(Soldier soldier) {
		claims.release(soldier.id);
		slots.remove(soldier.id);
	}
}
