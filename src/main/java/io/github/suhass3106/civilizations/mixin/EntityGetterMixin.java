package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.suhass3106.civilizations.military.craft.CraftCollision;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityGetter.class)
public interface EntityGetterMixin {
	@ModifyReturnValue(method = "getEntityCollisions", at = @At("RETURN"))
	private List<VoxelShape> civilizations$addHulls(List<VoxelShape> others, Entity source, AABB area) {
		return (Object) this instanceof Level level ? CraftCollision.with(level, source, area, others) : others;
	}
}
