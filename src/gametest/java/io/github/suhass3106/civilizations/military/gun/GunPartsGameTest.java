package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class GunPartsGameTest {
	private static ServerPlayer holder(GameTestHelper context, ItemStack gun) {
		ServerPlayer player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		player.setPos(context.absoluteVec(new Vec3(1, 2, 4.5)));
		player.getInventory().clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, gun);
		return player;
	}

	private static SoldierBody target(GameTestHelper context, double x) {
		SoldierBody body = CivEntities.SOLDIER.create(context.getLevel(), EntitySpawnReason.COMMAND);
		body.setNoGravity(true);
		body.setPos(context.absoluteVec(new Vec3(x, 2, 4.5)));
		context.getLevel().addFreshEntity(body);
		TestCleanup.onFinish(context, body::discard);
		return body;
	}

	private static ItemStack craft(GameTestHelper context, int width, int height, List<ItemStack> grid) {
		CraftingInput input = CraftingInput.of(width, height, grid);
		return context.getLevel().getServer().getRecipeManager()
			.getRecipeFor(RecipeType.CRAFTING, input, context.getLevel())
			.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static List<ItemStack> ring() {
		return List.of(new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET),
			new ItemStack(Items.IRON_NUGGET), ItemStack.EMPTY, new ItemStack(Items.IRON_NUGGET),
			new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET));
	}

	@GameTest(maxTicks = 40)
	public void blunderbussFiresEightPellets(GameTestHelper context) {
		ItemStack gun = GunParts.gun(GunBuild.plain("civilizations:blunderbuss"));
		new GunState(1, 0).writeTo(gun);
		ServerPlayer player = holder(context, gun);
		GunStats stats = GunItem.stats(gun).orElseThrow();
		Bullets bullets = new Bullets(context.getLevel());
		context.assertValueEqual(bullets.fire(player, stats, true).size(), 8, "pellets");
		context.assertTrue(stats.damage() == 2.5, "damage of one pellet");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void blunderbussPushesItsTarget(GameTestHelper context) {
		ServerPlayer player = holder(context, GunParts.gun(GunBuild.plain("civilizations:blunderbuss")));
		SoldierBody body = target(context, 3);
		context.runAfterDelay(5, () -> {
			player.lookAt(EntityAnchorArgument.Anchor.EYES, body.getEyePosition());
			Bullets bullets = new Bullets(context.getLevel());
			bullets.fire(player, GunItem.stats(player.getMainHandItem()).orElseThrow(), true);
			bullets.tick();
			context.assertTrue(body.getDeltaMovement().horizontalDistance() > 0.5,
				"the push is strong: " + body.getDeltaMovement());
			context.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void bayonetHitsInCloseCombat(GameTestHelper context) {
		GunBuild plain = GunBuild.plain("civilizations:musket");
		GunBuild build = plain.attach(GunParts.stats(plain).orElseThrow(), "barrel",
			CivilizationsMod.GUNS.attachment("civilizations:bayonet").orElseThrow()).orElseThrow();
		ServerPlayer player = holder(context, GunParts.gun(plain));
		SoldierBody body = target(context, 3);
		context.runAfterDelay(5, () -> {
			player.lookAt(EntityAnchorArgument.Anchor.EYES, body.getEyePosition());
			context.assertTrue(!GunActions.fire(player, false), "no bayonet, no hit");
			context.assertTrue(body.getHealth() == body.getMaxHealth(), "no damage without a bayonet");
			player.setItemInHand(InteractionHand.MAIN_HAND, GunParts.gun(build));
			context.assertTrue(GunActions.fire(player, false), "the bayonet hits");
			float lost = body.getMaxHealth() - body.getHealth();
			context.assertTrue(Math.abs(lost - 6) < 0.01, "lost " + lost);
			context.assertTrue(!GunActions.fire(player, false), "the next hit needs time");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void partsRememberTheirMaterial(GameTestHelper context) {
		ItemStack stock = craft(context, 2, 2, List.of(new ItemStack(Items.CHERRY_PLANKS),
			new ItemStack(Items.CHERRY_PLANKS), new ItemStack(Items.CHERRY_PLANKS), ItemStack.EMPTY));
		context.assertValueEqual(stock.get(GunParts.WOOD), "minecraft:cherry_planks", "wood");
		ItemStack barrel = craft(context, 3, 1, Collections.nCopies(3, new ItemStack(Items.COPPER_INGOT)));
		context.assertTrue(barrel.is(CivItems.GUN_BARREL), "a copper barrel");
		context.assertValueEqual(barrel.get(GunParts.METAL), "civilizations:copper", "metal");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void recipesGiveTheAttachments(GameTestHelper context) {
		context.assertTrue(craft(context, 3, 3, ring()).is(CivItems.RING_SIGHT), "ring sight");
		context.assertTrue(craft(context, 1, 3, List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.IRON_INGOT),
			new ItemStack(Items.IRON_NUGGET))).is(CivItems.BAYONET), "bayonet");
		context.assertTrue(craft(context, 2, 1, List.of(new ItemStack(CivItems.GUN_BARREL),
			new ItemStack(Items.IRON_INGOT))).is(CivItems.LONG_BARREL), "long barrel");
		context.assertTrue(craft(context, 2, 1, List.of(new ItemStack(CivItems.GUN_STOCK),
			new ItemStack(Items.IRON_INGOT))).is(CivItems.HEAVY_STOCK), "heavy stock");
		context.succeed();
	}
}
