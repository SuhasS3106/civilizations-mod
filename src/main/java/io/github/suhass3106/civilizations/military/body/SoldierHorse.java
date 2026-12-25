package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Mount;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SoldierHorse extends Horse {
	private static final int LEAVES_AFTER = 200;
	private static final double FLIGHT = 24;
	private static final double FLIGHT_SPEED = 1;
	private static final float LEAST_HEALTH = 0.01F;

	private static final double FOLLOW_FROM = 4;
	private int ticksAlone;
	private Optional<SoldierBody> owner = Optional.empty();

	public SoldierHorse(EntityType<? extends SoldierHorse> type, Level level) {
		super(type, level);
	}

	static Optional<SoldierHorse> under(ServerLevel level, SoldierBody rider, Soldier soldier, UnitType unit, Mount mount) {
		SoldierHorse horse = new SoldierHorse(CivEntities.SOLDIER_HORSE, level);
		horse.setPos(rider.position());
		if (!level.noCollision(horse)) {
			return Optional.empty();
		}
		horse.setTamed(true);
		horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		horse.getAttribute(Attributes.MAX_HEALTH).setBaseValue(mount.health());
		horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Equipment.attributeFor(unit.movement().speed()));
		horse.setHealth(Math.max(LEAST_HEALTH, (float) (soldier.horseHealthPart * mount.health())));
		return level.addFreshEntity(horse) && rider.startRiding(horse, true, false) ? Optional.of(horse) : Optional.empty();
	}

	static LivingEntity struck(LivingEntity target) {
		return target.getVehicle() instanceof SoldierHorse horse && target.getRandom().nextBoolean() ? horse : target;
	}

	void waitFor(SoldierBody rider) {
		owner = Optional.of(rider);
	}

	double healthPart() {
		return isAlive() ? getHealth() / getMaxHealth() : 0;
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isVehicle()) {
			ticksAlone = 0;
			owner = Optional.empty();
			return;
		}
		if (owner.filter(SoldierBody::isAlive).isPresent()) {
			if (distanceTo(owner.get()) > FOLLOW_FROM && getNavigation().isDone()) {
				getNavigation().moveTo(owner.get(), FLIGHT_SPEED);
			}
			return;
		}
		if (ticksAlone == 0) {
			Vec3 away = position().subtract(getLookAngle().multiply(FLIGHT, 0, FLIGHT));
			getNavigation().moveTo(away.x, away.y, away.z, FLIGHT_SPEED);
		}
		if (++ticksAlone >= LEAVES_AFTER) {
			discard();
		}
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		return InteractionResult.PASS;
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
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
