package io.github.suhass3106.civilizations.citizen;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.slf4j.Logger;

public record TradeData(String profession, int level, int xp, MerchantOffers offers) {
	private static final Logger LOGGER = LogUtils.getLogger();

	public static TradeData of(Villager villager) {
		String profession = villager.getVillagerData().profession().unwrapKey()
			.map(key -> key.identifier().toString())
			.orElse(CitizenLooks.NONE);
		return new TradeData(profession, villager.getVillagerData().level(), villager.getVillagerXp(),
			villager.getOffers());
	}

	public String encode(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putString("profession", profession);
		tag.putInt("level", level);
		tag.putInt("xp", xp);
		Tag encoded = MerchantOffers.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), offers)
			.getOrThrow();
		tag.put("offers", encoded);
		return tag.toString();
	}

	public static Optional<TradeData> decode(String snbt, HolderLookup.Provider registries) {
		try {
			CompoundTag tag = TagParser.parseCompoundFully(snbt);
			DataResult<MerchantOffers> offers = MerchantOffers.CODEC.parse(
				registries.createSerializationContext(NbtOps.INSTANCE), tag.get("offers"));
			return Optional.of(new TradeData(tag.getStringOr("profession", CitizenLooks.NONE),
				tag.getIntOr("level", 1), tag.getIntOr("xp", 0), offers.getOrThrow()));
		} catch (Exception e) {
			LOGGER.warn("Cannot read citizen trade data: {}", e.getMessage());
			return Optional.empty();
		}
	}
}
