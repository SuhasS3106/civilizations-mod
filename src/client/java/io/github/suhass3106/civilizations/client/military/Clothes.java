package io.github.suhass3106.civilizations.client.military;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.generated.BattledressModel;
import io.github.suhass3106.civilizations.generated.CombatGearModel;
import io.github.suhass3106.civilizations.generated.FieldTunicModel;
import io.github.suhass3106.civilizations.generated.FrockCoatModel;
import io.github.suhass3106.civilizations.generated.TabardModel;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.resources.Identifier;

record Clothes(String name, Supplier<LayerDefinition> mesh, boolean hidesArmour) {
	private static final float VILLAGER_SCALE = 0.9375F;

	static final List<Clothes> ALL = List.of(
		new Clothes("tabard", TabardModel::createBodyLayer, false),
		new Clothes("frock_coat", FrockCoatModel::createBodyLayer, true),
		new Clothes("field_tunic", FieldTunicModel::createBodyLayer, true),
		new Clothes("battledress", BattledressModel::createBodyLayer, true),
		new Clothes("combat_gear", CombatGearModel::createBodyLayer, true));

	static void register() {
		ALL.forEach(clothes -> ModelLayerRegistry.registerModelLayer(clothes.layer(), clothes::body));
	}

	static boolean hideArmour(String id) {
		return ALL.stream().anyMatch(clothes -> clothes.hidesArmour() && clothes.id().equals(id));
	}

	LayerDefinition body() {
		return mesh.get().apply(MeshTransformer.scaling(VILLAGER_SCALE));
	}

	private static Identifier identifier(String path) {
		return Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, path);
	}

	String id() {
		return identifier(name).toString();
	}

	ModelLayerLocation layer() {
		return new ModelLayerLocation(identifier(name), "clothes");
	}

	Identifier texture() {
		return identifier("textures/entity/" + name + ".png");
	}
}
