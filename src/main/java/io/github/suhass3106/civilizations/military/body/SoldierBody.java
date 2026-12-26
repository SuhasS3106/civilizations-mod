package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.citizen.CitizenPathNavigation;
import io.github.suhass3106.civilizations.military.SoldierDriver;
import io.github.suhass3106.civilizations.military.SoldierDriver.Post;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.air.Fall;
import io.github.suhass3106.civilizations.sim.military.mind.SquadPlan;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SoldierBody extends Mob {
	public static final int UNDYED = 0xFFFFFF;
	private static final EntityDataAccessor<String> CLOTHES =
		SynchedEntityData.defineId(SoldierBody.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> COLOUR =
		SynchedEntityData.defineId(SoldierBody.class, EntityDataSerializers.INT);
	private static final double FIST_DAMAGE = 3.0;
	private static final double STEP_HEIGHT = 1.0;
	private static final double PATH_RANGE = 48;
	private static final int KNOCKBACK_TICKS = 10;
	private static final double ARRIVED = 0.01;
	private static final double HORSE_REACH = 5;
	private static final float ARROW_SPEED = 1.6F;
	private static final double ARROW_RISE = 0.2;
	private static final double CHEST_HEIGHT = 1.0 / 3.0;
	private static final float KNEELING_HEIGHT = 0.7F;

	private Vec3 place;
	private double speed;
	private int knockbackTicks;
	private OptionalInt kingdomId = OptionalInt.empty();
	private Optional<SoldierId> soldierId = Optional.empty();
	private String unitId = "";
	private boolean equipmentChanged;
	private boolean hangsOnAParachute;
	private Optional<SoldierHorse> waitingHorse = Optional.empty();
	private final SoldierDriver driver = new SoldierDriver(this);

	public SoldierBody(EntityType<? extends SoldierBody> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CLOTHES, "");
		builder.define(COLOUR, UNDYED);
	}

	public void dress(String clothes, int colour) {
		entityData.set(CLOTHES, clothes);
		entityData.set(COLOUR, colour);
	}

	public String clothes() {
		return entityData.get(CLOTHES);
	}

	public int colour() {
		return entityData.get(COLOUR);
	}

	public OptionalInt kingdomId() {
		return kingdomId;
	}

	public void serve(int kingdom) {
		kingdomId = OptionalInt.of(kingdom);
	}

	public void bind(SoldierId soldier, int kingdom) {
		soldierId = Optional.of(soldier);
		serve(kingdom);
	}

	public Optional<SoldierId> soldierId() {
		return soldierId;
	}

	public SoldierDriver driver() {
		return driver;
	}

	public void kneel(boolean kneels) {
		Pose wanted = kneels && !isPassenger() ? Pose.CROUCHING : Pose.STANDING;
		if (getPose() != wanted) {
			setPose(wanted);
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		EntityDimensions standing = super.getDefaultDimensions(pose);
		return pose == Pose.CROUCHING ? standing.scale(1, KNEELING_HEIGHT) : standing;
	}

	public boolean leaveTheHorse() {
		if (!(getVehicle() instanceof SoldierHorse horse)) {
			return false;
		}
		horse.waitFor(this);
		waitingHorse = Optional.of(horse);
		stopRiding();
		return true;
	}

	public void takeTheHorse() {
		waitingHorse = waitingHorse.filter(SoldierHorse::isAlive);
		waitingHorse.filter(horse -> !isPassenger() && horse.distanceTo(this) <= HORSE_REACH).ifPresent(horse -> {
			if (startRiding(horse, true, false)) {
				waitingHorse = Optional.empty();
			}
		});
	}

	String unit() {
		return unitId;
	}

	void unit(String id) {
		unitId = id;
	}

	void protect(int ticks, float damage) {
		invulnerableTime = ticks;
		lastHurt = damage;
	}

	float lastDamage() {
		return lastHurt;
	}

	boolean equipmentChanged() {
		return equipmentChanged;
	}

	void equipmentIsKnown() {
		equipmentChanged = false;
	}

	@Override
	public void onEquipItem(EquipmentSlot slot, ItemStack before, ItemStack after) {
		super.onEquipItem(slot, before, after);
		equipmentChanged = true;
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		CitizenPathNavigation navigation = new CitizenPathNavigation(this, level);
		navigation.setCanOpenDoors(true);
		return navigation;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.ATTACK_DAMAGE, FIST_DAMAGE)
			.add(Attributes.FOLLOW_RANGE, PATH_RANGE)
			.add(Attributes.STEP_HEIGHT, STEP_HEIGHT);
	}

	public void walkTo(Vec3 target, double blocksEachTick) {
		place = target;
		speed = blocksEachTick;
	}

	public void face(Vec3 target) {
		float yaw = (float) (Mth.atan2(target.z - getZ(), target.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	public void hit(ServerLevel level, LivingEntity target) {
		face(target.position());
		swing(InteractionHand.MAIN_HAND);
		doHurtTarget(level, SoldierHorse.struck(target));
	}

	public void shoot(ServerLevel level, LivingEntity target, double spread) {
		face(target.position());
		ItemStack ammunition = new ItemStack(Items.ARROW);
		SoldierArrow arrow = newArrow(level, ammunition);
		arrow.setBaseDamageFromMob(1.0F);
		double x = target.getX() - getX();
		double y = target.getY(CHEST_HEIGHT) - arrow.getY();
		double z = target.getZ() - getZ();
		double rise = Math.sqrt(x * x + z * z) * ARROW_RISE;
		Projectile.spawnProjectileUsingShoot(arrow, level, ammunition, x, y + rise, z, ARROW_SPEED, (float) spread);
		playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F);
	}

	protected SoldierArrow newArrow(ServerLevel level, ItemStack ammunition) {
		return new SoldierArrow(level, this, ammunition, getMainHandItem());
	}

	public void raiseShield(boolean raised) {
		if (raised) {
			startUsingItem(InteractionHand.OFF_HAND);
		} else {
			stopUsingItem();
		}
	}

	public boolean inKnockback() {
		return knockbackTicks > 0;
	}

	@Override
	public void knockback(double power, double x, double z, DamageSource source, float damage,
			boolean comesFromEffect) {
		super.knockback(power, x, z, source, damage, comesFromEffect);
		knockbackTicks = KNOCKBACK_TICKS;
	}

	public void jump(ServerLevel level) {
		hangsOnAParachute = true;
		ParachuteBody.open(level, this);
	}

	public boolean hangsOnAParachute() {
		return hangsOnAParachute;
	}

	private void hang() {
		setDeltaMovement(0, Math.max(getDeltaMovement().y, -Fall.SPEED), 0);
		resetFallDistance();
		hangsOnAParachute = !onGround() && !isInWater();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (hangsOnAParachute) {
			hang();
			return;
		}
		if (soldierId.isPresent() && level.dimension() != Level.NETHER) {
			Optional<Post> post = CivServer.get(level.getServer()).soldierBodies().post(this);
			Optional<SquadPlan> plan = post.flatMap(p -> p.group().plan(p.squad()));
			plan.ifPresentOrElse(p -> driver.tick(post.get(), p), driver::stop);
			return;
		}
		if (inKnockback()) {
			knockbackTicks--;
		} else if (place != null) {
			stepTowards(place);
		}
	}

	private void stepTowards(Vec3 target) {
		Vec3 way = new Vec3(target.x - getX(), 0, target.z - getZ());
		double distance = way.length();
		if (distance < ARRIVED) {
			setDeltaMovement(0, getDeltaMovement().y, 0);
			place = null;
			return;
		}
		Vec3 step = way.scale(Math.min(speed, distance) / distance);
		setDeltaMovement(step.x, getDeltaMovement().y, step.z);
		face(target);
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < Detail.GROUP.farthest() * Detail.GROUP.farthest();
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}
}
