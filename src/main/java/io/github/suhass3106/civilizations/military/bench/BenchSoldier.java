package io.github.suhass3106.civilizations.military.bench;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.bench.TickSections.Section;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class BenchSoldier extends SoldierBody implements BenchFighter {
	private static final double WALK_SPEED = 0.2;
	private static final double ARROW_SPREAD = 6.0;

	private final TickSections sections;
	private final AttackLog log;

	BenchSoldier(ServerLevel level, BenchPlace place, TickSections sections, AttackLog log) {
		super(CivEntities.SOLDIER, level);
		this.sections = sections;
		this.log = log;
		BenchEquipment.equip(this, place);
	}

	@Override
	public void tick() {
		sections.time(Section.MOVEMENT, super::tick);
	}

	@Override
	protected SoldierArrow newArrow(ServerLevel level, ItemStack ammunition) {
		return new BenchArrow(level, this, ammunition, sections, log);
	}

	@Override
	public LivingEntity body() {
		return this;
	}

	@Override
	public void goTo(Vec3 place) {
		walkTo(place, WALK_SPEED);
	}

	@Override
	public void guard(boolean raised) {
		raiseShield(raised);
	}

	@Override
	public void shootAt(ServerLevel level, LivingEntity target) {
		shoot(level, target, ARROW_SPREAD);
	}

	@Override
	public void strike(ServerLevel level, LivingEntity target) {
		log.attack("SWORD", distanceTo(target), target, () -> hit(level, target));
	}

	@Override
	public void leave() {
		discard();
	}
}
