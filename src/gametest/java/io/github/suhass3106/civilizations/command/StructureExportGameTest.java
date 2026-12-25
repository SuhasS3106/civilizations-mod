package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class StructureExportGameTest {
	private static final int LONG = 55;

	private static int export(GameTestHelper context, BlockPos from, BlockPos to, String name)
			throws CommandSyntaxException {
		String command = "civ structure export " + from.getX() + " " + from.getY() + " " + from.getZ() + " " + to.getX()
			+ " " + to.getY() + " " + to.getZ() + " " + name;
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command,
			context.getLevel().getServer().createCommandSourceStack().withLevel(context.getLevel()).withSuppressedOutput()
				.withPermission(LevelBasedPermissionSet.GAMEMASTER));
	}

	@GameTest
	public void exportedStructureLoadsAgain(GameTestHelper context) throws CommandSyntaxException, IOException {
		BlockPos from = context.absolutePos(new BlockPos(1, 1, 1));
		BlockPos to = from.offset(2, 1, 2);
		context.getLevel().setBlockAndUpdate(from, Blocks.GOLD_BLOCK.defaultBlockState());
		context.getLevel().setBlockAndUpdate(to, Blocks.DIAMOND_BLOCK.defaultBlockState());
		context.assertValueEqual(export(context, to, from, "export_test/level_1"), 1, "result");
		Path file = StructureExport.file(context.getLevel(), "export_test/level_1");
		CompoundTag saved = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
		Files.delete(file);
		StructureTemplate template = new StructureTemplate();
		template.load(context.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK), saved);
		context.assertValueEqual(template.getSize(), new Vec3i(3, 2, 3), "size");
		context.assertValueEqual(template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.GOLD_BLOCK)
			.getFirst().pos(), BlockPos.ZERO, "gold");
		context.assertValueEqual(template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.DIAMOND_BLOCK)
			.getFirst().pos(), new BlockPos(2, 1, 2), "diamond");
		context.succeed();
	}

	@GameTest
	public void structureAbove48BlocksIsWritten(GameTestHelper context) throws CommandSyntaxException, IOException {
		BlockPos from = context.absolutePos(new BlockPos(1, 1, 1));
		context.assertValueEqual(export(context, from, from.above(LONG), "export_tall"), 1, "result");
		Path file = StructureExport.file(context.getLevel(), "export_tall");
		CompoundTag saved = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
		Files.delete(file);
		context.assertValueEqual(saved.getListOrEmpty("size").getIntOr(1, 0), LONG + 1, "height");
		context.succeed();
	}

	@GameTest
	public void nameWithAPathIsRefused(GameTestHelper context) throws CommandSyntaxException {
		BlockPos from = context.absolutePos(BlockPos.ZERO);
		context.assertValueEqual(export(context, from, from, "../../escape"), 0, "result");
		context.succeed();
	}

	@GameTest
	public void notLoadedChunkIsRefused(GameTestHelper context) throws CommandSyntaxException {
		BlockPos from = context.absolutePos(BlockPos.ZERO);
		context.assertValueEqual(export(context, from, from.offset(9000, 0, 0), "export_far"), 0, "result");
		context.succeed();
	}
}
