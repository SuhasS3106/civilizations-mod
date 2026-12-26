package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.craft.CraftParts3d.Part;
import io.github.suhass3106.civilizations.generated.CatapultAnimations;
import io.github.suhass3106.civilizations.generated.CatapultModel;
import io.github.suhass3106.civilizations.generated.CogAnimations;
import io.github.suhass3106.civilizations.generated.CogModel;
import io.github.suhass3106.civilizations.generated.GalleyAnimations;
import io.github.suhass3106.civilizations.generated.GalleyModel;
import io.github.suhass3106.civilizations.generated.RamAnimations;
import io.github.suhass3106.civilizations.generated.RamModel;
import io.github.suhass3106.civilizations.generated.SupplyWagonAnimations;
import io.github.suhass3106.civilizations.generated.SupplyWagonModel;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

public record CraftLook(String name, Supplier<LayerDefinition> body, AnimationDefinition idle, AnimationDefinition walk,
		AnimationDefinition run, Optional<AnimationDefinition> attack, float draught, Set<Part> parts) {
	private static final float SHIP_DRAUGHT = 1.5F;

	static final List<CraftLook> ALL = List.of(
		new CraftLook("cog", CogModel::createBodyLayer, CogAnimations.IDLE, CogAnimations.WALK, CogAnimations.RUN,
			Optional.empty(), SHIP_DRAUGHT, Set.of(Part.RUDDER)),
		new CraftLook("galley", GalleyModel::createBodyLayer, GalleyAnimations.IDLE, GalleyAnimations.WALK,
			GalleyAnimations.RUN, Optional.empty(), SHIP_DRAUGHT, Set.of(Part.RUDDER)),
		new CraftLook("ram", RamModel::createBodyLayer, RamAnimations.IDLE, RamAnimations.WALK, RamAnimations.RUN,
			Optional.of(RamAnimations.ATTACK), 0, Set.of(Part.WHEELS)),
		new CraftLook("catapult", CatapultModel::createBodyLayer, CatapultAnimations.IDLE, CatapultAnimations.WALK,
			CatapultAnimations.RUN, Optional.of(CatapultAnimations.ATTACK), 0, Set.of(Part.WHEELS)),
		new CraftLook("supply_wagon", SupplyWagonModel::createBodyLayer, SupplyWagonAnimations.IDLE,
			SupplyWagonAnimations.WALK, SupplyWagonAnimations.RUN, Optional.empty(), 0, Set.of(Part.WHEELS)),
		procedural("cannon", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("mortar", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("field_gun", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("howitzer", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("anti_air_gun", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("coast_gun", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("bunker_gun", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("guided_missile", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("missile_crew", CraftParts3d::fieldGun, 0, Set.of(Part.WHEELS, Part.TURRET, Part.BARREL)),
		procedural("tank", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("battle_tank", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("self_propelled_gun", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("infantry_carrier", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("mobile_anti_air", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("rocket_artillery", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("armoured_car", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("half_track", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("armoured_train", () -> CraftParts3d.armouredVehicle(true), 0, Set.of(Part.TRACKS, Part.TURRET, Part.BARREL)),
		procedural("truck", () -> CraftParts3d.armouredVehicle(false), 0, Set.of(Part.WHEELS)),
		procedural("fighter", () -> CraftParts3d.aircraft(false), 0, Set.of(Part.PROPELLER, Part.RUDDER, Part.GEAR)),
		procedural("bomber", () -> CraftParts3d.aircraft(false), 0, Set.of(Part.PROPELLER, Part.RUDDER, Part.GEAR)),
		procedural("transport_plane", () -> CraftParts3d.aircraft(false), 0, Set.of(Part.PROPELLER, Part.RUDDER, Part.GEAR)),
		procedural("jet_fighter", () -> CraftParts3d.aircraft(true), 0, Set.of(Part.RUDDER, Part.GEAR)),
		procedural("jet_bomber", () -> CraftParts3d.aircraft(true), 0, Set.of(Part.RUDDER, Part.GEAR)),
		procedural("helicopter", () -> CraftParts3d.rotorcraft(false), 0, Set.of(Part.ROTOR, Part.RUDDER)),
		procedural("balloon", () -> CraftParts3d.rotorcraft(true), 0, Set.of()),
		procedural("sailing_warship", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("ironclad", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("gunboat", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("transport_steamer", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("destroyer", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("cruiser", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("landing_ship", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("missile_destroyer", () -> CraftParts3d.ship(false, false), SHIP_DRAUGHT, Set.of(Part.TURRET, Part.BARREL, Part.RUDDER)),
		procedural("aircraft_carrier", () -> CraftParts3d.ship(true, false), SHIP_DRAUGHT, Set.of(Part.RUDDER)),
		procedural("jet_carrier", () -> CraftParts3d.ship(true, false), SHIP_DRAUGHT, Set.of(Part.RUDDER)),
		procedural("submarine", () -> CraftParts3d.ship(false, true), SHIP_DRAUGHT, Set.of(Part.RUDDER)),
		procedural("modern_submarine", () -> CraftParts3d.ship(false, true), SHIP_DRAUGHT, Set.of(Part.RUDDER))
	);

	private static CraftLook procedural(String name, Supplier<LayerDefinition> body, float draught, Set<Part> parts) {
		return new CraftLook(name, body, CraftParts3d.STATIC, CraftParts3d.STATIC, CraftParts3d.STATIC,
			Optional.empty(), draught, parts);
	}

	public static Optional<CraftLook> of(String unitId) {
		String shortName = unitId.startsWith(CivilizationsMod.MOD_ID + ":")
			? unitId.substring(CivilizationsMod.MOD_ID.length() + 1) : unitId;
		return ALL.stream().filter(look -> look.name().equals(shortName)).findFirst();
	}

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
