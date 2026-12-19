package io.github.suhass3106.civilizations.village;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.debug.DebugActions;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Crowning;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class CrowningFlow {
	public static final Identifier CROWNED_ADVANCEMENT =
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "crowned");

	private CrowningFlow() {
	}

	public static Either<String, String> crown(ServerPlayer player, Village village, boolean skipEligibility) {
		CivServer civ = CivServer.get(player.level().getServer());
		PlayerRef ruler = new PlayerRef(player.getUUID());
		Optional<Kingdom> kingdom = Kingdoms.of(civ.state(), village.id);
		if (kingdom.isEmpty()) {
			return Either.left(village.name + " has no kingdom");
		}
		try {
			if (skipEligibility) {
				DebugActions.crown(civ.state(), village, ruler, civ.config());
			} else {
				Crowning.crown(civ.state(), kingdom.get(), ruler, civ.config());
			}
		} catch (IllegalStateException refused) {
			return Either.left(refused.getMessage());
		}
		civ.markDirty();
		playFanfare(player);
		awardCrowned(player);
		return Either.right("crowned ruler of " + kingdom.get().name);
	}

	private static void awardCrowned(ServerPlayer player) {
		AdvancementHolder crowned = player.level().getServer().getAdvancements().get(CROWNED_ADVANCEMENT);
		if (crowned != null) {
			player.getAdvancements().award(crowned, "crowned");
		}
	}

	private static void playFanfare(ServerPlayer player) {
		player.connection.send(new ClientboundSoundPacket(Holder.direct(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE),
			SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), 1.0F, 1.0F, player.getRandom().nextLong()));
	}
}
