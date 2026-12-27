package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.sim.military.siege.Lob;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
	public static final String PARCEL = "parcel";
	private static final EntityDataAccessor<String> LOAD =
		SynchedEntityData.defineId(StoneProjectile.class, EntityDataSerializers.STRING);
	private static final int LONGEST_FLIGHT = 400;
	private static final double PARCEL_SPEED = 0.35;

	private Blast blast;
	private Entity shooter;

	public StoneProjectile(EntityType<? extends StoneProjectile> type, Level level) {
		super(type, level);
	}

	static void launch(ServerLevel level, Vec3 from, Vec3 to, Blast blast, Entity shooter) {
		new StoneProjectile(CivEntities.STONE, level).fly(level, from, to, blast, shooter);
	}

	static void lob(ServerLevel level, Vec3 from, Vec3d velocity, WeaponType weapon, Entity shooter) {
		StoneProjectile shot = new StoneProjectile(CivEntities.STONE, level);
		shot.load(weapon.id());
		shot.fly(level, from, velocity, weapon.blast().orElseThrow(), shooter);
	}

	static void drop(ServerLevel level, Vec3 from, Vec3 to, WeaponType weapon, Entity shooter) {
		double ticks = Math.max(1, Math.sqrt(2 * Math.max(0, from.y - to.y) / Lob.GRAVITY));
		StoneProjectile bomb = new StoneProjectile(CivEntities.STONE, level);
		bomb.load(weapon.id());
		bomb.fly(level, from, new Vec3d((to.x - from.x) / ticks, 0, (to.z - from.z) / ticks),
			weapon.blast().orElseThrow(), shooter);
	}

	static void parcel(ServerLevel level, Vec3 from, Entity shooter) {
		StoneProjectile parcel = new StoneProjectile(CivEntities.STONE, level);
		parcel.load(PARCEL);
		parcel.fly(level, from, new Vec3d(0, -PARCEL_SPEED, 0), null, shooter);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LOAD, "");
	}

	protected final void load(String load) {
		entityData.set(LOAD, load);
	}

	public String load() {
		return entityData.get(LOAD);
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
		return load().equals(PARCEL) ? 0 : Lob.GRAVITY;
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
		Entity carrier = target.getRootVehicle();
		return shooter != null && (carrier == shooter
			|| target instanceof CraftPart part && part.isPartOf(shooter)
			|| carrier instanceof DeckAnchor deck && deck.craft().filter(ship -> ship == shooter).isPresent());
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
