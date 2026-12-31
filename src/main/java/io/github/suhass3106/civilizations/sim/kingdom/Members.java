package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class Members {
	public static final long INVITATION_TICKS = Time.DAY;
	public static final String COUNCIL = "council";
	public static final String MONARCHY = "monarchy";

	private Members() {
	}

	public static List<Member> of(CivWorldState state, int kingdomId) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		if (kingdom.isEmpty()) {
			return List.of();
		}
		Map<PlayerRef, Member> byPlayer = new LinkedHashMap<>();
		for (PlayerRef ruler : kingdom.get().rulers) {
			long seen = kingdom.get().memberLastSeen.getOrDefault(ruler, 0L);
			byPlayer.put(ruler, new Member(ruler, Role.RULER, seen));
		}
		for (Appointment app : state.military.appointments) {
			if (app.kingdomId() == kingdomId && !byPlayer.containsKey(app.player())) {
				long seen = kingdom.get().memberLastSeen.getOrDefault(app.player(), 0L);
				byPlayer.put(app.player(), new Member(app.player(), app.role(), seen));
			}
		}
		return new ArrayList<>(byPlayer.values());
	}

	public static List<PlayerRef> players(CivWorldState state, Kingdom kingdom) {
		return Stream.concat(kingdom.rulers.stream(), state.military.appointments.stream()
			.filter(appointment -> appointment.kingdomId() == kingdom.id).map(Appointment::player)).distinct().toList();
	}

	public static void tell(CivWorldState state, Kingdom kingdom, long tick, String event, List<String> words) {
		players(state, kingdom).forEach(player ->
			kingdom.pendingNotices.add(new NewsNotice(player, tick, event, words).text()));
	}

	public static boolean isMember(CivWorldState state, int kingdomId, PlayerRef player) {
		return Roles.of(state, kingdomId, player) != Role.NONE;
	}

	public static boolean invite(CivWorldState state, int kingdomId, PlayerRef giver, PlayerRef target, long tick) {
		if (!Rights.has(state, kingdomId, giver, Right.INVITE)) {
			return false;
		}
		if (Roles.kingdomOf(state, target).isPresent()) {
			return false;
		}
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		if (kingdom.isEmpty()) {
			return false;
		}
		kingdom.get().invitations.put(target, tick + INVITATION_TICKS);
		return true;
	}

	public static boolean accept(CivWorldState state, int kingdomId, PlayerRef player, long tick, long nowMillis) {
		if (Roles.kingdomOf(state, player).isPresent()) {
			return false;
		}
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		if (kingdom.isEmpty()) {
			return false;
		}
		Long expires = kingdom.get().invitations.remove(player);
		if (expires == null || tick > expires) {
			return false;
		}
		Roles.appoint(state, new Appointment(kingdomId, player, Role.MEMBER, Optional.empty()));
		kingdom.get().memberLastSeen.put(player, nowMillis);
		if (!kingdom.get().rulerDecidesAlone && MONARCHY.equals(kingdom.get().governance)
				&& of(state, kingdomId).size() >= 2) {
			kingdom.get().governance = COUNCIL;
		}
		return true;
	}

	public static boolean leave(CivWorldState state, int kingdomId, PlayerRef player) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		if (kingdom.isEmpty() || !isMember(state, kingdomId, player)) {
			return false;
		}
		Kingdom k = kingdom.get();
		boolean wasRuler = k.rulers.remove(player);
		Roles.dismiss(state, player);
		k.memberLastSeen.remove(player);
		if (wasRuler && k.rulers.isEmpty()) {
			List<Member> remaining = of(state, kingdomId);
			remaining.stream()
				.sorted(Comparator.comparing((Member m) -> m.role(), Comparator.reverseOrder()))
				.findFirst()
				.ifPresent(heir -> {
					Roles.dismiss(state, heir.player());
					k.rulers.add(heir.player());
				});
		}
		return true;
	}

	public static boolean remove(CivWorldState state, int kingdomId, PlayerRef giver, PlayerRef target) {
		if (!Rights.has(state, kingdomId, giver, Right.ROLES) || giver.equals(target)) {
			return false;
		}
		if (Roles.of(state, kingdomId, target) == Role.RULER) {
			return false;
		}
		return leave(state, kingdomId, target);
	}

	public static void touchOnline(CivWorldState state, PlayerRef player, long nowMillis) {
		Roles.kingdomOf(state, player).ifPresent(k -> k.memberLastSeen.put(player, nowMillis));
	}
}
