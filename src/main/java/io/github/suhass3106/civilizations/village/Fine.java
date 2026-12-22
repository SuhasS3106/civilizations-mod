package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Treasury;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class Fine {
	private Fine() {
	}

	public static long cost(int reputation, KingdomSettings settings) {
		return reputation >= 0 ? 0 : (long) -reputation * settings.finePerPoint();
	}

	public static boolean pay(ServerPlayer player, Kingdom kingdom) {
		return pay(player, kingdom, new Treasury());
	}

	public static boolean pay(ServerPlayer player, Kingdom kingdom, Treasury treasury) {
		CivServer civ = CivServer.get(player.level().getServer());
		PlayerRef ref = new PlayerRef(player.getUUID());
		int rep = kingdom.reputation.getOrDefault(ref, 0);
		if (rep >= 0) {
			return false;
		}
		long needed = cost(rep, civ.kingdomSettings());
		Inventory inventory = player.getInventory();
		if (treasury.balance() < needed - countCrowns(inventory)) {
			return false;
		}
		takeCrowns(inventory, needed - treasury.withdrawUpTo(needed));
		Standing before = Standing.of(rep, civ.kingdomSettings());
		kingdom.reputation.put(ref, 0);
		kingdom.lastContact.put(ref, civ.state().lastTick / Simulation.DAY_TICKS);
		Standing after = Standing.of(0, civ.kingdomSettings());
		ReputationListeners.notifyStanding(player, kingdom, before, after);
		clearAggro(civ, kingdom, player);
		civ.markDirty();
		return true;
	}

	private static void clearAggro(CivServer civ, Kingdom kingdom, ServerPlayer player) {
		for (int villageId : kingdom.villageIds) {
			Villages.byId(civ.state(), villageId).ifPresent(village -> {
				for (Citizen c : village.citizens) {
					civ.bodies().body(villageId, c.id).ifPresent(body -> stopIfTargeting(body, player));
				}
			});
		}
	}

	private static void stopIfTargeting(CitizenEntity body, ServerPlayer player) {
		if (body.getTarget() == player) {
			body.setTarget(null);
			body.getNavigation().stop();
		}
	}

	private static long countCrowns(Inventory inventory) {
		long total = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(CivItems.CROWN)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static void takeCrowns(Inventory inventory, long amount) {
		long remaining = amount;
		for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(CivItems.CROWN)) {
				int taken = (int) Math.min(remaining, stack.getCount());
				stack.shrink(taken);
				remaining -= taken;
			}
		}
	}
}
