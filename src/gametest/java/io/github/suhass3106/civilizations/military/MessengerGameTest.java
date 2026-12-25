package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.TestVillages;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MessengerGameTest {
	private static final int FAR = 9000;
	private static final double ALMOST_STILL = 0.0001;

	private static final class Scene {
		final GameTestHelper context;
		final CivWorldState state;
		final Village town;
		final Citizen messenger;
		final BlockPos place;

		Scene(GameTestHelper context, int id) {
			this.context = context;
			TestVillages.floor(context);
			state = CivServer.get(context.getLevel().getServer()).state();
			place = context.absolutePos(new BlockPos(8, 1, 8));
			Village capital = new Village(id, "Capital " + id, new Pos(place.getX() + FAR, place.getY(), place.getZ()), 1L);
			town = new Village(id + 1, "Town " + id, new Pos(place.getX() + FAR / 2, place.getY(), place.getZ()), 1L);
			town.food = 1_000_000;
			messenger = new Citizen(town.newId(), "Ann", false, false);
			town.citizens.add(messenger);
			Kingdom kingdom = TestKingdoms.ruled(state, capital);
			state.villages.add(town);
			Kingdoms.addVillage(state, kingdom, town);
			Vec3d from = new Vec3d(place.getX() + 0.5, place.getY(), place.getZ() + 0.5);
			March march = new March(from,
				List.of(new March.Leg(new Vec3d(capital.centre.x() + 0.5, capital.centre.y(), capital.centre.z() + 0.5),
					ALMOST_STILL)), 0);
			Message message = new Message(state.military.newId(), kingdom.id, 0, "battle_won",
				List.of("Brenn", "Town", "1"), Optional.empty(), Optional.of(new SoldierId(town.id, messenger.id)),
				march, state.lastTick, 1_000_000, false, false);
			state.military.messages.add(message);
			TestCleanup.onFinish(context, () -> {
				state.military.messages.removeIf(m -> m.kingdomId() == kingdom.id);
				state.villages.remove(town);
				TestKingdoms.remove(state, capital);
			});
		}

		Optional<CitizenEntity> body() {
			return CivServer.get(context.getLevel().getServer()).bodies().body(town.id, messenger.id);
		}

		List<ItemEntity> droppedMessages() {
			return context.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(place).inflate(12),
				item -> item.getItem().is(CivItems.MESSAGE));
		}
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void loadedMessengerHasABodyAtTheMessage(GameTestHelper context) {
		Scene scene = new Scene(context, 9851);
		context.succeedWhen(() -> {
			context.assertTrue(scene.body().isPresent(), "no body yet");
			double distance = Math.sqrt(scene.body().get().distanceToSqr(Vec3.atCenterOf(scene.place)));
			context.assertTrue(distance < 8, "distance to the message: " + distance);
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void killedMessengerDropsItsMessage(GameTestHelper context) {
		Scene scene = new Scene(context, 9861);
		context.succeedWhen(() -> {
			if (!scene.messenger.dead) {
				context.assertTrue(scene.body().isPresent(), "no body yet");
				scene.body().get().kill(context.getLevel());
			}
			List<ItemEntity> dropped = scene.droppedMessages();
			context.assertValueEqual(dropped.size(), 1, "messages on the ground");
			context.assertValueEqual(dropped.getFirst().getItem().get(MessageItem.MESSAGE).event(), "battle_won", "event");
			context.assertTrue(scene.messenger.dead, "the messenger is dead");
		});
	}
}
