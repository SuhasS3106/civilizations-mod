package io.github.suhass3106.civilizations.tools.brain;

import io.github.suhass3106.civilizations.sim.military.battle.arena.Arena;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaBrain;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaMind;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaOrder;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaResult;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaRules;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaSetup;
import io.github.suhass3106.civilizations.sim.military.brain.Brain;
import io.github.suhass3106.civilizations.sim.military.brain.BrainKind;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.brain.BrainSet;
import io.github.suhass3106.civilizations.sim.military.brain.Network;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;

public final class BrainJudge {
	public static final Path FOLDER = Path.of("src/main/resources/data/civilizations/civ_brain");
	private static final long FIRST_SEED = 5_000_000_000L;
	private static final List<Integer> FIELD_SIZES = List.of(48, 96, 160);

	public interface Contender {
		ArenaMind mind(long seed);
	}

	public record Share(int wins, int draws, int losses) {
		public double won() {
			return 100.0 * wins / (wins + draws + losses);
		}

		private Share and(Share other) {
			return new Share(wins + other.wins, draws + other.draws, losses + other.losses);
		}
	}

	private BrainJudge() {
	}

	public static BrainSet load(Path folder) {
		return BrainSet.load(name -> {
			Path file = folder.resolve(name + ".bin");
			return Files.exists(file) ? Optional.of(Files.newInputStream(file)) : Optional.empty();
		}, message -> { });
	}

	public static Contender rules() {
		return seed -> new ArenaRules(ArenaOrder.ATTACK);
	}

	public static Contender brain(BrainSet brains, BrainLevel level) {
		Brain close = brains.of(BrainKind.CLOSE, level).orElseThrow();
		Brain shooter = brains.of(BrainKind.SHOOTER, level).orElseThrow();
		return seed -> new ArenaBrain(copy(close), copy(shooter), ArenaOrder.ATTACK, seed);
	}

	private static Brain copy(Brain brain) {
		return new Brain(brain.level(), new Network(brain.network().layers(), brain.network().weights()));
	}

	public static Share judge(Contender own, Contender enemy, int setups) {
		return IntStream.range(0, setups).parallel().mapToObj(i -> bothSides(own, enemy, FIRST_SEED + i))
			.reduce(new Share(0, 0, 0), Share::and);
	}

	private static Share bothSides(Contender own, Contender enemy, long seed) {
		ArenaSetup setup = RandomBattles.equal(seed);
		int first = Arena.run(setup, own.mind(seed), enemy.mind(seed + 1), seed).winnerSide();
		int second = Arena.run(setup, enemy.mind(seed + 1), own.mind(seed), seed).winnerSide();
		return result(first, 0).and(result(second, 1));
	}

	private static Share result(int winner, int own) {
		return winner == ArenaResult.NOBODY ? new Share(0, 1, 0) : winner == own ? new Share(1, 0, 0) : new Share(0, 0, 1);
	}

	private static String line(String own, String enemy, Share share) {
		return String.format(Locale.ROOT, "| %s | %s | %.1f %% | %d | %d | %d |", own, enemy, share.won(), share.wins(),
			share.draws(), share.losses());
	}

	private static String likeTheGame(String name, Contender own, boolean archers) {
		List<ArenaResult> results = IntStream.range(0, 200)
			.mapToObj(i -> Arena.run(RandomBattles.likeTheGame(archers, i),own.mind(i), rules().mind(i), FIRST_SEED + i)).toList();
		long secondWins = IntStream.range(0, 200).filter(i -> Arena.run(RandomBattles.likeTheGame(archers, i),
			rules().mind(i), own.mind(i), FIRST_SEED + i).winnerSide() == 1).count();
		System.out.printf(Locale.ROOT, "| %s, %s | won %.2f as the second side |%n", name, archers ? "archers" : "swords",
			secondWins / 200.0);
		for (int side = 0; side < 2; side++) {
			int each = side;
			List<ArenaResult.Fate> fates = results.stream().flatMap(result -> result.fates().stream())
				.filter(fate -> fate.side() == each).toList();
			System.out.printf(Locale.ROOT, "| %s, %s | %s | %.1f shots | %.1f hits | %.1f hits on friends |%n", name,
				archers ? "archers" : "swords", side == 0 ? "own" : "enemy",
				fates.stream().mapToInt(ArenaResult.Fate::shots).sum() / 200.0,
				fates.stream().mapToInt(ArenaResult.Fate::hits).sum() / 200.0,
				fates.stream().mapToInt(ArenaResult.Fate::hitsOnFriends).sum() / 200.0);
		}
		return String.format(Locale.ROOT,
			"| %s, %s | won %.2f, lost %.2f | alive %.2f and %.2f | %.0f ticks | %.0f arrows, %.2f hit |",
			name, archers ? "archers" : "swords", results.stream().filter(result -> result.winnerSide() == 0).count() / 200.0,
			results.stream().filter(result -> result.winnerSide() == 1).count() / 200.0,
			results.stream().mapToLong(result -> result.living(0)).average().orElse(0) / 10,
			results.stream().mapToLong(result -> result.living(1)).average().orElse(0) / 10,
			results.stream().mapToInt(ArenaResult::ticks).average().orElse(0),
			results.stream().flatMap(result -> result.fates().stream()).mapToInt(ArenaResult.Fate::shots).sum() / 200.0,
			(double) results.stream().flatMap(result -> result.fates().stream()).mapToInt(ArenaResult.Fate::hits).sum()
				/ Math.max(1, results.stream().flatMap(result -> result.fates().stream()).mapToInt(ArenaResult.Fate::shots).sum()));
	}

	private static void archersAgainstSwords(String name, Contender archers, Contender swords) {
		for (int size : FIELD_SIZES) {
			IntStream.rangeClosed(4, 10).filter(count -> count % 2 == 0)
				.mapToObj(count -> archersAgainstSwords(name, archers, swords, count, size)).forEach(System.out::println);
		}
	}

	private static String archersAgainstSwords(String name, Contender archers, Contender swords, int count, int size) {
		List<ArenaResult> results = IntStream.range(0, 200).parallel()
			.mapToObj(i -> Arena.run(RandomBattles.archersAgainstSwords(count, size, i), archers.mind(i), swords.mind(i),
				FIRST_SEED + i))
			.toList();
		return String.format(Locale.ROOT,
			"| %s, field %d, 10 against %d | archers won %.2f, swords won %.2f | alive %.2f and %.2f | %.0f ticks |",
			name, size, count, results.stream().filter(result -> result.winnerSide() == 0).count() / 200.0,
			results.stream().filter(result -> result.winnerSide() == 1).count() / 200.0,
			results.stream().mapToLong(result -> result.living(0)).average().orElse(0) / 10,
			results.stream().mapToLong(result -> result.living(1)).average().orElse(0) / count,
			results.stream().mapToInt(ArenaResult::ticks).average().orElse(0));
	}

	public static void main(String[] args) throws IOException {
		BrainSet brains = load(Path.of(args[0]));
		int setups = Integer.parseInt(args[1]);
		archersAgainstSwords("Rules against rules", rules(), rules());
		for (BrainLevel level : BrainLevel.values()) {
			if (brains.of(BrainKind.CLOSE, level).isPresent()) {
				archersAgainstSwords(level.name() + " archers", brain(brains, level), rules());
				archersAgainstSwords(level.name() + " swords", rules(), brain(brains, level));
			}
		}
		for (boolean archers : List.of(true, false)) {
			System.out.println(likeTheGame("Rules", rules(), archers));
			for (BrainLevel level : BrainLevel.values()) {
				if (brains.of(BrainKind.CLOSE, level).isPresent()) {
					System.out.println(likeTheGame(level.name(), brain(brains, level), archers));
				}
			}
		}
		System.out.println(line("Rules", "Rules", judge(rules(), rules(), setups)));
		List<BrainLevel> levels = List.of(BrainLevel.values());
		for (BrainLevel level : levels) {
			if (brains.of(BrainKind.CLOSE, level).isEmpty()) {
				break;
			}
			System.out.println(line(level.name(), "Rules", judge(brain(brains, level), rules(), setups)));
			if (level.ordinal() > 0) {
				BrainLevel below = levels.get(level.ordinal() - 1);
				System.out.println(line(level.name(), below.name(), judge(brain(brains, level), brain(brains, below), setups)));
			}
		}
	}
}
