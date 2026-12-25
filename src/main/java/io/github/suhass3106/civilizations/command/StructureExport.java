package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.LevelResource;

public final class StructureExport {
	private static final Pattern NAME = Pattern.compile("[a-z0-9_]+(/[a-z0-9_]+)?");
	private static final String ENTRANCE = "entrance";

	private StructureExport() {
	}

	public static LiteralArgumentBuilder<CommandSourceStack> structure() {
		return Commands.literal("structure").then(Commands.literal("export")
			.then(Commands.argument("from", BlockPosArgument.blockPos())
				.then(Commands.argument("to", BlockPosArgument.blockPos())
					.then(Commands.argument("name", StringArgumentType.greedyString()).executes(StructureExport::run)))));
	}

	private static int run(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		ServerLevel level = source.getLevel();
		String name = StringArgumentType.getString(context, "name");
		BlockPos first = BlockPosArgument.getBlockPos(context, "from");
		BlockPos second = BlockPosArgument.getBlockPos(context, "to");
		if (!NAME.matcher(name).matches()) {
			return fail(source, "civilizations.command.structure_bad_name");
		}
		if (!level.hasChunksAt(BlockPos.min(first, second), BlockPos.max(first, second))) {
			return fail(source, "civilizations.command.structure_not_loaded");
		}
		try {
			Path file = write(level, first, second, name);
			if (!hasEntrance(level, first, second)) {
				source.sendSuccess(() -> Component.translatable("civilizations.command.structure_no_entrance", name), false);
			}
			source.sendSuccess(() -> Component.translatable("civilizations.command.structure_exported", name,
				file.toString()), false);
			return 1;
		} catch (IOException e) {
			return fail(source, "civilizations.command.structure_failed", e.getMessage());
		}
	}

	private static int fail(CommandSourceStack source, String key, Object... words) {
		source.sendFailure(Component.translatable(key, words));
		return 0;
	}

	public static Path file(ServerLevel level, String name) {
		return level.getServer().getWorldPath(LevelResource.GENERATED_DIR).normalize()
			.resolve(CivilizationsMod.MOD_ID).resolve("structure").resolve(name + ".nbt");
	}

	private static Path write(ServerLevel level, BlockPos first, BlockPos second, String name) throws IOException {
		BlockPos low = BlockPos.min(first, second);
		BlockPos high = BlockPos.max(first, second);
		Vec3i size = high.subtract(low).offset(1, 1, 1);
		StructureTemplate template = new StructureTemplate();
		template.fillFromWorld(level, low, size, false, List.of());
		Path file = file(level, name);
		Files.createDirectories(file.getParent());
		NbtIo.writeCompressed(template.save(new CompoundTag()), file);
		return file;
	}

	private static boolean hasEntrance(ServerLevel level, BlockPos first, BlockPos second) {
		return BlockPos.betweenClosedStream(first, second)
			.anyMatch(pos -> level.getBlockEntity(pos) instanceof StructureBlockEntity block
				&& block.getMetaData().equals(ENTRANCE));
	}
}
