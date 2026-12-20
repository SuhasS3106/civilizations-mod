package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class HeroGameTest {
	private static final BlockPos CENTRE = new BlockPos(2, 1, 2);
	private static final int FAR = 1000;

	private static Village village(GameTestHelper context) {
		BlockPos bell = context.absolutePos(CENTRE);
		Village village = new Village(9200, "Hero village", new Pos(bell.getX(), bell.getY(), bell.getZ()), 1L);
		village.buildRadius = 40;
		TestKingdoms.npc(CivServer.get(context.getLevel().getServer()).state(), village);
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		TestKingdoms.remove(CivServer.get(context.getLevel().getServer()).state(), village);
	}

	private static ServerPlayer hero(GameTestHelper context, Vec3 position) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(position);
		player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 1200));
		return player;
	}

	@GameTest(setupTicks = 0)
	public void heroEffectMakesPlayerEligible(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		Village village = village(context);
		try {
			ServerPlayer player = hero(context, Vec3.atBottomCenterOf(context.absolutePos(CENTRE)));
			HeroWatcher.markIfHero(civ, player);
			PlayerRef ref = new PlayerRef(player.getUUID());
			Kingdom kingdom = Kingdoms.of(civ.state(), village.id).orElseThrow();
			context.assertTrue(kingdom.heroes.contains(ref), "the player is a hero");
			context.assertTrue(Reputation.eligible(kingdom, ref, civ.config()), "the hero is eligible");
			context.assertValueEqual(kingdom.reputation.getOrDefault(ref, 0), 0, "reputation");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void heroOutsideVillageIsIgnored(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		Village village = village(context);
		try {
			ServerPlayer player = hero(context, Vec3.atBottomCenterOf(context.absolutePos(CENTRE).offset(FAR, 0, FAR)));
			HeroWatcher.markIfHero(civ, player);
			Kingdom kingdom = Kingdoms.of(civ.state(), village.id).orElseThrow();
			context.assertTrue(kingdom.heroes.isEmpty(), "no hero");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void heroInOtherDimensionIsIgnored(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		Village village = village(context);
		try {
			ServerPlayer player = hero(context, Vec3.atBottomCenterOf(context.absolutePos(CENTRE)));
			ServerLevel nether = context.getLevel().getServer().getLevel(Level.NETHER);
			player.teleportTo(nether, player.getX(), player.getY(), player.getZ(), Set.of(), 0.0f, 0.0f, false);
			context.assertTrue(player.level().dimension() == Level.NETHER, "the player is in the nether");
			HeroWatcher.markIfHero(civ, player);
			Kingdom kingdom = Kingdoms.of(civ.state(), village.id).orElseThrow();
			context.assertTrue(kingdom.heroes.isEmpty(), "no hero");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void raidVictoryOnlyOnce(GameTestHelper context) {
		Village village = village(context);
		try {
			RaidOutcomes.victory(context.getLevel(), context.absolutePos(CENTRE));
			double first = village.approval.events().get("raid_defended").amount();
			RaidOutcomes.victory(context.getLevel(), context.absolutePos(CENTRE));
			context.assertValueEqual(village.approval.events().size(), 1, "event count");
			context.assertValueEqual(village.approval.events().get("raid_defended").amount(), first, "event amount");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}
}
