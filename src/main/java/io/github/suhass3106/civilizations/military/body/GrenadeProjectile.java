package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.craft.StoneProjectile;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class GrenadeProjectile extends StoneProjectile {
	public GrenadeProjectile(EntityType<? extends GrenadeProjectile> type, Level level) {
		super(type, level);
	}

	public static void launch(ServerLevel level, LivingEntity thrower, Vec3 target, Blast blast) {
		new GrenadeProjectile(CivEntities.GRENADE, level).fly(level, thrower.getEyePosition(), target, blast, thrower);
	}

	@Override
	protected Item getDefaultItem() {
		return Items.FIRE_CHARGE;
	}
}
