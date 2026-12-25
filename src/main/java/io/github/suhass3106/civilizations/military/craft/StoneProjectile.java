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
		StoneProjectile stone = new StoneProjectile(CivEntities.STONE, level);
		stone.blast = blast;
		stone.shooter = shooter;
		stone.setPos(from);
		Vec3d velocity = Lob.velocity(new Vec3d(from.x, from.y, from.z), new Vec3d(to.x, to.y, to.z));
		stone.setDeltaMovement(velocity.x(), velocity.y(), velocity.z());
		level.addFreshEntity(stone);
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

	@Override
	protected boolean canHitEntity(Entity target) {
		return !(target instanceof CraftBody) && !(target instanceof CraftPart) && super.canHitEntity(target);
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
