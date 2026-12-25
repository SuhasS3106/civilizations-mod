package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.phys.Vec3;

public final class NpcPortalGameTest {
	private static final int LONGER_THAN_THE_COOLDOWN = 320;
	private static final Vec3 IN_THE_PORTAL = new Vec3(4, 1, 4.5);
	private static final Vec3 OUTSIDE = new Vec3(1.5, 1, 1.5);

	private static void portal(GameTestHelper context) {
		for (int x = 2; x <= 5; x++) {
			for (int y = 0; y <= 4; y++) {
				if (x == 2 || x == 5 || y == 0 || y == 4) {
					context.setBlock(new BlockPos(x, y, 4), Blocks.OBSIDIAN);
				}
			}
		}
		for (int x = 3; x <= 4; x++) {
			for (int y = 1; y <= 3; y++) {
				context.setBlock(new BlockPos(x, y, 4),
					Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X));
			}
		}
	}

	private static <T extends Entity> T add(GameTestHelper context, EntityType<T> type, Vec3 place) {
		T entity = type.create(context.getLevel(), EntitySpawnReason.COMMAND);
		entity.setPos(context.absoluteVec(place));
		context.getLevel().addFreshEntity(entity);
		TestCleanup.onFinish(context, entity::discard);
		return entity;
	}

	private static Entity citizenOutsideTheLevel(GameTestHelper context) {
		Entity citizen = CivEntities.CITIZEN.create(context.getLevel(), EntitySpawnReason.COMMAND);
		citizen.setPos(context.absoluteVec(OUTSIDE));
		return citizen;
	}

	private static void staysInThePortal(GameTestHelper context, Entity inThePortal, Entity npc) {
		Entity vehicle = npc.getVehicle();
		context.onEachTick(() -> inThePortal.setPos(context.absoluteVec(IN_THE_PORTAL)));
		context.runAfterDelay(LONGER_THAN_THE_COOLDOWN, () -> {
			context.assertBlockPresent(Blocks.NETHER_PORTAL, new BlockPos(3, 1, 4));
			context.assertTrue(npc.isAlive() && npc.level() == context.getLevel(),
				"the NPC is still here, not removed because of " + npc.getRemovalReason());
			context.assertTrue(inThePortal.isAlive() && inThePortal.level() == context.getLevel(), "nothing left");
			context.assertTrue(npc.getVehicle() == vehicle, "the NPC keeps its seat");
			context.succeed();
		});
	}

	@GameTest
	public void citizenCannotUseAPortal(GameTestHelper context) {
		Entity citizen = citizenOutsideTheLevel(context);
		context.assertTrue(citizen.isAlive(), "the citizen lives");
		context.assertTrue(!citizen.canUsePortal(false) && !citizen.canUsePortal(true), "no portal for a citizen");
		context.succeed();
	}

	@GameTest(maxTicks = 400)
	public void soldierStays(GameTestHelper context) {
		portal(context);
		Entity soldier = add(context, CivEntities.SOLDIER, IN_THE_PORTAL);
		staysInThePortal(context, soldier, soldier);
	}

	@GameTest(maxTicks = 400)
	public void boatWithASoldierStays(GameTestHelper context) {
		portal(context);
		Entity boat = add(context, EntityTypes.OAK_BOAT, IN_THE_PORTAL);
		Entity soldier = add(context, CivEntities.SOLDIER, IN_THE_PORTAL);
		context.assertTrue(soldier.startRiding(boat, true, false), "the soldier is in the boat");
		staysInThePortal(context, boat, soldier);
	}

	@GameTest
	public void onlyVehiclesWithAnNpcAreStopped(GameTestHelper context) {
		Entity boat = add(context, EntityTypes.OAK_BOAT, OUTSIDE);
		Entity cow = add(context, EntityTypes.COW, OUTSIDE);
		context.assertTrue(boat.canUsePortal(true), "an empty boat can go");
		context.assertTrue(cow.canUsePortal(false), "a cow can go");
		context.assertTrue(cow.startRiding(boat, true, false), "the cow is in the boat");
		context.assertTrue(boat.canUsePortal(true), "a boat with a cow can go");
		Entity citizen = citizenOutsideTheLevel(context);
		context.assertTrue(citizen.startRiding(boat, true, false), "the citizen is in the boat");
		context.assertTrue(!boat.canUsePortal(true), "a boat with a citizen cannot go");
		cow.stopRiding();
		context.assertTrue(cow.canUsePortal(false), "a passenger that leaves the boat can go alone");
		context.succeed();
	}
}
