package io.github.suhass3106.civilizations.military.gun;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.persist.AttachmentCodecs;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunPlan;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats.Handling;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.level.block.Block;

public final class GunParts {
	private static final List<String> SHOWN_SLOTS = List.of("barrel", "sight", "stock", "extra_1");
	private static final int DARK_OAK = 0xFF583F2A;
	private static final int IRON = 0xFFFFFFFF;
	private static final int COPPER = 0xFFD8825C;
	private static final int OPAQUE = 0xFF000000;
	private static final String COPPER_METAL = CivilizationsMod.MOD_ID + ":copper";

	public record Feel(int aimTicks, float view, boolean scope) {
		public static final Feel USUAL = new Feel(Handling.USUAL.aimTicks(), (float) Handling.USUAL.aimedView(),
			Handling.USUAL.scope());

		private static final Codec<Feel> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("aim_ticks").forGetter(Feel::aimTicks),
			Codec.FLOAT.fieldOf("view").forGetter(Feel::view),
			Codec.BOOL.optionalFieldOf("scope", Handling.USUAL.scope()).forGetter(Feel::scope)
		).apply(i, Feel::new));
	}

	public static final DataComponentType<GunBuild> BUILD = register("gun_build", AttachmentCodecs.BUILD);
	public static final DataComponentType<Feel> FEEL = register("gun_feel", Feel.CODEC);
	public static final DataComponentType<String> METAL = register("barrel_metal", Codec.STRING);
	public static final DataComponentType<String> WOOD = register("stock_wood", Codec.STRING);

	private GunParts() {
	}

	static <T> DataComponentType<T> register(String name, Codec<T> codec) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name),
			DataComponentType.<T>builder().persistent(codec).networkSynchronized(ByteBufCodecs.fromCodec(codec)).build());
	}

	public static void register() {
		GunOrder.register();
	}

	public static Feel feel(ItemStack stack) {
		return stack.getOrDefault(FEEL, Feel.USUAL);
	}

	public static Optional<GunBuild> build(ItemStack stack) {
		return stack.getItem() instanceof GunItem gun
			? Optional.of(stack.getOrDefault(BUILD, GunBuild.plain(gun.weaponId()))) : Optional.empty();
	}

	public static Optional<GunStats> stats(GunBuild build) {
		return CivilizationsMod.MILITARY.gun(build.weaponId())
			.map(base -> build.stats(base, CivilizationsMod.GUNS::attachment));
	}

	public static boolean fits(ItemStack stack, String part) {
		if (stack.isEmpty()) {
			return false;
		}
		return part.startsWith("#")
			? stack.is(TagKey.create(Registries.ITEM, Identifier.parse(part.substring(1)))) : id(stack.getItem()).equals(part);
	}

	public static Optional<GunBuild> assemble(GunPlan plan, List<ItemStack> parts) {
		for (int i = 0; i < plan.parts().size(); i++) {
			if (!fits(parts.get(i), plan.parts().get(i))) {
				return Optional.empty();
			}
		}
		List<String> metals = parts.stream().filter(part -> part.is(CivItems.GUN_BARREL))
			.map(part -> part.getOrDefault(METAL, "")).distinct().toList();
		if (metals.size() > 1) {
			return Optional.empty();
		}
		String wood = parts.stream().map(GunParts::woodOf).filter(id -> !id.isEmpty()).findFirst().orElse("");
		return Optional.of(GunBuild.of(plan.weaponId(), metals.isEmpty() ? "" : metals.getFirst(), wood));
	}

	private static String woodOf(ItemStack part) {
		return part.is(ItemTags.PLANKS) ? id(part.getItem()) : part.getOrDefault(WOOD, "");
	}

	public static ItemStack item(String id) {
		Identifier key = Identifier.tryParse(id);
		return key == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(key));
	}

	public static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	public static ItemStack gun(GunBuild build) {
		ItemStack stack = item(build.weaponId());
		write(stack, build);
		return stack;
	}

	public static void write(ItemStack stack, GunBuild build) {
		GunBuild before = stack.set(BUILD, build);
		if (!build.name().equals(before == null ? "" : before.name())) {
			writeName(stack, build);
		}
		if (!build.maker().isEmpty()) {
			stack.set(DataComponents.LORE,
				new ItemLore(List.of(Component.translatable("civilizations.gunsmith.made_by", build.maker()))));
		}
		stats(build).map(GunStats::handling).ifPresent(handling -> {
			stack.set(FEEL, new Feel(handling.aimTicks(), (float) handling.aimedView(), handling.scope()));
			stack.set(DataComponents.USE_EFFECTS, new UseEffects(false, true, (float) handling.aimedWalk()));
		});
		stack.set(DataComponents.CUSTOM_MODEL_DATA, look(build));
	}

	private static void writeName(ItemStack stack, GunBuild build) {
		if (build.name().isEmpty()) {
			stack.remove(DataComponents.CUSTOM_NAME);
		} else {
			stack.set(DataComponents.CUSTOM_NAME, Component.literal(build.name()));
		}
	}

	private static CustomModelData look(GunBuild build) {
		List<String> shown = SHOWN_SLOTS.stream().map(slot -> build.attachments().getOrDefault(slot, "")).toList();
		return new CustomModelData(List.of(), List.of(), shown, List.of(stockColour(build), metalColour(build)));
	}

	private static int stockColour(GunBuild build) {
		if (build.stockColour() != GunBuild.NO_COLOUR) {
			return OPAQUE | build.stockColour();
		}
		Block wood = Block.byItem(item(build.stockWood()).getItem());
		return build.stockWood().isEmpty() ? DARK_OAK : overPaleWood(wood.defaultMapColor().col);
	}

	private static int overPaleWood(int colour) {
		return ARGB.color(brighter(ARGB.red(colour), 192), brighter(ARGB.green(colour), 175),
			brighter(ARGB.blue(colour), 121));
	}

	private static int brighter(int wanted, int texture) {
		return Math.min(255, wanted * 255 / texture);
	}

	private static int metalColour(GunBuild build) {
		return build.barrelMetal().equals(COPPER_METAL) ? COPPER : IRON;
	}
}
