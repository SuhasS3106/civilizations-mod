package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.world.Background;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.worldgen.LandTags;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class WorldPlanCommands {
	private static final int BESIDE_THE_BELL = 2;

	private WorldPlanCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> world() {
		return Commands.literal("world")
			.then(Commands.literal("here").executes(context -> answer(context.getSource(),
				here(context.getSource().getLevel(), BlockPos.containing(context.getSource().getPosition())))))
			.then(Commands.literal("locate")
				.then(locate("capital", true))
				.then(locate("village", false)));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> locate(String name, boolean capital) {
		return Commands.literal(name)
			.executes(context -> locateAsync(context.getSource(), capital, null))
			.then(Commands.argument("biome", IdentifierArgument.id())
				.suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
					context.getSource().getLevel().registryAccess().lookupOrThrow(Registries.BIOME)
						.get(LandTags.FARMLAND)
						.map(holders -> holders.stream().map(Holder::unwrapKey).flatMap(Optional::stream)
							.map(key -> key.identifier()))
						.orElseGet(java.util.stream.Stream::empty),
					builder))
				.executes(context -> locateAsync(context.getSource(), capital,
					IdentifierArgument.getId(context, "biome").toString())));
	}

	private static int locateAsync(CommandSourceStack source, boolean capital, String biome) {
		ServerLevel level = source.getLevel();
		BlockPos from = BlockPos.containing(source.getPosition());
		MinecraftServer server = level.getServer();
		CivServer civ = CivServer.get(server);
		try {
			civ.planningExecutor().execute(() -> {
				Optional<Component> found = locate(level, from, capital, biome);
				Background.answer("The search for a place", server, () -> answer(source, found));
			});
			return 1;
		} catch (RejectedExecutionException stopped) {
			return answer(source, locate(level, from, capital, biome));
		}
	}

	public static Optional<Component> here(ServerLevel level, BlockPos from) {
		return WorldPlan.of(level).map(world -> Component.translatable("civilizations.command.world_here",
			Math.floorDiv(from.getX(), SettlementSites.CELL), Math.floorDiv(from.getZ(), SettlementSites.CELL),
			world.sampler().land(from.getX(), from.getZ()).name().toLowerCase(Locale.ROOT),
			world.sites().nearest(from.getX(), from.getZ(), WorldPlan.SEARCH_CELLS, site -> true)
				.map(site -> describe(site, from))
				.orElseGet(() -> Component.translatable("civilizations.command.world_nothing_near"))));
	}

	public static Optional<Component> locate(ServerLevel level, BlockPos from, boolean capital) {
		return locate(level, from, capital, null);
	}

	public static Optional<Component> locate(ServerLevel level, BlockPos from, boolean capital, String biome) {
		return WorldPlan.of(level).flatMap(world -> world.sites()
			.nearest(from.getX(), from.getZ(), WorldPlan.SEARCH_CELLS,
				site -> site.capital() == capital && (biome == null || site.biome().equals(biome))))
			.map(site -> describe(site, from));
	}

	public static BlockPos locatePos(SettlementSite site) {
		return new BlockPos(site.x() + BESIDE_THE_BELL, site.surfaceY() + 1, site.z());
	}

	private static Component describe(SettlementSite site, BlockPos from) {
		BlockPos pos = locatePos(site);
		Component link = ComponentUtils.wrapInSquareBrackets(
				Component.translatable("chat.coordinates", pos.getX(), pos.getY(), pos.getZ()))
			.withStyle(style -> style.withColor(ChatFormatting.GREEN)
				.withClickEvent(new ClickEvent.SuggestCommand("/tp @s " + pos.getX() + " " + pos.getY() + " " + pos.getZ()))
				.withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.coordinates.tooltip"))));
		return Component.translatable(site.capital()
			? "civilizations.command.world_capital" : "civilizations.command.world_village", link,
			Math.round(Math.hypot(site.x() - from.getX(), site.z() - from.getZ())));
	}

	private static int answer(CommandSourceStack source, Optional<Component> found) {
		if (found.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.command.world_nothing_near"));
			return 0;
		}
		source.sendSuccess(found::get, false);
		return 1;
	}
}
