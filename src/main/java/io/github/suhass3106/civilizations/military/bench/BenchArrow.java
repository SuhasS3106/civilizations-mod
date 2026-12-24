package io.github.suhass3106.civilizations.military.bench;

import io.github.suhass3106.civilizations.military.bench.TickSections.Section;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

final class BenchArrow extends SoldierArrow {
	private static final String WEAPON = "BOW";

	private final TickSections sections;
	private final AttackLog log;
	private final Vec3 start;
	private boolean recorded;

	BenchArrow(ServerLevel level, LivingEntity shooter, ItemStack ammunition, TickSections sections, AttackLog log) {
		super(level, shooter, ammunition, shooter.getMainHandItem());
		this.sections = sections;
		this.log = log;
		start = position();
	}

	@Override
	public void tick() {
		sections.time(Section.ARROWS, super::tick);
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (!recorded && result.getEntity() instanceof LivingEntity target) {
			recorded = true;
			log.attack(WEAPON, start.distanceTo(position()), target, () -> super.onHitEntity(result));
		} else {
			super.onHitEntity(result);
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		super.onHitBlock(result);
		if (!recorded) {
			recorded = true;
			log.miss(level().getGameTime(), WEAPON, start.distanceTo(position()));
		}
	}
}
