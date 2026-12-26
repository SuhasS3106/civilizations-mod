package io.github.suhass3106.civilizations.client;

import io.github.suhass3106.civilizations.client.citizen.CitizenModel;
import io.github.suhass3106.civilizations.client.craft.BoxCraftRenderer;
import io.github.suhass3106.civilizations.client.craft.CraftLook;
import io.github.suhass3106.civilizations.client.craft.CraftPrediction;
import io.github.suhass3106.civilizations.client.gate.GateRenderer;
import io.github.suhass3106.civilizations.client.gun.GunControls;
import io.github.suhass3106.civilizations.client.hud.ResourceHud;
import io.github.suhass3106.civilizations.client.hud.SquadStatsHud;
import io.github.suhass3106.civilizations.client.hud.TiredEdges;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.military.FarSoldiers;
import io.github.suhass3106.civilizations.client.military.SoldierRenderer;
import io.github.suhass3106.civilizations.client.placement.GhostRenderer;
import io.github.suhass3106.civilizations.client.rail.RailTrackRenderer;
import io.github.suhass3106.civilizations.client.realm.ClientMembers;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.client.placement.PlacementHud;
import io.github.suhass3106.civilizations.client.placement.PlacementSession;
import io.github.suhass3106.civilizations.client.river.ClientRivers;
import io.github.suhass3106.civilizations.client.screen.GunTableScreen;
import io.github.suhass3106.civilizations.military.gun.GunTableMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import io.github.suhass3106.civilizations.client.train.AnchorPrediction;
import io.github.suhass3106.civilizations.client.train.TrainRenderer;
import io.github.suhass3106.civilizations.generated.CoachModel;
import io.github.suhass3106.civilizations.generated.TrainModel;
import io.github.suhass3106.civilizations.generated.WagonModel;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementEnd;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import io.github.suhass3106.civilizations.client.debug.BuilderDebugClient;
import io.github.suhass3106.civilizations.client.debug.FrameBench;
import io.github.suhass3106.civilizations.client.debug.RailDebugClient;
import io.github.suhass3106.civilizations.client.debug.CitizenRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import io.github.suhass3106.civilizations.block.CivBlocks;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;

public final class CivilizationsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CivKeys.load();
		BlockColorRegistry.register(List.of(BlockTintSources.grassBlock()), CivBlocks.GRASS_LAYER);
		ClientRealm.register();
		ClientMembers.register();
		MenuScreens.register(GunTableMenu.TYPE, GunTableScreen::new);
		ModelLayerRegistry.registerModelLayer(TrainRenderer.LAYER, TrainModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(TrainRenderer.COACH_LAYER, CoachModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(TrainRenderer.WAGON_LAYER, WagonModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(CitizenRenderer.LAYER, CitizenModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(CitizenRenderer.NO_HAT_LAYER, CitizenModel::createNoHatLayer);
		EntityRendererRegistry.register(CivEntities.CITIZEN, CitizenRenderer::new);
		EntityRendererRegistry.register(CivEntities.SOLDIER, SoldierRenderer::new);
		EntityRendererRegistry.register(CivEntities.SOLDIER_HORSE, HorseRenderer::new);
		FarSoldiers.register();
		BuilderDebugClient.register();
		RailDebugClient.register();
		FrameBench.register();
		EntityRendererRegistry.register(CivEntities.TRAIN, TrainRenderer::new);
		EntityRendererRegistry.register(CivEntities.TRAIN_ANCHOR, NoopRenderer::new);
		AnchorPrediction.register();
		CraftLook.register();
		GateRenderer.register();
		EntityRendererRegistry.register(CivEntities.CRAFT, BoxCraftRenderer::new);
		EntityRendererRegistry.register(CivEntities.STONE, context -> new ThrownItemRenderer<>(context, 2, false));
		EntityRendererRegistry.register(CivEntities.CANNON_BALL, context -> new ThrownItemRenderer<>(context, 1F, false));
		EntityRendererRegistry.register(CivEntities.MISSILE, context -> new ThrownItemRenderer<>(context, 1.5F, true));
		EntityRendererRegistry.register(CivEntities.GRENADE,context -> new ThrownItemRenderer<>(context, 0.7F, false));
		EntityRendererRegistry.register(CivEntities.CRAFT_PART, NoopRenderer::new);
		EntityRendererRegistry.register(CivEntities.DECK_ANCHOR, NoopRenderer::new);
		CraftPrediction.register();
		PlacementSession session = PlacementSession.get();
		ClientPlayNetworking.registerGlobalReceiver(PlacementStart.TYPE,
			(payload, context) -> session.begin(payload, context.client()));
		ClientPlayNetworking.registerGlobalReceiver(PlacementVerdict.TYPE,
			(payload, context) -> session.onVerdict(payload));
		ClientPlayNetworking.registerGlobalReceiver(PlacementEnd.TYPE,
			(payload, context) -> session.onEnd(payload, context.client()));
		ClientTickEvents.END_CLIENT_TICK.register(session::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> session.end());
		GhostRenderer.register();
		RailTrackRenderer.register();
		ClientRivers.register();
		PlacementHud.register();
		ResourceHud.register();
		TiredEdges.register();
		SquadStatsHud.register();
		GunControls.register();
	}
}
