package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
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
		CivServer civ = CivServer.get(player.level().getServer());
		PlayerRef ref = new PlayerRef(player.getUUID());
		int rep = kingdom.reputation.getOrDefault(ref, 0);
		if (rep >= 0) {
			return false;
		}
		long needed = cost(rep, civ.kingdomSettings());
		Inventory inventory = player.getInventory();
		if (countCrowns(inventory) < needed) {
			return false;
		}
		takeCrowns(inventory, needed);
		Standing before = Standing.of(rep, civ.kingdomSettings());
		kingdom.reputation.put(ref, 0);
		kingdom.lastContact.put(ref, civ.state().lastTick / Simulation.DAY_TICKS);
		Standing after = Standing.of(0, civ.kingdomSettings());
		ReputationListeners.notifyStanding(player, kingdom, before, after);
		civ.markDirty();
		return true;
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
