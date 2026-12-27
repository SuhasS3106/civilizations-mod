package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.generated.AircraftCarrierModel;
import io.github.suhass3106.civilizations.generated.AntiAirGunModel;
import io.github.suhass3106.civilizations.generated.ArmouredCarModel;
import io.github.suhass3106.civilizations.generated.ArmouredTrainModel;
import io.github.suhass3106.civilizations.generated.BalloonModel;
import io.github.suhass3106.civilizations.generated.BattleTankModel;
import io.github.suhass3106.civilizations.generated.BomberModel;
import io.github.suhass3106.civilizations.generated.BunkerGunModel;
import io.github.suhass3106.civilizations.generated.CannonModel;
import io.github.suhass3106.civilizations.generated.CatapultAnimations;
import io.github.suhass3106.civilizations.generated.CatapultModel;
import io.github.suhass3106.civilizations.generated.CoastGunModel;
import io.github.suhass3106.civilizations.generated.CogAnimations;
import io.github.suhass3106.civilizations.generated.CogModel;
import io.github.suhass3106.civilizations.generated.CruiserModel;
import io.github.suhass3106.civilizations.generated.DestroyerModel;
import io.github.suhass3106.civilizations.generated.DroneModel;
import io.github.suhass3106.civilizations.generated.FieldGunModel;
import io.github.suhass3106.civilizations.generated.FighterModel;
import io.github.suhass3106.civilizations.generated.GalleyAnimations;
import io.github.suhass3106.civilizations.generated.GalleyModel;
import io.github.suhass3106.civilizations.generated.GuidedMissileModel;
import io.github.suhass3106.civilizations.generated.GunboatModel;
import io.github.suhass3106.civilizations.generated.HalfTrackModel;
import io.github.suhass3106.civilizations.generated.HelicopterModel;
import io.github.suhass3106.civilizations.generated.HowitzerModel;
import io.github.suhass3106.civilizations.generated.InfantryCarrierModel;
import io.github.suhass3106.civilizations.generated.IroncladModel;
import io.github.suhass3106.civilizations.generated.JetBomberModel;
import io.github.suhass3106.civilizations.generated.JetCarrierModel;
import io.github.suhass3106.civilizations.generated.JetFighterModel;
import io.github.suhass3106.civilizations.generated.LandingShipModel;
import io.github.suhass3106.civilizations.generated.MissileCrewModel;
import io.github.suhass3106.civilizations.generated.MissileDestroyerModel;
import io.github.suhass3106.civilizations.generated.MobileAntiAirModel;
import io.github.suhass3106.civilizations.generated.ModernSubmarineModel;
import io.github.suhass3106.civilizations.generated.MortarModel;
import io.github.suhass3106.civilizations.generated.RamAnimations;
import io.github.suhass3106.civilizations.generated.RamModel;
import io.github.suhass3106.civilizations.generated.RocketArtilleryModel;
import io.github.suhass3106.civilizations.generated.SailingWarshipModel;
import io.github.suhass3106.civilizations.generated.SelfPropelledGunModel;
import io.github.suhass3106.civilizations.generated.SubmarineModel;
import io.github.suhass3106.civilizations.generated.SupplyWagonAnimations;
import io.github.suhass3106.civilizations.generated.SupplyWagonModel;
import io.github.suhass3106.civilizations.generated.TankModel;
import io.github.suhass3106.civilizations.generated.TransportPlaneModel;
import io.github.suhass3106.civilizations.generated.TransportSteamerModel;
import io.github.suhass3106.civilizations.generated.TruckModel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

record CraftLook(String name, Supplier<LayerDefinition> body, Optional<Keys> keys) {
	record Keys(AnimationDefinition idle, AnimationDefinition walk, AnimationDefinition run,
			Optional<AnimationDefinition> attack) {
	}

	static final List<CraftLook> ALL = List.of(
		withKeys("cog", CogModel::createBodyLayer,
			new Keys(CogAnimations.IDLE, CogAnimations.WALK, CogAnimations.RUN, Optional.empty())),
		withKeys("galley", GalleyModel::createBodyLayer,
			new Keys(GalleyAnimations.IDLE, GalleyAnimations.WALK, GalleyAnimations.RUN, Optional.empty())),
		withKeys("ram", RamModel::createBodyLayer,
			new Keys(RamAnimations.IDLE, RamAnimations.WALK, RamAnimations.RUN, Optional.of(RamAnimations.ATTACK))),
		withKeys("catapult", CatapultModel::createBodyLayer,
			new Keys(CatapultAnimations.IDLE, CatapultAnimations.WALK, CatapultAnimations.RUN,
				Optional.of(CatapultAnimations.ATTACK))),
		withKeys("supply_wagon", SupplyWagonModel::createBodyLayer,
			new Keys(SupplyWagonAnimations.IDLE, SupplyWagonAnimations.WALK, SupplyWagonAnimations.RUN,
				Optional.empty())),
		withParts("cannon", CannonModel::createBodyLayer),
		withParts("mortar", MortarModel::createBodyLayer),
		withParts("field_gun", FieldGunModel::createBodyLayer),
		withParts("howitzer", HowitzerModel::createBodyLayer),
		withParts("anti_air_gun", AntiAirGunModel::createBodyLayer),
		withParts("coast_gun", CoastGunModel::createBodyLayer),
		withParts("bunker_gun", BunkerGunModel::createBodyLayer),
		withParts("guided_missile", GuidedMissileModel::createBodyLayer),
		withParts("missile_crew", MissileCrewModel::createBodyLayer),
		withParts("tank", TankModel::createBodyLayer),
		withParts("battle_tank", BattleTankModel::createBodyLayer),
		withParts("self_propelled_gun", SelfPropelledGunModel::createBodyLayer),
		withParts("infantry_carrier", InfantryCarrierModel::createBodyLayer),
		withParts("mobile_anti_air", MobileAntiAirModel::createBodyLayer),
		withParts("rocket_artillery", RocketArtilleryModel::createBodyLayer),
		withParts("armoured_car", ArmouredCarModel::createBodyLayer),
		withParts("half_track", HalfTrackModel::createBodyLayer),
		withParts("armoured_train", ArmouredTrainModel::createBodyLayer),
		withParts("truck", TruckModel::createBodyLayer),
		withParts("fighter", FighterModel::createBodyLayer),
		withParts("bomber", BomberModel::createBodyLayer),
		withParts("transport_plane", TransportPlaneModel::createBodyLayer),
		withParts("jet_fighter", JetFighterModel::createBodyLayer),
		withParts("jet_bomber", JetBomberModel::createBodyLayer),
		withParts("helicopter", HelicopterModel::createBodyLayer),
		withParts("drone", DroneModel::createBodyLayer),
		withParts("balloon", BalloonModel::createBodyLayer),
		withParts("sailing_warship", SailingWarshipModel::createBodyLayer),
		withParts("ironclad", IroncladModel::createBodyLayer),
		withParts("gunboat", GunboatModel::createBodyLayer),
		withParts("transport_steamer", TransportSteamerModel::createBodyLayer),
		withParts("destroyer", DestroyerModel::createBodyLayer),
		withParts("cruiser", CruiserModel::createBodyLayer),
		withParts("landing_ship", LandingShipModel::createBodyLayer),
		withParts("missile_destroyer", MissileDestroyerModel::createBodyLayer),
		withParts("aircraft_carrier", AircraftCarrierModel::createBodyLayer),
		withParts("jet_carrier", JetCarrierModel::createBodyLayer),
		withParts("submarine", SubmarineModel::createBodyLayer),
		withParts("modern_submarine", ModernSubmarineModel::createBodyLayer)
	);

	private static CraftLook withKeys(String name, Supplier<LayerDefinition> body, Keys keys) {
		return new CraftLook(name, body, Optional.of(keys));
	}

	private static CraftLook withParts(String name, Supplier<LayerDefinition> body) {
		return new CraftLook(name, body, Optional.empty());
	}

	static String standIn(CraftKind kind) {
		return id(switch (kind) {
			case TRACK -> "tank";
			case RAIL -> "armoured_train";
			case WING -> "fighter";
			case HOVER -> "helicopter";
			case TETHER -> "balloon";
			case HULL -> "galley";
		}).toString();
	}

	static void register() {
		ALL.forEach(look -> ModelLayerRegistry.registerModelLayer(look.layer(), look.body()::get));
	}

	private static Identifier id(String path) {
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
