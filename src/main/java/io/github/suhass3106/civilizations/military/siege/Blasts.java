package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftSounds;
import io.github.suhass3106.civilizations.military.siege.HitsInPeace.Broken;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.BlockStrain;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Queue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Blasts {
	public static final double LARGEST_RADIUS = 3;
	public static final int MOST_BLOCKS = 40;
	public static final int MAX_WEAPON_BLOCKS = 80;
	private static final double STEERED_RADIUS = 4;
	public static final int BLASTS_IN_A_TICK = 2;
	public static final int BLOCKS_IN_A_TICK = BLASTS_IN_A_TICK * MOST_BLOCKS;
	private static final int TICKS_BETWEEN_FORGETTING = 200;
	private static final double GATE_MARGIN = 0.5;
	private static final Blast CRUSH = new Blast(0.1, 0, 0);
	private static final WeightedList<ExplosionParticleInfo> DUST = WeightedList.<ExplosionParticleInfo>builder()
		.add(new ExplosionParticleInfo(ParticleTypes.POOF, 0.5F, 1))
		.add(new ExplosionParticleInfo(ParticleTypes.SMOKE, 1, 1)).build();
	private static final Queue<Request> WAITING = new ArrayDeque<>();
	private static final Map<ResourceKey<Level>, BlockStrain> STRAINS = new HashMap<>();

	private record Request(ServerLevel level, Vec3 place, Blast blast, Entity shooter, OptionalInt kingdomId) {
	}

	private record Target(BlockPos pos, double distance, Optional<Structure> structure) {
		double strength(BlockState state) {
			return state.getBlock().getExplosionResistance() * structure.map(Structure::strength).orElse(1.0);
		}
	}

	private Blasts() {
	}

	public static void register() {
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			tick();
			long now = server.overworld().getGameTime();
			if (now % TICKS_BETWEEN_FORGETTING == 0) {
				STRAINS.values().forEach(strain -> strain.forget(now));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			WAITING.clear();
			STRAINS.clear();
			HitsInPeace.clear();
		});
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (world instanceof ServerLevel level) {
				strain(level).clear(Positions.toPos(pos));
			}
		});
	}

	private static BlockStrain strain(ServerLevel level) {
		return STRAINS.computeIfAbsent(level.dimension(), dimension -> new BlockStrain());
	}

	public static void explode(ServerLevel level, Vec3 place, Blast blast, Entity shooter) {
		WAITING.add(new Request(level, place, blast, shooter, OptionalInt.empty()));
	}

	public static void explode(ServerLevel level, Vec3 place, Blast blast, int kingdomId) {
		WAITING.add(new Request(level, place, blast, null, OptionalInt.of(kingdomId)));
	}

	public static void flushForTest() {
		while (!WAITING.isEmpty()) {
			run(WAITING.poll());
		}
	}

	static void tick() {
		int left = BLASTS_IN_A_TICK;
		while (!WAITING.isEmpty() && left >= share(WAITING.peek().blast())) {
			Request next = WAITING.poll();
			left -= share(next.blast());
			run(next);
		}
	}

	private static boolean isLarge(Blast blast) {
		return blast.maxBlocks() > MOST_BLOCKS;
	}

	private static int share(Blast blast) {
		return isLarge(blast) ? BLASTS_IN_A_TICK : 1;
	}

	private static double radius(Blast blast) {
		return Math.min(blast.blockRadius(), isLarge(blast) ? STEERED_RADIUS : LARGEST_RADIUS);
	}

	private static void run(Request request) {
		Vec3 place = request.place();
		request.level().explode(request.shooter(), Explosion.getDefaultDamageSource(request.level(), request.shooter()),
			null, place.x, place.y, place.z, (float) request.blast().power(), false, Level.ExplosionInteraction.NONE,
			ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, DUST,
			BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EMPTY));
		CraftSounds.explosion(request.level(), place, request.blast().power());
		CivServer civ = CivServer.get(request.level().getServer());
		OptionalInt attacker = request.kingdomId().isPresent() ? request.kingdomId()
			: Attackers.kingdom(civ.state(), request.shooter());
		attacker.ifPresent(kingdomId -> hitTheGate(request, civ, kingdomId));
		breakBlocks(request, civ, attacker);
	}

	private static void hitTheGate(Request request, CivServer civ, int kingdomId) {
		Vec3d place = new Vec3d(request.place().x, request.place().y, request.place().z);
		if (request.level() == request.level().getServer().overworld() && request.blast().maxBlocks() > 0
				&& RailMaintenance.hit(civ.state(), kingdomId, place, radius(request.blast()))) {
			civ.markDirty();
		}
		Gates.enemyNear(civ.state(), kingdomId, place, request.blast().blockRadius() + GATE_MARGIN).ifPresent(gate -> {
			Gates.damage(civ.state(), gate.id(), Bombardment.damage(request.blast()));
			civ.markDirty();
		});
	}

	private static void breakBlocks(Request request, CivServer civ, OptionalInt kingdomId) {
		BlockPos centre = BlockPos.containing(request.place());
		Optional<Village> village = townAt(request.level(), civ, Positions.toPos(centre));
		if (!mayBreakInPeace(request.shooter()) && !isAtWar(civ.state(), village, kingdomId)) {
			return;
		}
		int reach = (int) Math.ceil(radius(request.blast()));
		List<Structure> structures = village
			.map(v -> Structures.near(request.level(), v, Positions.toPos(centre), reach))
			.orElse(List.of());
		Map<StructureId, Structure> hit = new HashMap<>();
		int most = Math.min(request.blast().maxBlocks(), MAX_WEAPON_BLOCKS);
		List<Target> targets = most > 0 ? targets(request, centre, structures) : List.of();
		List<Target> broken = targets.stream().filter(target -> breaks(request, target)).limit(most).toList();
		for (Target target : broken) {
			request.level().destroyBlock(target.pos(), false, request.shooter());
			target.structure().ifPresent(structure -> hit.put(structure.id(), structure));
		}
		hit.values().forEach(structure -> damage(civ, structure, request.blast()));
		village.filter(v -> !targets.isEmpty())
			.ifPresent(v -> HitsInPeace.report(request.level(), civ, new Broken(v, request.shooter(), broken.size(), true)));
	}

	private static Optional<Village> townAt(ServerLevel level, CivServer civ, Pos pos) {
		return level.dimension() == Level.OVERWORLD ? Villages.containing(civ.state(), pos) : Optional.empty();
	}

	private static boolean breaks(Request request, Target target) {
		BlockState state = request.level().getBlockState(target.pos());
		double radius = radius(request.blast());
		return Structures.mayBreak(state) && strain(request.level()).hit(Positions.toPos(target.pos()),
			BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), target.strength(state),
			BlockStrain.force(request.blast().power(), radius, target.distance()), request.level().getGameTime());
	}

	public static void crush(ServerLevel level, List<BlockPos> blocks, Entity vehicle, OptionalInt kingdomId,
			boolean isDrivenByAPlayer) {
		CivServer civ = CivServer.get(level.getServer());
		Map<StructureId, Structure> hit = new HashMap<>();
		Map<Village, Integer> towns = new IdentityHashMap<>();
		for (BlockPos block : blocks) {
			Pos pos = Positions.toPos(block);
			Optional<Village> village = townAt(level, civ, pos);
			boolean isFree = isDrivenByAPlayer && (village.isEmpty() || mayBreakInPeace(vehicle));
			if (!isFree && !isAtWar(civ.state(), village, kingdomId)) {
				continue;
			}
			Optional<Structure> structure = village.flatMap(v -> structureAt(Structures.near(level, v, pos, 0), pos));
			if (structure.isPresent() || CivilizationsMod.CONFIG.siegeBreaksOtherBlocks()) {
				level.destroyBlock(block, false, vehicle);
				structure.ifPresent(s -> hit.put(s.id(), s));
				village.ifPresent(v -> towns.merge(v, 1, Integer::sum));
			}
		}
		hit.values().forEach(structure -> damage(civ, structure, CRUSH));
		towns.forEach((town, count) -> HitsInPeace.report(level, civ, new Broken(town, vehicle, count, false)));
	}

	public static boolean mayBreakInPeace(Entity shooter) {
		return CivilizationsMod.CONFIG.vehiclesBreakBlocksInPeace()
			&& (shooter instanceof ServerPlayer || shooter instanceof CraftBody);
	}

	private static boolean isAtWar(CivWorldState state, Optional<Village> village, OptionalInt kingdomId) {
		if (kingdomId.isEmpty()) {
			return false;
		}
		int attacker = kingdomId.getAsInt();
		return village.isPresent()
			? Kingdoms.of(state, village.get().id).filter(owner -> Wars.atWar(state, owner.id, attacker)).isPresent()
			: state.kingdoms.stream().anyMatch(other -> Wars.atWar(state, other.id, attacker));
	}

	private static List<Target> targets(Request request, BlockPos centre, List<Structure> structures) {
		double radius = radius(request.blast());
		int reach = (int) Math.ceil(radius);
		return BlockPos.betweenClosedStream(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach))
			.filter(pos -> Vec3.atCenterOf(pos).distanceTo(request.place()) <= radius)
			.filter(pos -> Structures.mayBreak(request.level().getBlockState(pos)))
			.map(BlockPos::immutable)
			.map(pos -> new Target(pos, Vec3.atCenterOf(pos).distanceTo(request.place()),
				structureAt(structures, Positions.toPos(pos))))
			.filter(target -> target.structure().isPresent() || CivilizationsMod.CONFIG.siegeBreaksOtherBlocks())
			.sorted(Comparator.comparingDouble(Target::distance).thenComparing(Target::pos))
			.toList();
	}

	private static Optional<Structure> structureAt(List<Structure> structures, Pos pos) {
		return structures.stream().filter(structure -> structure.contains(pos)).findFirst();
	}

	private static void damage(CivServer civ, Structure structure, Blast blast) {
		structure.damage(civ.state(), Bombardment.damage(blast));
		StructureDamage damage = civ.state().military.records.siegeDamage.structures.get(structure.id());
		if (damage != null && damage.shown() == Stage.WHOLE) {
			StructureHealth.show(civ.state(), damage, Stage.DAMAGED);
		}
		civ.markDirty();
	}
}
