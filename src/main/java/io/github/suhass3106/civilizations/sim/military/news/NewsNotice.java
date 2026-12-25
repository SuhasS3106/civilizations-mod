package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record NewsNotice(PlayerRef player, long tick, String event, List<String> words) {
	private static final String PREFIX = "news";
	private static final String GAP = "\n";
	private static final int FIRST_WORD = 4;

	public NewsNotice {
		words = List.copyOf(words);
	}

	public String text() {
		List<String> parts = new ArrayList<>(List.of(PREFIX, player.id().toString(), Long.toString(tick), event));
		words.forEach(word -> parts.add(word.replace(GAP, " ")));
		return String.join(GAP, parts);
	}

	private static Optional<NewsNotice> read(String text) {
		String[] parts = text.split(GAP, -1);
		if (parts.length < FIRST_WORD || !parts[0].equals(PREFIX)) {
			return Optional.empty();
		}
		return Optional.of(new NewsNotice(new PlayerRef(UUID.fromString(parts[1])), Long.parseLong(parts[2]), parts[3],
			List.of(parts).subList(FIRST_WORD, parts.length)));
	}

	public static List<NewsNotice> take(PlayerRef player, List<String> notices) {
		List<NewsNotice> taken = new ArrayList<>();
		for (String notice : List.copyOf(notices)) {
			read(notice).filter(news -> news.player().equals(player)).ifPresent(news -> {
				taken.add(news);
				notices.remove(notice);
			});
		}
		return taken;
	}
}
