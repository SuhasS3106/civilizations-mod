package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.construction.SeatLocator;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class LecternGameTest {
	private static final BlockPos LECTERN = new BlockPos(2, 1, 2);
	private static final BlockPos PLAYER_SPOT = new BlockPos(2, 1, 4);
	private static final int HALL_VILLAGE = 7631;
	private static final int NEAR_VILLAGE = 7632;
	private static final int KINGDOM = 7631;

	private static CivServer civ(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer());
	}

	private static ServerPlayer player(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(context.absolutePos(PLAYER_SPOT)));
		return player;
	}

	private static Village ruledVillageWithHall(GameTestHelper context, ServerPlayer ruler) {
		context.setBlock(LECTERN, Blocks.LECTERN);
		Pos lectern = Positions.toPos(context.absolutePos(LECTERN));
		Village village = new Village(HALL_VILLAGE, "Hall village", lectern.offset(40, 0, 0), 1L);
		village.buildings.add(hallAt(new Pos(0, 0, 0)));
		Pos ledger = SeatLocator.seat(context.getLevel(), village);
		village.buildings.set(0, hallAt(lectern.offset(-ledger.x(), -ledger.y(), -ledger.z())));
		Kingdom kingdom = new Kingdom(KINGDOM);
		kingdom.rulers.add(new PlayerRef(ruler.getUUID()));
		kingdom.villageIds.add(village.id);
		civ(context).state().villages.add(village);
		civ(context).state().kingdoms.add(kingdom);
		return village;
	}

	private static Building hallAt(Pos origin) {
		return new Building(1, Building.TOWN_HALL, 1, origin, 0, Set.of(origin), 0, 0);
	}

	private static void addNearerVillage(GameTestHelper context, ServerPlayer player) {
		CivWorldState state = civ(context).state();
		state.villages.add(new Village(NEAR_VILLAGE, "Near village", Positions.toPos(player.blockPosition()), 1L));
		state.kingdoms.stream().filter(k -> k.id == KINGDOM).findFirst().orElseThrow().villageIds.add(NEAR_VILLAGE);
	}

	private static List<RealmDelta> recordScreens(GameTestHelper context) {
		List<RealmDelta> screens = new ArrayList<>();
		civ(context).viewSync().sender((player, payload) -> {
			if (payload instanceof RealmDelta delta && delta.full()) {
				screens.add(delta);
			}
		});
		return screens;
	}

	private static Pos shownCentre(RealmDelta delta) {
		return delta.parts().stream()
			.filter(ViewPart.MarkersPart.class::isInstance)
			.map(part -> ((ViewPart.MarkersPart) part).centre())
			.findFirst().orElseThrow();
	}

	private static InteractionResult useLectern(GameTestHelper context, ServerPlayer player) {
		BlockPos lectern = context.absolutePos(LECTERN);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(lectern), Direction.UP, lectern, false);
		return UseBlockCallback.EVENT.invoker().interact(player, context.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	private static void forget(GameTestHelper context, ServerPlayer... players) {
		CivServer civ = civ(context);
		for (ServerPlayer player : players) {
			civ.viewSync().close(player);
		}
		civ.viewSync().sender(ServerPlayNetworking::send);
		civ.state().villages.removeIf(v -> v.id == HALL_VILLAGE || v.id == NEAR_VILLAGE);
		civ.state().kingdoms.removeIf(k -> k.id == KINGDOM);
		MockPlayers.leaveAll(context.getLevel().getServer());
	}

	@GameTest(setupTicks = 0)
	public void theLecternOpensTheRoyalScreenOfItsSettlement(GameTestHelper context) {
		ServerPlayer player = player(context);
		List<RealmDelta> screens = recordScreens(context);
		try {
			Village village = ruledVillageWithHall(context, player);
			addNearerVillage(context, player);
			context.assertTrue(useLectern(context, player) == InteractionResult.SUCCESS, "the lectern use succeeds");
			context.assertValueEqual(screens.size(), 1, "royal screens opened");
			context.assertValueEqual(shownCentre(screens.get(0)), village.centre, "centre of the shown settlement");
		} finally {
			forget(context, player);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theLecternOpensTheRoyalScreenWithABookInHand(GameTestHelper context) {
		ServerPlayer player = player(context);
		List<RealmDelta> screens = recordScreens(context);
		try {
			ruledVillageWithHall(context, player);
			player.getInventory().setItem(0, new ItemStack(Items.WRITABLE_BOOK));
			context.assertTrue(useLectern(context, player) == InteractionResult.SUCCESS, "the lectern use succeeds");
			context.assertValueEqual(screens.size(), 1, "royal screens opened");
		} finally {
			forget(context, player);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void crownsAtTheLecternDepositAndOpenNoScreen(GameTestHelper context) {
		ServerPlayer player = player(context);
		List<RealmDelta> screens = recordScreens(context);
		try {
			Village village = ruledVillageWithHall(context, player);
			player.getInventory().setItem(0, new ItemStack(CivItems.CROWN, 30));
			useLectern(context, player);
			context.assertValueEqual(village.treasury.balance(), 30L, "treasury balance");
			context.assertValueEqual(screens.size(), 0, "royal screens opened");
		} finally {
			forget(context, player);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aStrangerOpensNoRoyalScreenAtTheLectern(GameTestHelper context) {
		ServerPlayer ruler = player(context);
		ServerPlayer stranger = player(context);
		List<RealmDelta> screens = recordScreens(context);
		try {
			ruledVillageWithHall(context, ruler);
			context.assertTrue(useLectern(context, stranger) == InteractionResult.PASS, "the lectern use passes");
			context.assertValueEqual(screens.size(), 0, "royal screens opened");
		} finally {
			forget(context, ruler, stranger);
		}
		context.succeed();
	}
}
