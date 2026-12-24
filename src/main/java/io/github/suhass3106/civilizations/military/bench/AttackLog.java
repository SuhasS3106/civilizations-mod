package io.github.suhass3106.civilizations.military.bench;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

public final class AttackLog {
	private static final String HEADER =
		"tick,weapon_class,distance,ground,hit,damage,blocked,stopped_by_protection,shield";
	private static final String GROUND = "OPEN";
	private static final int PROTECTED_TICKS = 10;

	private final List<String> lines = new ArrayList<>(List.of(HEADER));

	public void attack(String weapon, double distance, LivingEntity target, Runnable attack) {
		boolean isProtected = target.invulnerableTime > PROTECTED_TICKS;
		boolean blocking = target.isBlocking();
		float before = target.getHealth();
		attack.run();
		float damage = before - target.getHealth();
		add(target.level().getGameTime(), weapon, distance, true, damage,
			blocking && !isProtected && damage == 0, isProtected && damage == 0,
			target.getOffhandItem().is(Items.SHIELD));
	}

	public void miss(long tick, String weapon, double distance) {
		add(tick, weapon, distance, false, 0, false, false, false);
	}

	private void add(long tick, String weapon, double distance, boolean hit, double damage, boolean blocked,
			boolean stoppedByProtection, boolean shield) {
		lines.add(String.format(Locale.ROOT, "%d,%s,%.2f,%s,%b,%.3f,%b,%b,%b", tick, weapon, distance, GROUND, hit, damage,
			blocked, stoppedByProtection, shield));
	}

	public int size() {
		return lines.size() - 1;
	}

	public void write(Path file) throws IOException {
		Files.createDirectories(file.getParent());
		Files.write(file, lines);
	}
}
