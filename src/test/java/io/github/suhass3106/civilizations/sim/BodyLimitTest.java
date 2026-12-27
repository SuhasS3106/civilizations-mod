package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class BodyLimitTest {
	private static final int LIMIT = 10;
	private static final Pos PLAYER = new Pos(0, 64, 0);

	private static List<BodyLimit.Candidate> line(int count) {
		return IntStream.range(0, count).mapToObj(i -> new BodyLimit.Candidate(i, new Pos(i, 64, 0))).toList();
	}

	private static Set<Long> keys(long from, long to) {
		return LongStream.range(from, to).boxed().collect(Collectors.toSet());
	}

	@Test
	void nearestCitizensGetBodies() {
		assertEquals(keys(0, 10), BodyLimit.select(line(40).reversed(), List.of(PLAYER), Set.of(), LIMIT));
	}

	@Test
	void bodyLimitHasAMargin() {
		Set<Long> selected = BodyLimit.select(line(40), List.of(PLAYER), Set.of(17L, 18L), LIMIT);

		Set<Long> expected = keys(0, 10);
		expected.add(17L);
		assertEquals(expected, selected);
	}

	@Test
	void twoPlayersShareBodies() {
		Set<Long> selected = BodyLimit.select(line(100), List.of(PLAYER, new Pos(99, 64, 0)), Set.of(), LIMIT);

		Set<Long> expected = keys(0, 10);
		expected.addAll(keys(90, 100));
		assertEquals(expected, selected);
	}

	@Test
	void withoutPlayersThereIsNoLimit() {
		assertEquals(keys(0, 40), BodyLimit.select(line(40), List.of(), Set.of(), LIMIT));
	}

	@Test
	void theSelectionIsTheFirstPartOfTheSortedCandidates() {
		Random random = new Random(1);
		List<BodyLimit.Candidate> candidates = IntStream.range(0, 2000).mapToObj(i -> new BodyLimit.Candidate(i,
			new Pos(random.nextInt(60), 64, random.nextInt(60)), i % 90 == 0)).toList();
		Comparator<BodyLimit.Candidate> order = Comparator.comparing(BodyLimit.Candidate::needed).reversed()
			.thenComparingLong(c -> (long) c.pos().x() * c.pos().x() + (long) c.pos().z() * c.pos().z())
			.thenComparingLong(BodyLimit.Candidate::key);
		Set<Long> expected = candidates.stream().sorted(order).limit(80).map(BodyLimit.Candidate::key)
			.collect(Collectors.toSet());
		assertEquals(expected, BodyLimit.select(candidates, List.of(new Pos(0, 64, 0)), Set.of(), 80));
	}
}
