package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBodies;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.siege.Minefield;
import io.github.suhass3106.civilizations.sim.military.siege.Minefields;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Mines {
	private static final int INTERVAL = 10;
	private static final double LONGEST_STEP = 64;
	private static final int MARKS_FOR_THE_OWNER = 8;
	private static final double DAMAGE_FOR_EACH_POWER = 7;

	private final Map<Object, Vec3d> places = new HashMap<>();

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.overworld().getGameTime() % INTERVAL == 0) {
				CivServer civ = CivServer.get(server);
				civ.mines().step(server.overworld(), civ);
			}
		});
	}

	public void step(ServerLevel level, CivServer civ) {
		CivWorldState state = civ.state();
		if (state.military.records.minefields.isEmpty()) {
			places.clear();
			return;
		}
		MilitaryCatalog catalog = CivilizationsMod.MILITARY.catalog();
		int before = state.military.records.minefields.stream().mapToInt(Minefield::mines).sum();
		Map<Object, Vec3d> now = new HashMap<>();
		crafts(level, civ.craftBodies(), state, catalog, now);
		soldiers(level, state, now);
		players(level, state, catalog, now);
		places.clear();
		places.putAll(now);
		if (state.military.records.minefields.stream().mapToInt(Minefield::mines).sum() != before) {
			civ.markDirty();
		}
		state.military.records.minefields.forEach(field -> showSigns(level, state, field));
	}

	private void crafts(ServerLevel level, CraftBodies bodies, CivWorldState state, MilitaryCatalog catalog,
			Map<Object, Vec3d> now) {
		RandomSource random = level.getRandom();
		for (Craft craft : List.copyOf(state.military.crafts)) {
			Vec3d place = bodies.body(craft.id).map(body -> new Vec3d(body.getX(), body.getY(), body.getZ()))
				.orElse(craft.motion.position());
			Optional<Vec3d> from = moved(craft.id, place, now);
			if (!craft.stowed && from.isPresent() && Minefields.drive(state, catalog, craft, from.get(), place,
					random.nextDouble(), () -> random.nextDouble() < Wrecks.CREW_LIVES)) {
				showExplosion(level, place);
			}
		}
	}

	private void soldiers(ServerLevel level, CivWorldState state, Map<Object, Vec3d> now) {
		for (Army army : List.copyOf(state.military.armies)) {
			if (Marches.inTheNether(army) || army.isAboard()) {
				continue;
			}
			for (Squad squad : List.copyOf(army.squads)) {
				for (Soldier soldier : List.copyOf(squad.members)) {
					Optional<Vec3d> from = moved(soldier.id, soldier.position, now);
					if (from.isPresent() && Crew.craftOf(state, soldier.id).isEmpty()
							&& Minefields.walk(state, army, squad, soldier, from.get(), level.getRandom().nextDouble())) {
						showExplosion(level, soldier.position);
					}
				}
			}
		}
	}

	private void players(ServerLevel level, CivWorldState state, MilitaryCatalog catalog, Map<Object, Vec3d> now) {
		for (ServerPlayer player : List.copyOf(level.players())) {
			Vec3d place = new Vec3d(player.getX(), player.getY(), player.getZ());
			Optional<Vec3d> from = moved(player.getUUID(), place, now);
			if (from.isEmpty() || !player.onGround() || player.isCreative() || player.isSpectator()) {
				continue;
			}
			Roles.kingdomOf(state, new PlayerRef(player.getUUID()))
				.flatMap(kingdom -> Minefields.explode(state, kingdom.id, Minefields.WIDTH_OF_A_PERSON, from.get(), place,
					level.getRandom().nextDouble()))
				.flatMap(field -> catalog.weapon(field.weaponId()))
				.flatMap(mine -> mine.blast())
				.ifPresent(blast -> {
					showExplosion(level, place);
					player.hurtServer(level, level.damageSources().explosion(null, null),
						(float) (blast.power() * DAMAGE_FOR_EACH_POWER));
				});
		}
	}

	private Optional<Vec3d> moved(Object who, Vec3d place, Map<Object, Vec3d> now) {
		now.put(who, place);
		return Optional.ofNullable(places.get(who))
			.filter(from -> !from.equals(place) && place.subtract(from).horizontalLength() <= LONGEST_STEP);
	}

	private static void showExplosion(ServerLevel level, Vec3d place) {
		if (!isActive(level, place.x(), place.y(), place.z())) {
			return;
		}
		level.sendParticles(ParticleTypes.EXPLOSION, place.x(), place.y(), place.z(), 3, 0.5, 0.3, 0.5, 0);
		level.playSound(null, place.x(), place.y(), place.z(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2F, 1.1F);
	}

	private static void showSigns(ServerLevel level, CivWorldState state, Minefield field) {
		Vec3d middle = field.middle();
		if (!isActive(level, middle.x(), middle.y(), middle.z())) {
			return;
		}
		RandomSource random = level.getRandom();
		mark(level, null, field, random.nextDouble() * Math.TAU, field.radius() * Math.sqrt(random.nextDouble()));
		for (ServerPlayer player : level.players()) {
			boolean owner = Roles.kingdomOf(state, new PlayerRef(player.getUUID()))
				.filter(kingdom -> kingdom.id == field.kingdomId()).isPresent();
			for (int i = 0; owner && i < MARKS_FOR_THE_OWNER; i++) {
				mark(level, player, field, Math.TAU * i / MARKS_FOR_THE_OWNER, field.radius());
			}
		}
	}

	private static void mark(ServerLevel level, ServerPlayer onlyFor, Minefield field, double angle, double way) {
		double x = field.middle().x() + Math.cos(angle) * way;
		double z = field.middle().z() + Math.sin(angle) * way;
		if (!isActive(level, x, field.middle().y(), z)) {
			return;
		}
		double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)) + 0.1;
		if (onlyFor == null) {
			level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, 0, 0, 0, 0);
		} else {
			level.sendParticles(onlyFor, ParticleTypes.FLAME, false, false, x, y, z, 1, 0, 0, 0, 0);
		}
	}

	private static boolean isActive(ServerLevel level, double x, double y, double z) {
		return level.isPositionEntityTicking(BlockPos.containing(x, y, z));
	}
}
