package io.github.suhass3106.civilizations.village;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationConfirm;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationOffer;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationResult;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class Coronation {
	public static final double CONFIRM_DISTANCE = 16;

	private Coronation() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(CoronationConfirm.TYPE, (confirm, context) ->
			CivServer.get(context.server()).viewSync().send(context.player(), confirm(context.player(), confirm)));
	}

	public static boolean offer(ServerPlayer player, BlockPos bell) {
		ServerLevel level = player.level().getServer().overworld();
		CivServer civ = CivServer.get(level.getServer());
		Optional<Village> village = civ.state().villages.stream()
			.filter(v -> v.status == Village.Status.UNCLAIMED
				&& v.centre.equals(new Pos(bell.getX(), bell.getY(), bell.getZ())))
			.findFirst();
		if (village.isEmpty() || !canCrown(civ, player, village.get())) {
			return false;
		}
		int villagers = VillagerConversion.prepare(level, village.get(), civ.config(), civ.discoveryRadius()).size();
		civ.viewSync().send(player, new CoronationOffer(village.get().id, village.get().name, villagers,
			civ.config().coronationGrant()));
		return true;
	}

	public static CoronationResult confirm(ServerPlayer player, CoronationConfirm confirm) {
		ServerLevel level = player.level().getServer().overworld();
		CivServer civ = CivServer.get(level.getServer());
		Optional<Village> found = Villages.byId(civ.state(), confirm.villageId())
			.filter(v -> v.status == Village.Status.UNCLAIMED);
		if (found.isEmpty()) {
			return new CoronationResult(false, "civilizations.message.no_such_village");
		}
		Village village = found.get();
		if (player.distanceToSqr(village.centre.x(), village.centre.y(), village.centre.z())
				> CONFIRM_DISTANCE * CONFIRM_DISTANCE) {
			return new CoronationResult(false, "civilizations.message.too_far");
		}
		if (!canCrown(civ, player, village)) {
			return new CoronationResult(false, "civilizations.message.cannot_crown");
		}
		Either<String, String> result = CrowningFlow.crown(level, player, village, false);
		return result.map(message -> new CoronationResult(false, message), message -> new CoronationResult(true, message));
	}

	private static boolean canCrown(CivServer civ, ServerPlayer player, Village village) {
		PlayerRef ref = new PlayerRef(player.getUUID());
		return Villages.ruledBy(civ.state(), ref).isEmpty() && Reputation.eligible(village, ref, civ.config());
	}
}
