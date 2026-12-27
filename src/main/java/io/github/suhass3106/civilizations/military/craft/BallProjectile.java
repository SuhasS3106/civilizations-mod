package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.military.siege.Lob;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BallProjectile extends StoneProjectile {
	private final Set<Integer> hit = new HashSet<>();
	private double damage;
	private int bodies;

	public BallProjectile(EntityType<? extends BallProjectile> type, Level level) {
		super(type, level);
	}

	public static BallProjectile launch(ServerLevel level, Vec3 from, Vec3 to, WeaponType weapon, Entity shooter) {
		return launch(level, from, Lob.flat(new Vec3d(from.x, from.y, from.z), new Vec3d(to.x, to.y, to.z)), weapon,
			shooter);
	}

	static BallProjectile launch(ServerLevel level, Vec3 from, Vec3d velocity, WeaponType weapon, Entity shooter) {
		BallProjectile ball = new BallProjectile(CivEntities.CANNON_BALL, level);
		ball.load(weapon.id());
		ball.damage = weapon.damage();
		ball.bodies = weapon.aim().bodies();
		ball.fly(level, from, velocity, weapon.blast().orElseThrow(), shooter);
		return ball;
	}

	@Override
	protected Item getDefaultItem() {
		return Items.IRON_BLOCK;
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		return !hit.contains(target.getId()) && super.canHitEntity(target);
	}

	private static boolean isACraft(Entity target) {
		return target instanceof CraftBody || target instanceof CraftPart;
	}

	@Override
	protected void onHit(HitResult result) {
		if (result instanceof EntityHitResult body && body.getEntity() instanceof LivingEntity living
				&& level() instanceof ServerLevel level && hit.size() < bodies) {
			hit.add(living.getId());
			living.hurtServer(level, level.damageSources().thrown(this, shooter()), (float) damage);
			return;
		}
		if (result instanceof EntityHitResult body && isACraft(body.getEntity()) && level() instanceof ServerLevel level) {
			body.getEntity().hurtServer(level, level.damageSources().thrown(this, shooter()), (float) damage);
		}
		super.onHit(result);
	}
}
