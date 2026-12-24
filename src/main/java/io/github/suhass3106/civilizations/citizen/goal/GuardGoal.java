package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.military.SoldierDriver;
import io.github.suhass3106.civilizations.military.SoldierDriver.Post;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

public final class GuardGoal extends Goal {
	private final CitizenEntity body;
	private final SoldierDriver driver;

	public GuardGoal(CitizenEntity body) {
		this.body = body;
		driver = new SoldierDriver(body);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	public SoldierDriver driver() {
		return driver;
	}

	private Optional<Post> post() {
		return body.level() instanceof ServerLevel level
			? CivServer.get(level.getServer()).garrisons().post(body) : Optional.empty();
	}

	@Override
	public boolean canUse() {
		return body.guardsNow() && post().flatMap(post -> post.group().plan(post.squad())).isPresent();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		if (body.isSleeping()) {
			body.stopSleeping();
		}
	}

	@Override
	public void tick() {
		post().ifPresent(post -> post.group().plan(post.squad()).ifPresent(plan -> driver.tick(post, plan)));
	}

	@Override
	public void stop() {
		driver.stop();
	}
}
