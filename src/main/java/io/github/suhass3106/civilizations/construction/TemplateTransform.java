package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public final class TemplateTransform {
	private TemplateTransform() {
	}

	public static Rotation rotation(int quarterTurns) {
		return Rotation.values()[Math.floorMod(quarterTurns, 4)];
	}

	public static BlockPos rotate(BlockPos relative, int rotation) {
		return relative.rotate(rotation(rotation));
	}

	public static BlockState rotate(BlockState state, int rotation) {
		return state.rotate(rotation(rotation));
	}

	public static Set<Pos> footprint(Vec3i size, int rotation) {
		Set<Pos> columns = new HashSet<>();
		for (int x = 0; x < size.getX(); x++) {
			for (int z = 0; z < size.getZ(); z++) {
				BlockPos rotated = rotate(new BlockPos(x, 0, z), rotation);
				columns.add(new Pos(rotated.getX(), 0, rotated.getZ()));
			}
		}
		return columns;
	}
}
