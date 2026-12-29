package io.github.suhass3106.civilizations.village;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.construction.TownBell;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationConfirm;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationOffer;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationResult;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class Coronation {
	public static final double CONFIRM_DISTANCE = 16;
	private static final PayloadGuard GUARD = new PayloadGuard();

	private Coronation() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(CoronationConfirm.TYPE, (confirm, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				CivServer.get(context.server()).viewSync().send(context.player(), confirm(context.player(), confirm));
			}
		});
	}

	public static boolean offer(ServerPlayer player, BlockPos bell) {
		if (player.level().dimension() != Level.OVERWORLD) {
			return false;
		}
		CivServer civ = CivServer.get(player.level().getServer());
		Optional<Village> village = civ.state().villages.stream()
			.filter(v -> TownBell.at(player.level(), v).equals(Positions.toPos(bell)))
			.findFirst();
		if (village.isEmpty() || !canCrown(civ, player, village.get())) {
			return false;
		}
		Optional<Kingdom> kingdom = Kingdoms.of(civ.state(), village.get().id);
		if (kingdom.isEmpty()) {
			return false;
		}
		int settlements = kingdom.get().villageIds.size();
		int citizens = kingdom.get().villageIds.stream()
			.map(id -> Villages.byId(civ.state(), id))
			.flatMap(Optional::stream)
			.mapToInt(v -> (int) v.citizens.stream().filter(c -> !c.dead).count())
			.sum();
		civ.viewSync().send(player, new CoronationOffer(village.get().id, kingdom.get().name, settlements, citizens,
			civ.config().coronationGrant()));
		return true;
	}

	public static CoronationResult confirm(ServerPlayer player, CoronationConfirm confirm) {
		CivServer civ = CivServer.get(player.level().getServer());
		Optional<Village> found = Villages.byId(civ.state(), confirm.villageId());
		if (found.isEmpty()) {
			return new CoronationResult(false, "civilizations.message.no_such_village");
		}
		Village village = found.get();
		if (player.level().dimension() != Level.OVERWORLD
				|| player.distanceToSqr(village.centre.x(), village.centre.y(), village.centre.z())
					> CONFIRM_DISTANCE * CONFIRM_DISTANCE) {
			return new CoronationResult(false, "civilizations.message.too_far");
		}
		if (!canCrown(civ, player, village)) {
			return new CoronationResult(false, "civilizations.message.cannot_crown");
		}
		Either<String, String> result = CrowningFlow.crown(player, village, false);
		return result.map(message -> new CoronationResult(false, message), message -> new CoronationResult(true, message));
	}

	private static boolean canCrown(CivServer civ, ServerPlayer player, Village village) {
		PlayerRef ref = new PlayerRef(player.getUUID());
		return Kingdoms.of(civ.state(), village.id)
			.filter(k -> !k.playerRuled() && Reputation.eligible(k, ref, civ.config()))
			.isPresent()
			&& Kingdoms.ruledBy(civ.state(), ref).isEmpty();
	}
}
