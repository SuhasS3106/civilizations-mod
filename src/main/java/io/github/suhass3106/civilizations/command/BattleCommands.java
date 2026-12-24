package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.military.battle.HitRecorder;
import io.github.suhass3106.civilizations.military.bench.AttackLog;
import io.github.suhass3106.civilizations.military.bench.BenchScript;
import io.github.suhass3106.civilizations.military.bench.TickSections;
import io.github.suhass3106.civilizations.network.BattleBenchPayload;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class BattleCommands {
	private static final int SMALLEST = 2;
	private static final int LARGEST = 300;
	private static final String LOG_FOLDER = "battle-logs";

	private static Battle running;

	private record Battle(ServerLevel level, BlockPos centre, BenchScript script) {
		void tick() {
			if (level.isPositionEntityTicking(centre)) {
				script.tick();
			}
		}
	}

	private BattleCommands() {
	}

	public static void register() {
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			if (running != null) {
				running.tick();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> running = null);
	}

	static LiteralArgumentBuilder<CommandSourceStack> battle() {
		return Commands.literal("battle")
			.then(Commands.literal("stop").executes(BattleCommands::stop))
			.then(Commands.literal("record").executes(BattleCommands::record))
			.then(Commands.argument("size", IntegerArgumentType.integer(SMALLEST, LARGEST))
				.executes(BattleCommands::field)
				.then(Commands.literal("town").executes(BattleCommands::town)));
	}

	private static int record(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		HitRecorder recorder = CivServer.get(source.getServer()).hitRecorder();
		if (!recorder.isRecording()) {
			recorder.start();
			source.sendSuccess(() -> Component.translatable("civilizations.command.recording_started"), false);
			return 1;
		}
		AttackLog log = recorder.stop().orElseThrow();
		Path file = source.getServer().getServerDirectory().resolve(LOG_FOLDER)
			.resolve(source.getLevel().getGameTime() + ".csv");
		try {
			log.write(file);
		} catch (IOException e) {
			source.sendFailure(Component.translatable("civilizations.command.recording_failed", e.getMessage()));
			return 0;
		}
		source.sendSuccess(() -> Component.translatable("civilizations.command.recording_written", log.size(),
			file.toString()), false);
		return 1;
	}

	private static int field(CommandContext<CommandSourceStack> context) {
		return start(context, BlockPos.containing(context.getSource().getPosition()));
	}

	private static int town(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		Optional<Village> village = Villages.nearest(CivServer.get(source.getServer()).state(),
			Positions.toPos(BlockPos.containing(source.getPosition())));
		if (village.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.command.no_village_nearby"));
			return 0;
		}
		return start(context, Positions.toBlockPos(village.get().centre));
	}

	private static int start(CommandContext<CommandSourceStack> context, BlockPos centre) {
		CommandSourceStack source = context.getSource();
		ServerLevel level = source.getLevel();
		if (!level.isPositionEntityTicking(centre)) {
			source.sendFailure(Component.translatable("civilizations.command.battle_too_far"));
			return 0;
		}
		end();
		BenchScript script = new BenchScript(level, Vec3.atBottomCenterOf(centre),
			IntegerArgumentType.getInteger(context, "size"), BenchScript.Scene.BODIES,
			new TickSections(System::nanoTime), new AttackLog());
		script.start();
		running = new Battle(level, centre, script);
		tell(level, new BattleBenchPayload(script.size()));
		source.sendSuccess(() -> Component.translatable("civilizations.command.battle_started", script.size()), false);
		return script.size();
	}

	private static int stop(CommandContext<CommandSourceStack> context) {
		if (running == null) {
			context.getSource().sendFailure(Component.translatable("civilizations.command.battle_none"));
			return 0;
		}
		end();
		context.getSource().sendSuccess(() -> Component.translatable("civilizations.command.battle_stopped"), false);
		return 1;
	}

	private static void end() {
		if (running != null) {
			running.script().stop();
			tell(running.level(), BattleBenchPayload.STOP);
			running = null;
		}
	}

	private static void tell(ServerLevel level, BattleBenchPayload payload) {
		for (ServerPlayer player : level.players()) {
			if (ServerPlayNetworking.canSend(player, BattleBenchPayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
