package io.github.suhass3106.civilizations.military.bench;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.bench.TickSections.Section;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class BenchScript {
	public enum Scene {
		BODIES, BLASTS, CITIZENS
	}

	public static final double HALF_LENGTH = 28.0;
	private static final double HALF_DEPTH = 16.0;
	private static final double REACH = 2.0;
	private static final double REPLACEMENT_DISTANCE = 3.0;
	private static final double START_DISTANCE = 11.5;
	private static final int GROUND_SEARCH = 16;
	private static final int HIT_INTERVAL = 20;
	private static final int SHOT_INTERVAL = 40;
	private static final int SHIELD_TICKS = 20;
	private static final int BLAST_INTERVAL = 10;
	private static final float BLAST_RADIUS = 3.0F;
	private static final int RAYS = 20;
	private static final double RAY_LENGTH = 6.0;
	private static final double RAY_HEIGHT = 1.4;
	private static final float RAY_MARGIN = 0.3F;

	private final ServerLevel level;
	private final Vec3 centre;
	private final Scene scene;
	private final TickSections sections;
	private final AttackLog log;
	private final List<BenchPlace> places;
	private final BenchFighter[] fighters;
	private int tick;
	private int replaced;
	private int fewestLiving = Integer.MAX_VALUE;
	private long lastExplodeNs;
	private long lastRaysNs;

	public BenchScript(ServerLevel level, Vec3 centre, int size, Scene scene, TickSections sections, AttackLog log) {
		this.level = level;
		this.centre = centre;
		this.scene = scene;
		this.sections = sections;
		this.log = log;
		places = BenchPlace.battle(size);
		fighters = new BenchFighter[places.size()];
	}

	public void start() {
		for (int i = 0; i < fighters.length; i++) {
			spawn(i, places.get(i).archer() ? 0 : START_DISTANCE);
		}
	}

	public void tick() {
		tick++;
		lastExplodeNs = 0;
		lastRaysNs = 0;
		sections.time(Section.THINKING, this::replaceTheDead);
		fewestLiving = Math.min(fewestLiving, living());
		for (int i = 0; i < fighters.length; i++) {
			act(i);
		}
		if (scene == Scene.BLASTS) {
			sections.time(Section.BLASTS, this::blastsAndRays);
		}
	}

	public void stop() {
		for (BenchFighter fighter : fighters) {
			fighter.leave();
		}
		level.getEntitiesOfClass(SoldierArrow.class, area()).forEach(Entity::discard);
	}

	public int size() {
		return fighters.length;
	}

	public int fewestLiving() {
		return fewestLiving;
	}

	private int living() {
		int living = 0;
		for (BenchFighter fighter : fighters) {
			LivingEntity body = fighter.body();
			living += body.isAlive() && level.getEntity(body.getId()) == body ? 1 : 0;
		}
		return living;
	}

	public int replaced() {
		return replaced;
	}

	public long lastExplodeNs() {
		return lastExplodeNs;
	}

	public long lastRaysNs() {
		return lastRaysNs;
	}

	public int arrows() {
		return level.getEntitiesOfClass(SoldierArrow.class, area()).size();
	}

	private AABB area() {
		return AABB.ofSize(centre, HALF_DEPTH * 4, HALF_DEPTH * 2, HALF_LENGTH * 3);
	}

	private Vec3 place(int index, double behind) {
		BenchPlace place = places.get(index);
		return centre.add(place.x() + Math.signum(place.x()) * behind, 0, place.z());
	}

	private Vec3 onGround(Vec3 at) {
		Vec3 spot = at;
		for (int i = 0; i < GROUND_SEARCH && !free(spot); i++) {
			spot = spot.add(0, 1, 0);
		}
		for (int i = 0; i < GROUND_SEARCH && free(spot.add(0, -1, 0)); i++) {
			spot = spot.add(0, -1, 0);
		}
		return spot;
	}

	private boolean free(Vec3 at) {
		return level.noBlockCollision(null, CivEntities.SOLDIER.getDimensions().makeBoundingBox(at));
	}

	private void spawn(int index, double behind) {
		BenchPlace place = places.get(index);
		BenchFighter fighter = scene == Scene.CITIZENS
			? new BenchCitizen(level, place, sections, log)
			: new BenchSoldier(level, place, sections, log);
		LivingEntity body = fighter.body();
		body.setPos(onGround(place(index, behind)));
		body.setYRot(place.x() < 0 ? -90 : 90);
		level.addFreshEntity(body);
		fighters[index] = fighter;
	}

	private void replaceTheDead() {
		for (int i = 0; i < fighters.length; i++) {
			if (!fighters[i].body().isAlive()) {
				replaced++;
				spawn(i, places.get(i).archer() ? 0 : REPLACEMENT_DISTANCE);
			}
		}
	}

	private void act(int index) {
		BenchPlace place = places.get(index);
		BenchFighter fighter = fighters[index];
		LivingEntity target = fighters[place.target()].body();
		sections.time(Section.THINKING, () -> {
			fighter.goTo(place(index, 0));
			if (place.shield()) {
				fighter.guard((tick + index) / SHIELD_TICKS % 2 == 0);
			}
		});
		if (place.archer()) {
			if ((tick + index) % SHOT_INTERVAL == 0) {
				sections.time(Section.HITS, () -> fighter.shootAt(level, target));
			}
		} else if ((tick + index) % HIT_INTERVAL == 0 && target.isAlive()
				&& fighter.body().distanceTo(target) < REACH) {
			sections.time(Section.HITS, () -> fighter.strike(level, target));
		}
	}

	private void blastsAndRays() {
		if (tick % BLAST_INTERVAL == 0) {
			long start = System.nanoTime();
			Vec3 at = centre.add(0, 0.5, (level.getRandom().nextDouble() * 2 - 1) * HALF_LENGTH / 2);
			level.explode(null, at.x, at.y, at.z, BLAST_RADIUS, Level.ExplosionInteraction.NONE);
			lastExplodeNs = System.nanoTime() - start;
		}
		long rayStart = System.nanoTime();
		for (int i = 0; i < RAYS; i++) {
			ray(centre.add(-RAY_LENGTH / 2, RAY_HEIGHT, (i - RAYS / 2.0) * HALF_LENGTH / RAYS));
		}
		lastRaysNs = System.nanoTime() - rayStart;
	}

	private void ray(Vec3 from) {
		Vec3 to = level.clip(new ClipContext(from, from.add(RAY_LENGTH, 0, 0), ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, CollisionContext.empty())).getLocation();
		ProjectileUtil.getEntityHitResult(level, fighters[0].body(), from, to, new AABB(from, to).inflate(1.0),
			Entity::isPickable, RAY_MARGIN);
	}
}
