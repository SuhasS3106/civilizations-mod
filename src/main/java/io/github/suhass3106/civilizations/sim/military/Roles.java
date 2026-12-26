package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class Roles {
	public static final String NOT_THE_RULER = "not_the_ruler";
	public static final String IS_A_RULER = "is_a_ruler";
	public static final String SERVES_ANOTHER_KINGDOM = "serves_another_kingdom";
	public static final String NO_ARMY = "no_army";

	private Roles() {
	}

	public static Role of(CivWorldState state, int kingdomId, PlayerRef player) {
		if (Kingdoms.byId(state, kingdomId).filter(k -> k.rulers.contains(player)).isPresent()) {
			return Role.RULER;
		}
		return appointment(state, kingdomId, player).map(Appointment::role).orElse(Role.NONE);
	}

	public static Optional<String> refusal(CivWorldState state, int kingdomId, PlayerRef giver, PlayerRef player,
			Optional<Integer> armyId) {
		if (of(state, kingdomId, giver) != Role.RULER) {
			return Optional.of(NOT_THE_RULER);
		}
		if (Kingdoms.ruledBy(state, player).isPresent()) {
			return Optional.of(IS_A_RULER);
		}
		if (kingdomOf(state, player).filter(kingdom -> kingdom.id != kingdomId).isPresent()) {
			return Optional.of(SERVES_ANOTHER_KINGDOM);
		}
		boolean ownArmy = armyId.isEmpty() || armyId.flatMap(id -> Armies.byId(state, id))
			.filter(army -> army.kingdomId == kingdomId && !army.garrison).isPresent();
		return ownArmy ? Optional.empty() : Optional.of(NO_ARMY);
	}

	public static void appoint(CivWorldState state, Appointment appointment) {
		state.military.appointments.removeIf(a -> a.player().equals(appointment.player()));
		state.military.appointments.add(appointment);
	}

	public static void dismiss(CivWorldState state, PlayerRef player) {
		state.military.appointments.removeIf(a -> a.player().equals(player));
	}

	public static Optional<Kingdom> kingdomOf(CivWorldState state, PlayerRef player) {
		return Kingdoms.ruledBy(state, player).or(() -> state.military.appointments.stream()
			.filter(a -> a.player().equals(player))
			.findFirst()
			.flatMap(a -> Kingdoms.byId(state, a.kingdomId())));
	}

	public static boolean mayOrder(CivWorldState state, PlayerRef player, Army army) {
		if (Rights.has(state, army.kingdomId, player, Right.ORDER_ALL)) {
			return true;
		}
		if (Rights.has(state, army.kingdomId, player, Right.ORDER_OWN)) {
			return appointment(state, army.kingdomId, player)
				.flatMap(Appointment::armyId).filter(id -> id == army.id).isPresent();
		}
		return false;
	}

	private static Optional<Appointment> appointment(CivWorldState state, int kingdomId, PlayerRef player) {
		return state.military.appointments.stream()
			.filter(a -> a.kingdomId() == kingdomId && a.player().equals(player))
			.findFirst();
	}

	static void removeDeadLinks(CivWorldState state) {
		Set<Integer> kingdoms = state.kingdoms.stream().map(k -> k.id).collect(Collectors.toSet());
		Set<Integer> armies = state.military.armies.stream().map(a -> a.id).collect(Collectors.toSet());
		state.military.appointments.removeIf(a -> !kingdoms.contains(a.kingdomId()));
		state.military.appointments.replaceAll(a -> a.armyId().filter(id -> !armies.contains(id)).isEmpty() ? a
			: new Appointment(a.kingdomId(), a.player(), Role.MEMBER, Optional.empty()));
	}
}
