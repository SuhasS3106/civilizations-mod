package io.github.suhass3106.civilizations;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.GateBlockEntity;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.citizen.CitizenBodies;
import io.github.suhass3106.civilizations.military.Garrisons;
import io.github.suhass3106.civilizations.military.body.SoldierBodies;
import io.github.suhass3106.civilizations.citizen.DoorwayTraffic;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.command.CivCommands;
import io.github.suhass3106.civilizations.command.BattleCommands;
import io.github.suhass3106.civilizations.command.BuilderDebug;
import io.github.suhass3106.civilizations.command.RailDebug;
import io.github.suhass3106.civilizations.command.RailPlanDebug;
import io.github.suhass3106.civilizations.command.DebugOverlay;
import io.github.suhass3106.civilizations.command.ResourceLandDebug;
import io.github.suhass3106.civilizations.config.CivConfig;
import io.github.suhass3106.civilizations.construction.WorldExecutor;
import io.github.suhass3106.civilizations.data.BuildingDefinitions;
import io.github.suhass3106.civilizations.data.BrainFiles;
import io.github.suhass3106.civilizations.data.CalibrationData;
import io.github.suhass3106.civilizations.data.DepositDefinitions;
import io.github.suhass3106.civilizations.data.EnergyDefinitions;
import io.github.suhass3106.civilizations.data.GunDefinitions;
import io.github.suhass3106.civilizations.data.StrategyDefinitions;
import io.github.suhass3106.civilizations.data.TopicDefinitions;
import io.github.suhass3106.civilizations.data.MilitaryDefinitions;
import io.github.suhass3106.civilizations.economy.SeatInteraction;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.growth.FlagTownService;
import io.github.suhass3106.civilizations.growth.GrowthService;
import io.github.suhass3106.civilizations.growth.OutpostService;
import io.github.suhass3106.civilizations.military.craft.CraftBodies;
import io.github.suhass3106.civilizations.military.craft.SeaWatch;
import io.github.suhass3106.civilizations.military.craft.CraftDriving;
import io.github.suhass3106.civilizations.military.craft.CraftShapes;
import io.github.suhass3106.civilizations.military.gun.GunActions;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import io.github.suhass3106.civilizations.military.gun.GunTableMenu;
import io.github.suhass3106.civilizations.military.gun.GunEnchantments;
import io.github.suhass3106.civilizations.military.gun.StockRecipe;
import io.github.suhass3106.civilizations.military.portal.NetherRoads;
import io.github.suhass3106.civilizations.military.portal.RuinedPortals;
import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.military.siege.GateKeeper;
import io.github.suhass3106.civilizations.military.siege.Mines;
import io.github.suhass3106.civilizations.military.siege.Ruins;
import io.github.suhass3106.civilizations.network.CivPayloads;
import io.github.suhass3106.civilizations.network.MemberPayloads;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.network.RealmPayloads;
import io.github.suhass3106.civilizations.rail.RailConstructionService;
import io.github.suhass3106.civilizations.rail.RailSync;
import io.github.suhass3106.civilizations.rail.RailRoutePlanner;
import io.github.suhass3106.civilizations.rail.StationRail;
import io.github.suhass3106.civilizations.rail.TrainBodies;
import io.github.suhass3106.civilizations.rail.TrainRiders;
import io.github.suhass3106.civilizations.realm.BorderTitles;
import io.github.suhass3106.civilizations.realm.MemberSync;
import io.github.suhass3106.civilizations.realm.Notifications;
import io.github.suhass3106.civilizations.realm.RealmRequests;
import io.github.suhass3106.civilizations.realm.ResourceBarSync;
import io.github.suhass3106.civilizations.realm.ViewSync;
import io.github.suhass3106.civilizations.river.RiverParticles;
import io.github.suhass3106.civilizations.river.RiverSync;
import io.github.suhass3106.civilizations.show.StructureShows;
import io.github.suhass3106.civilizations.village.BellTickets;
import io.github.suhass3106.civilizations.village.Coronation;
import io.github.suhass3106.civilizations.village.FlagPlanting;
import io.github.suhass3106.civilizations.village.HeroWatcher;
import io.github.suhass3106.civilizations.village.VillagerConversion;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.military.SquadLooks;
import io.github.suhass3106.civilizations.village.SleepRules;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.GolemSpawns;
import io.github.suhass3106.civilizations.world.KingdomActivation;
import io.github.suhass3106.civilizations.world.TimeDriver;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

public final class CivilizationsMod implements ModInitializer {
	public static final String MOD_ID = "civilizations";
	public static final CivConfig CONFIG = CivConfig.createAndLoad();

	public static final BuildingDefinitions DEFINITIONS = new BuildingDefinitions();
	public static final MilitaryDefinitions MILITARY = new MilitaryDefinitions();
	public static final GunDefinitions GUNS = new GunDefinitions();
	public static final CalibrationData CALIBRATION = new CalibrationData();
	public static final BrainFiles BRAINS = new BrainFiles();
	public static final TopicDefinitions TOPICS = new TopicDefinitions();
	public static final StrategyDefinitions STRATEGIES = new StrategyDefinitions();
	public static final EnergyDefinitions ENERGY = new EnergyDefinitions();
	public static final DepositDefinitions DEPOSITS = new DepositDefinitions();

	@Override
	public void onInitialize() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, EnergyDefinitions.ID), ENERGY);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, DepositDefinitions.ID), DEPOSITS);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, StrategyDefinitions.ID), STRATEGIES);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, "civ_building"), DEFINITIONS);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, MilitaryDefinitions.ID), MILITARY);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, CalibrationData.ID), CALIBRATION);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, BrainFiles.ID), BRAINS);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, TopicDefinitions.ID), TOPICS);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
			Identifier.fromNamespaceAndPath(MOD_ID, GunDefinitions.ID), GUNS);
		CivBlocks.register();
		CivItems.register();
		GunParts.register();
		StockRecipe.register();
		GunEnchantments.register();
		CraftShapes.register();
		CivEntities.register();
		CitizenBodies.register();
		Garrisons.register();
		SoldierBodies.register();
		CraftBodies.register();
		Mines.register();
		SeaWatch.register();
		SquadLooks.register();
		DoorwayTraffic.register();
		VillagerConversion.register();
		SeatInteraction.register();
		CivPayloads.register();
		PlacementPayloadHandler.register();
		RealmPayloads.register();
		MemberPayloads.register();
		ViewSync.register();
		ResourceBarSync.register();
		RealmRequests.register();
		MemberSync.register();
		Coronation.register();
		Notifications.register();
		CivServer.register();
		KingdomActivation.register();
		GolemSpawns.register();
		TimeDriver.register();
		SleepRules.register();
		TrainBodies.register();
		TrainRiders.register();
		WorldExecutor.register();
		ReputationListeners.register();
		io.github.suhass3106.civilizations.construction.BrokenBlocks.register();
		BorderTitles.register();
		HeroWatcher.register();
		BellTickets.register();
		FlagPlanting.register();
		GrowthService.register();
		OutpostService.register();
		FlagTownService.register();
		StationRail.register();
		RailRoutePlanner.register();
		RailConstructionService.register();
		RailSync.register();
		RiverParticles.register();
		RiverSync.register();
		GunActions.register();
		GunTableMenu.register();
		CraftDriving.register();
		Blasts.register();
		Ruins.register();
		NetherRoads.register();
		RuinedPortals.register();
		GateBlockEntity.register();
		MovingPartBlockEntity.register();
		GateKeeper.register();
		StructureShows.register();
		CivCommands.register();
		DebugOverlay.register();
		BuilderDebug.register();
		RailDebug.register();
		ResourceLandDebug.register();
		BattleCommands.register();
		RailPlanDebug.register();
	}
}
