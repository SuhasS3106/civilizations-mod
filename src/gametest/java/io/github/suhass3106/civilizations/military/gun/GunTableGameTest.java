package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.gun.GunTableMenu.Mode;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class GunTableGameTest {
	private static final int FIRST_ID = 9841;
	private static final BlockPos TABLE = new BlockPos(4, 1, 4);
	private static final String TOPIC = "musketeers";

	private static ServerPlayer player(GameTestHelper context) {
		context.setBlock(TABLE, CivBlocks.GUN_TABLE);
		ServerPlayer player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		player.setPos(context.absoluteVec(new Vec3(4.5, 2, 3.5)));
		player.getInventory().clearContent();
		return player;
	}

	private static void rule(GameTestHelper context, ServerPlayer player, int id, String... topics) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		BlockPos far = context.absolutePos(TABLE).offset(600, 0, 600);
		Village village = new Village(FIRST_ID + id, "Guns " + id, new Pos(far.getX(), far.getY(), far.getZ()), 1L);
		Kingdom kingdom = TestKingdoms.ruled(state, village, new PlayerRef(player.getUUID()));
		ResearchState research = new ResearchState();
		research.finished.addAll(List.of(topics));
		state.military.research.put(kingdom.id, research);
		TestCleanup.onFinish(context, () -> {
			state.military.research.remove(kingdom.id);
			TestKingdoms.remove(state, village);
		});
	}

	private static GunTableMenu open(GameTestHelper context, ServerPlayer player) {
		GunTableMenu.open(player, context.absolutePos(TABLE));
		context.assertTrue(player.containerMenu instanceof GunTableMenu, "the table opens");
		return (GunTableMenu) player.containerMenu;
	}

	private static void choose(GunTableMenu menu, ServerPlayer player, String gun) {
		int plan = IntStream.range(0, menu.data().plans().size())
			.filter(i -> menu.data().plans().get(i).weaponId().equals(gun)).findFirst().orElseThrow();
		menu.clickMenuButton(player, GunTableMenu.CHOOSE_BUTTON + plan);
	}

	private static void give(ServerPlayer player, Item... items) {
		for (Item item : items) {
			player.getInventory().add(new ItemStack(item));
		}
	}

	private static void moveAllToTheTable(GunTableMenu menu, ServerPlayer player) {
		for (int i = GunTableMenu.OWN_SLOTS; i < menu.slots.size(); i++) {
			menu.clicked(i, 0, ContainerInput.QUICK_MOVE, player);
			menu.clicked(i, 0, ContainerInput.QUICK_MOVE, player);
		}
	}

	private static int carried(ServerPlayer player, Item item) {
		return player.getInventory().countItem(item);
	}

	private static GunTableMenu withMusketParts(GameTestHelper context, ServerPlayer player) {
		give(player, CivItems.GUN_BARREL, CivItems.GUN_BARREL, CivItems.FLINTLOCK, CivItems.GUN_STOCK);
		GunTableMenu menu = open(context, player);
		choose(menu, player, "civilizations:musket");
		moveAllToTheTable(menu, player);
		return menu;
	}

	private static GunTableMenu withMusket(GameTestHelper context, ServerPlayer player, Map<String, String> attachments) {
		GunBuild build = new GunBuild("civilizations:musket", "", "", attachments, GunBuild.NO_COLOUR, "", "", 0);
		GunTableMenu menu = open(context, player);
		menu.clickMenuButton(player, Mode.WORKBENCH.ordinal());
		menu.getSlot(GunTableMenu.GUN_SLOT).set(GunParts.gun(build));
		return menu;
	}

	private static Map<String, String> attachments(GunTableMenu menu) {
		return GunParts.build(menu.gun()).orElseThrow().attachments();
	}

	private static void assertPartsAreBack(GameTestHelper context, ServerPlayer player) {
		context.assertValueEqual(carried(player, CivItems.GUN_BARREL), 2, "barrels");
		context.assertValueEqual(carried(player, CivItems.FLINTLOCK), 1, "flintlocks");
		context.assertValueEqual(carried(player, CivItems.GUN_STOCK), 1, "stocks");
	}

	@GameTest(maxTicks = 40)
	public void partsBecomeAMusket(GameTestHelper context) {
		ServerPlayer player = player(context);
		rule(context, player, 0, TOPIC);
		GunTableMenu menu = withMusketParts(context, player);
		context.assertValueEqual(menu.assemble(player, "civilizations:musket"), Optional.empty(), "refusal");
		context.assertTrue(menu.gun().is(CivItems.MUSKET), "a musket is on the table");
		context.assertTrue(menu.parts().stream().allMatch(ItemStack::isEmpty), "the parts are used");
		context.assertValueEqual(carried(player, CivItems.GUN_BARREL), 0, "barrels");
		menu.clicked(GunTableMenu.GUN_SLOT, 0, ContainerInput.QUICK_MOVE, player);
		context.assertValueEqual(carried(player, CivItems.MUSKET), 1, "muskets");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void wrongPartsMakeNothing(GameTestHelper context) {
		ServerPlayer player = player(context);
		rule(context, player, 1, TOPIC);
		give(player, CivItems.GUN_BARREL, CivItems.FLINTLOCK, CivItems.GUN_STOCK, Items.STICK);
		GunTableMenu menu = open(context, player);
		choose(menu, player, "civilizations:musket");
		moveAllToTheTable(menu, player);
		context.assertValueEqual(menu.assemble(player, "civilizations:musket"), Optional.of(GunRefusal.WRONG_PARTS),
			"one barrel is missing");
		ItemStack copper = new ItemStack(CivItems.GUN_BARREL);
		copper.set(GunParts.METAL, "civilizations:copper");
		menu.getSlot(1).set(copper);
		context.assertValueEqual(menu.assemble(player, "civilizations:musket"), Optional.of(GunRefusal.WRONG_PARTS),
			"two metals");
		context.assertTrue(menu.gun().isEmpty() && carried(player, Items.STICK) == 1, "nothing is made");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void closeGivesThePartsBack(GameTestHelper context) {
		ServerPlayer player = player(context);
		withMusketParts(context, player);
		context.assertValueEqual(carried(player, CivItems.GUN_BARREL), 0, "barrels on the table");
		player.doCloseContainer();
		assertPartsAreBack(context, player);
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void brokenTableGivesThePartsBack(GameTestHelper context) {
		ServerPlayer player = player(context);
		GunTableMenu menu = withMusketParts(context, player);
		context.destroyBlock(TABLE);
		context.assertTrue(!menu.stillValid(player), "the menu closes");
		player.doCloseContainer();
		assertPartsAreBack(context, player);
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void changeOfThePlanGivesThePartsBack(GameTestHelper context) {
		ServerPlayer player = player(context);
		GunTableMenu menu = withMusketParts(context, player);
		choose(menu, player, "civilizations:pistol");
		assertPartsAreBack(context, player);
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void attachmentIsSwappedAndReturned(GameTestHelper context) {
		ServerPlayer player = player(context);
		rule(context, player, 2, TOPIC);
		give(player, CivItems.LONG_BARREL);
		GunTableMenu menu = withMusket(context, player, Map.of("barrel", "civilizations:bayonet"));
		context.assertValueEqual(menu.attach(player, "sight", 0), Optional.of(GunRefusal.WRONG_SLOT), "the wrong slot");
		context.assertValueEqual(menu.attach(player, "barrel", 0), Optional.empty(), "refusal");
		context.assertValueEqual(attachments(menu), Map.of("barrel", "civilizations:long_barrel"), "attachments");
		context.assertValueEqual(carried(player, CivItems.BAYONET), 1, "bayonets");
		context.assertValueEqual(carried(player, CivItems.LONG_BARREL), 0, "long barrels");
		context.assertValueEqual(menu.detach(player, "barrel"), Optional.empty(), "refusal");
		context.assertValueEqual(carried(player, CivItems.LONG_BARREL), 1, "long barrels after the removal");
		context.assertTrue(attachments(menu).isEmpty(), "the gun is plain again");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void fullInventoryDropsTheOldAttachment(GameTestHelper context) {
		ServerPlayer player = player(context);
		rule(context, player, 3, TOPIC);
		player.getInventory().setItem(0, new ItemStack(CivItems.LONG_BARREL, 2));
		for (int i = 1; i < 36; i++) {
			player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
		}
		player.getInventory().setItem(40, new ItemStack(Items.DIRT, 64));
		GunTableMenu menu = withMusket(context, player, Map.of("barrel", "civilizations:bayonet"));
		context.assertValueEqual(menu.attach(player, "barrel", 0), Optional.empty(), "refusal");
		context.assertValueEqual(carried(player, CivItems.BAYONET), 0, "bayonets in the inventory");
		int dropped = context.getEntities(EntityTypes.ITEM).stream().map(item -> item.getItem())
			.filter(stack -> stack.is(CivItems.BAYONET)).mapToInt(ItemStack::getCount).sum();
		context.assertValueEqual(dropped, 1, "bayonets on the ground");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void recipeNeedsTheTopic(GameTestHelper context) {
		ServerPlayer player = player(context);
		rule(context, player, 4);
		GunTableMenu menu = withMusketParts(context, player);
		context.assertValueEqual(menu.assemble(player, "civilizations:musket"), Optional.of(GunRefusal.NO_TOPIC), "refusal");
		context.assertTrue(menu.gun().isEmpty(), "no gun");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void kinglessPlayerIsRefusedWithAReason(GameTestHelper context) {
		ServerPlayer player = player(context);
		GunTableMenu menu = withMusketParts(context, player);
		context.assertValueEqual(menu.assemble(player, "civilizations:musket"), Optional.of(GunRefusal.NO_KINGDOM),
			"refusal");
		context.assertTrue(menu.gun().isEmpty(), "no gun");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void nameIsLimitedTo32Characters(GameTestHelper context) {
		ServerPlayer player = player(context);
		GunTableMenu menu = withMusket(context, player, Map.of());
		menu.style(0x336699, "x".repeat(50));
		context.assertValueEqual(menu.gun().getHoverName().getString(), "x".repeat(32), "name");
		context.assertValueEqual(GunParts.build(menu.gun()).orElseThrow().stockColour(), 0x336699, "colour");
		menu.style(GunBuild.NO_COLOUR, "");
		context.assertTrue(!menu.gun().getHoverName().getString().contains("x"), "the name is removed");
		context.succeed();
	}
}
