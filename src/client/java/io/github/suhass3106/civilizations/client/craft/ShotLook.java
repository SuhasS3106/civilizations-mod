package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.generated.BombModel;
import io.github.suhass3106.civilizations.generated.MissileModel;
import io.github.suhass3106.civilizations.generated.ParcelModel;
import io.github.suhass3106.civilizations.generated.ShellModel;
import io.github.suhass3106.civilizations.generated.TorpedoModel;
import io.github.suhass3106.civilizations.military.craft.StoneProjectile;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

record ShotLook(String name, Supplier<LayerDefinition> body, boolean pointsAhead, List<String> loads) {
	static final List<ShotLook> ALL = List.of(
		new ShotLook("bomb", BombModel::createBodyLayer, true, weapons("bomb", "depth_charge")),
		new ShotLook("torpedo", TorpedoModel::createBodyLayer, true, weapons("torpedo")),
		new ShotLook("missile", MissileModel::createBodyLayer, true, weapons("guided_missile", "rocket_salvo")),
		new ShotLook("shell", ShellModel::createBodyLayer, true, weapons("aircraft_gun", "anti_air_gun",
			"battle_tank_gun", "bunker_gun", "coast_gun", "field_gun", "howitzer", "mortar", "naval_gun", "ship_gun",
			"tank_gun")),
		new ShotLook("parcel", ParcelModel::createBodyLayer, false, List.of(StoneProjectile.PARCEL)));

	private static List<String> weapons(String... names) {
		return List.of(names).stream().map(name -> identifier(name).toString()).toList();
	}

	private static Identifier identifier(String path) {
		return Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, path);
	}

	static Optional<ShotLook> of(String load) {
		return ALL.stream().filter(look -> look.loads().contains(load)).findFirst();
	}

	static void register() {
		ALL.forEach(look -> ModelLayerRegistry.registerModelLayer(look.layer(), look.body()::get));
	}

	ModelLayerLocation layer() {
		return new ModelLayerLocation(identifier(name), "shot");
	}

	String model() {
		return identifier(name).toString();
	}

	Identifier texture() {
		return identifier("textures/entity/" + name + ".png");
	}
}
