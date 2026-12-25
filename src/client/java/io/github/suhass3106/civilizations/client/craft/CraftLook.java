package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.generated.CatapultAnimations;
import io.github.suhass3106.civilizations.generated.CatapultModel;
import io.github.suhass3106.civilizations.generated.RamAnimations;
import io.github.suhass3106.civilizations.generated.RamModel;
import io.github.suhass3106.civilizations.generated.SupplyWagonAnimations;
import io.github.suhass3106.civilizations.generated.SupplyWagonModel;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

public record CraftLook(String name, Supplier<LayerDefinition> body, AnimationDefinition idle, AnimationDefinition walk,
		AnimationDefinition run, Optional<AnimationDefinition> attack) {
	static final List<CraftLook> ALL = List.of(
		new CraftLook("ram", RamModel::createBodyLayer, RamAnimations.IDLE, RamAnimations.WALK, RamAnimations.RUN,
			Optional.of(RamAnimations.ATTACK)),
		new CraftLook("catapult", CatapultModel::createBodyLayer, CatapultAnimations.IDLE, CatapultAnimations.WALK,
			CatapultAnimations.RUN, Optional.of(CatapultAnimations.ATTACK)),
		new CraftLook("supply_wagon", SupplyWagonModel::createBodyLayer, SupplyWagonAnimations.IDLE,
			SupplyWagonAnimations.WALK, SupplyWagonAnimations.RUN, Optional.empty()));

	public static void register() {
		ALL.forEach(look -> ModelLayerRegistry.registerModelLayer(look.layer(), look.body()::get));
	}

	private Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, path);
	}

	String model() {
		return id(name).toString();
	}

	ModelLayerLocation layer() {
		return new ModelLayerLocation(id(name), "main");
	}

	Identifier texture() {
		return id("textures/entity/" + name + ".png");
	}
}
