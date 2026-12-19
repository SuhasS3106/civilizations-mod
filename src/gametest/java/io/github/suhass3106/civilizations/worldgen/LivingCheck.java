package io.github.suhass3106.civilizations.worldgen;

import com.mojang.authlib.GameProfile;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class LivingCheck {
	static final String NAME = "activeSettlementIsAlive";

	private static final int MIN_BODIES = 20;
	private static final int MAX_TICKS = 200;
	private static final int MAX_FOUNDING_TICKS = 400;
	private static final int GENERATED_RADIUS = 112;
	private static final int REACH = 160;

	private final CheckContext context;
	private final SettlementSite capital;
	private final Runnable done;
	private int ticks;
	private int foundedAt = -1;
	private boolean finished;

	private LivingCheck(CheckContext context, Runnable done) {
		this.context = context;
		this.done = done;
		this.capital = SettlementChecks.site(context, true, 0, 0);
	}

	static void start(CheckContext context, Runnable done) {
		LivingCheck check = new LivingCheck(context, done);
		context.generate(check.capital.x(), check.capital.z(), GENERATED_RADIUS);
		check.join(context.level());
		ServerTickEvents.END_SERVER_TICK.register(server -> check.tick());
	}

	private void join(ServerLevel level) {
		CommonListenerCookie cookie =
			CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "check-player"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setInvulnerable(true);
		player.teleportTo(capital.x() + 2.5, capital.surfaceY() + 1, capital.z() + 0.5);
		level.getChunkSource().move(player);
	}

	private void tick() {
		if (finished) {
			return;
		}
		ticks++;
		Optional<Kingdom> kingdom = Founding.founded(CivServer.get(context.level().getServer()).state(), capital.key());
		if (foundedAt < 0 && kingdom.isPresent()) {
			foundedAt = ticks;
		}
		List<CitizenEntity> bodies = bodies();
		if (bodies.size() >= MIN_BODIES) {
			Set<Integer> citizens = new HashSet<>();
			if (bodies.stream().anyMatch(body -> !citizens.add(body.citizenId()))) {
				finish("FAIL", "a citizen has two bodies");
			} else {
				finish("PASS", bodies.size() + " bodies in " + kingdom.orElseThrow().name + ", founded at tick " + foundedAt
					+ ", alive at tick " + ticks);
			}
		} else if (foundedAt < 0 ? ticks > MAX_FOUNDING_TICKS : ticks > foundedAt + MAX_TICKS) {
			finish("FAIL", bodies.size() + " bodies at tick " + ticks + ", founded at tick " + foundedAt
				+ ", entities loaded at the bell: "
				+ context.level().areEntitiesLoaded(ChunkPos.pack(new BlockPos(capital.x(), 0, capital.z()))));
		}
	}

	private List<CitizenEntity> bodies() {
		AABB area = AABB.ofSize(new Vec3(capital.x(), capital.surfaceY(), capital.z()),
			2 * REACH, 2 * REACH, 2 * REACH);
		return context.level().getEntities(EntityTypeTest.forClass(CitizenEntity.class), area, CitizenEntity::isAlive);
	}

	private void finish(String result, String text) {
		finished = true;
		context.report().add(result + " " + NAME + ": " + text);
		done.run();
	}
}
