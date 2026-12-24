package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.Gunsmith;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithOffer;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithOffer.Kind;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithShop;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public final class GunsmithTrades {
	private static final int STACK = 64;

	private record Deal(MerchantOffer offer, LongSupplier stock, Runnable sale) {
	}

	private final Map<GunsmithOffer, Integer> usedToday = new HashMap<>();
	private long usedDay = -1;
	private List<Deal> deals = List.of();
	private MerchantOffers offers = new MerchantOffers();
	private int level = 1;

	public MerchantOffers offers() {
		return offers;
	}

	public int level() {
		return level;
	}

	public void prepare(CivServer civ, Village village, int citizenId, ServerPlayer player) {
		CivWorldState state = civ.state();
		GunsmithShop shop = CivilizationsMod.GUNS.shop();
		SoldierId id = new SoldierId(village.id, citizenId);
		long day = state.lastTick / Simulation.DAY_TICKS;
		if (day != usedDay) {
			usedDay = day;
			usedToday.clear();
		}
		level = Gunsmith.level(state, shop, id);
		List<GunsmithOffer> sold = Gunsmith.offers(state, shop, id);
		List<Deal> prepared = new ArrayList<>();
		if (!sold.isEmpty()) {
			addOrders(prepared, village, player, day);
			addRepairs(prepared, shop, player);
			addMasterwork(prepared, civ, shop, id);
		}
		sold.forEach(offer -> prepared.add(deal(civ, village, shop, id, offer, day)));
		deals = List.copyOf(prepared);
		offers = new MerchantOffers();
		deals.forEach(deal -> offers.add(deal.offer()));
	}

	public void sold(ServerPlayer player, MerchantOffer offer) {
		deals.stream().filter(deal -> deal.offer() == offer).findFirst().ifPresent(deal -> deal.sale().run());
		deals.stream().filter(deal -> deal.stock().getAsLong() <= 0).forEach(deal -> deal.offer().setToOutOfStock());
		player.sendMerchantOffers(player.containerMenu.containerId, offers, level, 0, false, false);
	}

	private Deal deal(CivServer civ, Village village, GunsmithShop shop, SoldierId id, GunsmithOffer offer, long day) {
		ItemStack result = switch (offer.kind()) {
			case GOODS -> GunParts.item(offer.item()).copyWithCount(offer.count());
			case GUN -> GunParts.gun(offer.build());
			case ORDER -> GunOrder.slip(village, day, shop.orderDays(), offer.build());
		};
		LongSupplier stock = () -> offer.kind() == Kind.GUN ? Gunsmith.stock(village, shop, offer)
			: Math.min(Gunsmith.stock(village, shop, offer), offer.uses() - usedToday.getOrDefault(offer, 0));
		return new Deal(forEmeralds(offer.price(), result, stock.getAsLong()), stock, () -> {
			Gunsmith.sell(civ.state(), shop, id, offer);
			usedToday.merge(offer, 1, Integer::sum);
			civ.markDirty();
		});
	}

	private static void addMasterwork(List<Deal> deals, CivServer civ, GunsmithShop shop, SoldierId id) {
		Optional<GunBuild> masterwork = Gunsmith.work(civ.state(), id).masterwork();
		masterwork.ifPresent(build -> deals.add(new Deal(
			forEmeralds(shop.masterwork().price(), GunParts.gun(build), 1),
			() -> Gunsmith.work(civ.state(), id).masterwork().isPresent() ? 1 : 0,
			() -> {
				Gunsmith.sellMasterwork(civ.state(), id);
				civ.markDirty();
			})));
	}

	private static void addOrders(List<Deal> deals, Village village, ServerPlayer player, long day) {
		for (ItemStack slip : player.getInventory().getNonEquipmentItems()) {
			GunOrder order = slip.get(GunOrder.TYPE);
			if (order != null && order.villageId() == village.id) {
				int uses = order.readyDay() <= day ? 1 : 0;
				deals.add(once(new MerchantOffer(exactly(slip), GunParts.gun(order.build()), uses, 0, 0)));
			}
		}
	}

	private static void addRepairs(List<Deal> deals, GunsmithShop shop, ServerPlayer player) {
		for (ItemStack gun : player.getInventory().getNonEquipmentItems()) {
			if (gun.getItem() instanceof GunItem && gun.isDamaged()) {
				ItemStack repaired = gun.copy();
				repaired.setDamageValue(0);
				int price = Math.clamp(Math.ceilDiv(shop.repairPrice() * gun.getDamageValue(), gun.getMaxDamage()), 1, STACK);
				deals.add(once(new MerchantOffer(exactly(gun), Optional.of(new ItemCost(Items.EMERALD, price)), repaired,
					1, 0, 0)));
			}
		}
	}

	private static Deal once(MerchantOffer offer) {
		return new Deal(offer, () -> offer.isOutOfStock() ? 0 : 1, () -> { });
	}

	private static ItemCost exactly(ItemStack stack) {
		DataComponentType<?>[] changed = stack.getComponentsPatch().entrySet().stream()
			.filter(entry -> entry.getValue().isPresent()).map(Map.Entry::getKey).toArray(DataComponentType<?>[]::new);
		return new ItemCost(stack.typeHolder(), 1, DataComponentExactPredicate.someOf(stack.getComponents(), changed));
	}

	private static MerchantOffer forEmeralds(int price, ItemStack result, long stock) {
		Optional<ItemCost> rest = price > STACK
			? Optional.of(new ItemCost(Items.EMERALD, price - STACK)) : Optional.empty();
		return new MerchantOffer(new ItemCost(Items.EMERALD, Math.min(STACK, price)), rest, result, (int) stock, 0, 0);
	}
}
