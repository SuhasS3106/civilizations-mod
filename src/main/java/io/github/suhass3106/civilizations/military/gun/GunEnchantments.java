package io.github.suhass3106.civilizations.military.gun;

import com.mojang.serialization.Codec;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.gun.GunPower;
import io.github.suhass3106.civilizations.sim.military.gun.GunPowers;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.LevelBasedValue;

public final class GunEnchantments {
	private static final Map<String, GunPower> BY_KEY = Arrays.stream(GunPower.values())
		.collect(Collectors.toUnmodifiableMap(GunPower::key, Function.identity()));

	private static final Codec<Map<GunPower, LevelBasedValue>> CODEC = Codec.unboundedMap(
		Codec.stringResolver(GunPower::key, BY_KEY::get), LevelBasedValue.CODEC);

	private static final DataComponentType<Map<GunPower, LevelBasedValue>> EFFECT = Registry.register(
		BuiltInRegistries.ENCHANTMENT_EFFECT_COMPONENT_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun"),
		DataComponentType.<Map<GunPower, LevelBasedValue>>builder().persistent(CODEC)
			.networkSynchronized(ByteBufCodecs.fromCodec(CODEC)).build());

	private GunEnchantments() {
	}

	public static void register() {
	}

	public static GunPowers of(ItemStack stack) {
		Map<GunPower, Double> powers = new EnumMap<>(GunPower.class);
		stack.getEnchantments().entrySet().forEach(entry ->
			effects(entry.getKey().value()).forEach((power, value) ->
				powers.merge(power, (double) value.calculate(entry.getIntValue()), Double::sum)));
		return new GunPowers(powers);
	}

	private static Map<GunPower, LevelBasedValue> effects(Enchantment enchantment) {
		Map<GunPower, LevelBasedValue> effects = enchantment.effects().get(EFFECT);
		return effects == null ? Map.of() : effects;
	}
}
