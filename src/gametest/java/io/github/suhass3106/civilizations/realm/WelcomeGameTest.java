package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.Welcome;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class WelcomeGameTest {
	private static final int KINGDOM_ID = 9450;

	private static CompoundTag save(GameTestHelper context, ServerPlayer player) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
			context.getLevel().registryAccess());
		player.saveWithoutId(output);
		return output.buildResult();
	}

	private static ServerPlayer load(GameTestHelper context, CompoundTag saved) {
		ServerPlayer player = MockPlayers.make(context);
		player.load(TagValueInput.create(ProblemReporter.DISCARDING, context.getLevel().registryAccess(), saved));
		return player;
	}

	private static MinecraftServer server(GameTestHelper context) {
		return context.getLevel().getServer();
	}

	@GameTest(setupTicks = 0)
	public void aNewPlayerGetsTheWelcomeOnce(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		try {
			context.assertValueEqual(Welcomes.next(player), Optional.of(new Welcome(false)),
				"welcome in a world without settlements");
			context.assertValueEqual(Welcomes.next(player), Optional.<Welcome>empty(), "welcome at the next login");
		} finally {
			MockPlayers.leave(server(context), player);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theWelcomeStaysSeenAfterSaveAndLoad(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		ServerPlayer loaded = null;
		try {
			Welcomes.next(player);
			loaded = load(context, save(context, player));
			context.assertValueEqual(Welcomes.next(loaded), Optional.<Welcome>empty(), "welcome after the load");
		} finally {
			MockPlayers.leave(server(context), player);
			if (loaded != null) {
				MockPlayers.leave(server(context), loaded);
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aPlayerOfAnOldSaveKeepsTheSeenHints(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		ServerPlayer loaded = null;
		try {
			HintsSeen.add(player, "open_screen");
			loaded = load(context, save(context, player));
			context.assertTrue(Welcomes.next(loaded).isPresent(), "an old save has no welcome yet");
			context.assertValueEqual(HintsSeen.of(loaded), Set.of("open_screen", Welcomes.SEEN_ID), "seen hints");
		} finally {
			MockPlayers.leave(server(context), player);
			if (loaded != null) {
				MockPlayers.leave(server(context), loaded);
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aRulerNeedsNoWelcome(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		CivWorldState state = CivServer.get(server(context)).state();
		Kingdom kingdom = new Kingdom(KINGDOM_ID);
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		state.kingdoms.add(kingdom);
		try {
			context.assertValueEqual(Welcomes.next(player), Optional.<Welcome>empty(), "welcome of a ruler");
			state.kingdoms.remove(kingdom);
			context.assertValueEqual(Welcomes.next(player), Optional.<Welcome>empty(), "welcome after the crown is lost");
		} finally {
			state.kingdoms.removeIf(k -> k.id == KINGDOM_ID);
			MockPlayers.leave(server(context), player);
		}
		context.succeed();
	}
}
