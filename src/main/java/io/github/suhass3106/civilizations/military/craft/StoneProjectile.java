package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.sim.military.siege.Lob;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class StoneProjectile extends ThrowableItemProjectile {
	private static final int LONGEST_FLIGHT = 400;

	private Blast blast;
	private Entity shooter;

	public StoneProjectile(EntityType<? extends StoneProjectile> type, Level level) {
		super(type, level);
	}

	static void launch(ServerLevel level, Vec3 from, Vec3 to, Blast blast, Entity shooter) {
		new StoneProjectile(CivEntities.STONE, level).fly(level, from, to, blast, shooter);
	}

	static void drop(ServerLevel level, Vec3 from, Vec3 to, Blast blast, Entity shooter) {
		double ticks = Math.max(1, Math.sqrt(2 * Math.max(0, from.y - to.y) / Lob.GRAVITY));
		new StoneProjectile(CivEntities.STONE, level).fly(level, from,
			new Vec3d((to.x - from.x) / ticks, 0, (to.z - from.z) / ticks), blast, shooter);
	}

	protected final void fly(ServerLevel level, Vec3 from, Vec3 to, Blast newBlast, Entity newShooter) {
		fly(level, from, Lob.velocity(new Vec3d(from.x, from.y, from.z), new Vec3d(to.x, to.y, to.z)), newBlast,
			newShooter);
	}

	protected final void fly(ServerLevel level, Vec3 from, Vec3d velocity, Blast newBlast, Entity newShooter) {
		blast = newBlast;
		shooter = newShooter;
		setPos(from);
		setDeltaMovement(velocity.x(), velocity.y(), velocity.z());
		level.addFreshEntity(this);
	}

	@Override
	protected Item getDefaultItem() {
		return Items.COBBLESTONE;
	}

	@Override
	protected double getDefaultGravity() {
		return Lob.GRAVITY;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount > LONGEST_FLIGHT) {
			discard();
		}
	}

	protected final Entity shooter() {
		return shooter;
	}

	private boolean isOnTheShooter(Entity target) {
		return target == shooter || target instanceof CraftPart part && part.isPartOf(shooter);
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		return !isOnTheShooter(target) && super.canHitEntity(target);
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (level() instanceof ServerLevel level) {
			if (blast != null) {
				Blasts.explode(level, result.getLocation(), blast, shooter);
			}
			discard();
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
