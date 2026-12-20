package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.block.FlagItem;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRecipe;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRecipe.Kind;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRecipe.Slot;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FlagCrafting {
	private static final int GRID_SIZE = 9;

	private FlagCrafting() {
	}

	public static void offer(AbstractContainerMenu menu, ServerPlayer player, Container grid, ResultContainer result,
			Item flag) {
		CivServer civ = CivServer.get(player.level().getServer());
		Optional<Kingdom> ruled = Kingdoms.ruledBy(civ.state(), new PlayerRef(player.getUUID()));
		if (!FlagRecipe.matches(gridSlots(grid), perSlot(civ.kingdomSettings(), ruled.isPresent()))) {
			return;
		}
		result.setItem(0, FlagItem.stack(flag, ruled.map(k -> k.id).orElse(null)));
		menu.broadcastChanges();
	}

	public static int perSlot(ServerPlayer player) {
		CivServer civ = CivServer.get(player.level().getServer());
		return perSlot(civ.kingdomSettings(), isRuler(civ.state(), player));
	}

	public static void removeFromEach(Container grid, int amount) {
		if (amount <= 0) {
			return;
		}
		for (int i = 0; i < GRID_SIZE; i++) {
			grid.removeItem(i, amount);
		}
	}

	private static boolean isRuler(CivWorldState state, ServerPlayer player) {
		return Kingdoms.ruledBy(state, new PlayerRef(player.getUUID())).isPresent();
	}

	private static int perSlot(KingdomSettings settings, boolean ruler) {
		return ruler ? settings.flagPerSlotKing() : settings.flagPerSlotKingless();
	}

	private static List<Slot> gridSlots(Container grid) {
		List<Slot> slots = new ArrayList<>(GRID_SIZE);
		for (int i = 0; i < GRID_SIZE; i++) {
			slots.add(slot(grid.getItem(i)));
		}
		return slots;
	}

	private static Slot slot(ItemStack stack) {
		if (stack.isEmpty()) {
			return new Slot(Kind.EMPTY, 0);
		}
		return new Slot(kind(stack), stack.getCount());
	}

	private static Kind kind(ItemStack stack) {
		if (stack.is(Items.IRON_INGOT)) {
			return Kind.IRON;
		}
		if (stack.is(Items.GOLD_INGOT)) {
			return Kind.GOLD;
		}
		if (stack.is(Items.BREAD)) {
			return Kind.BREAD;
		}
		if (stack.is(ItemTags.LOGS)) {
			return Kind.LOG;
		}
		return Kind.OTHER;
	}
}
