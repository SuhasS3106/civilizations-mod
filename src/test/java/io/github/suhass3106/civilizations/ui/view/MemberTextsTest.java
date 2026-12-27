package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.VoteRow;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MemberTextsTest {
	private static final Path JAVA = Path.of("src");
	private static final Path LANG = Path.of("src/main/resources/assets/civilizations/lang/en_us.json");
	private static final Pattern PREFIXED = Pattern.compile("(TEXT|VOTE) \\+ \"([a-z_.]+[a-z])\"");
	private static final Map<String, List<String>> SOURCES = Map.of(
		"client", List.of("screen/section/MembersSection.java"), "main", List.of("realm/MemberActions.java"));

	private static Stream<String> prefixed(Path file) throws IOException {
		return PREFIXED.matcher(Files.readString(file)).results()
			.map(match -> "civilizations." + (match.group(1).equals("TEXT") ? "member." : "vote.") + match.group(2));
	}

	private static Path source(String part, String file) {
		String root = part.equals("client") ? "client/java/io/github/suhass3106/civilizations/client/"
			: "main/java/io/github/suhass3106/civilizations/";
		return JAVA.resolve(root + file);
	}

	private static Stream<String> named(String prefix, Enum<?>[] values) {
		return Stream.of(values).map(value -> prefix + value.name().toLowerCase(Locale.ROOT));
	}

	@Test
	void eachTextHasATranslation() throws IOException {
		Set<String> keys = new TreeSet<>();
		for (Map.Entry<String, List<String>> part : SOURCES.entrySet()) {
			for (String file : part.getValue()) {
				prefixed(source(part.getKey(), file)).forEach(keys::add);
			}
		}
		named("civilizations.right.", Right.values()).forEach(keys::add);
		named("civilizations.vote.subject.", Vote.Subject.values()).forEach(keys::add);
		named("civilizations.vote.propose.", Vote.Subject.values()).forEach(keys::add);
		named("civilizations.vote.", Ballot.values()).forEach(keys::add);
		named("civilizations.role.", Role.values()).filter(key -> !key.endsWith(".none")).forEach(keys::add);
		Stream.of("not_a_member", "already_at_war", "no_war", "duplicate_vote", "ruler_only")
			.map(reason -> "civilizations.vote.refused." + reason).forEach(keys::add);
		Stream.of("none", "craft", "ready", "sleeps", "put", "wake", "refused.no_right", "refused.at_war",
			"refused.in_use", "refused.in_reserve", "refused.not_in_reserve")
			.map(key -> "civilizations.reserve." + key).forEach(keys::add);
		Stream.of("member.page.members", "member.page.rights", "member.page.reserve", "member.title",
			"member.join", "member.toast", "vote.toast", "section.members").map(key -> "civilizations." + key).forEach(keys::add);
		JsonObject lang = JsonParser.parseString(Files.readString(LANG)).getAsJsonObject();
		assertEquals(List.of(), keys.stream().filter(key -> !lang.has(key)).toList());
	}

	private static Optional<MemberSheet> sheet(VoteRow... votes) {
		return Optional.of(new MemberSheet(1, "Arden", "medieval", new UUID(0, 1), Role.MEMBER, Set.of(), false,
			List.of(), List.of(votes), new EnumMap<>(Role.class), List.of(), List.of(), List.of()));
	}

	private static VoteRow vote(int id, Optional<Ballot> mine) {
		return new VoteRow(id, Vote.Subject.WAR, "Brenn", 24, 1, 0, mine);
	}

	@Test
	void onlyANewVoteOfOthersIsNews() {
		VoteRow open = vote(1, Optional.empty());
		assertEquals(List.of(open), MemberNews.newVotes(Optional.empty(), sheet(open)));
		assertEquals(List.of(), MemberNews.newVotes(sheet(open), sheet(open)));
		assertEquals(List.of(), MemberNews.newVotes(sheet(), sheet(vote(2, Optional.of(Ballot.YES)))));
	}
}
