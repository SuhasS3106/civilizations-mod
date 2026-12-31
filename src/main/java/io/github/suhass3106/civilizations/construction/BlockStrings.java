package io.github.suhass3106.civilizations.construction;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockStrings {
	public static final String AIR = "minecraft:air";

	private static final Map<String, Optional<BlockState>> PARSED = new ConcurrentHashMap<>();

	private BlockStrings() {
	}

	public static String of(BlockState state) {
		return state.isAir() ? AIR : BlockStateParser.serialize(state);
	}

	public static BlockState known(String block) {
		return parse(block).orElseThrow(() -> new IllegalStateException("unknown block " + block));
	}

	public static Optional<BlockState> parse(String block) {
		return PARSED.computeIfAbsent(block, BlockStrings::read);
	}

	private static Optional<BlockState> read(String block) {
		try {
			return Optional.of(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, block, false).blockState());
		} catch (CommandSyntaxException e) {
			return Optional.empty();
		}
	}
}
