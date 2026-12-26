package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public final class Rights {
	private Rights() {
	}

	public static Set<Right> defaults(Role role) {
		return switch (role) {
			case RULER -> EnumSet.allOf(Right.class);
			case GENERAL -> EnumSet.of(Right.ORDER_ALL, Right.RECRUIT, Right.SUPPLIES);
			case CAPTAIN -> EnumSet.of(Right.ORDER_OWN, Right.SUPPLIES);
			case MEMBER -> EnumSet.of(Right.BUILD);
			case NONE -> EnumSet.noneOf(Right.class);
		};
	}

	public static Set<Right> forRole(Kingdom kingdom, Role role) {
		Set<Right> custom = kingdom.roleRights.get(role);
		Set<Right> effective = custom != null ? EnumSet.copyOf(custom) : defaults(role);
		if (role == Role.RULER) {
			effective.add(Right.ROLES);
			effective.add(Right.INVITE);
		}
		return effective;
	}

	public static boolean has(CivWorldState state, int kingdomId, PlayerRef player, Right right) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		if (kingdom.isEmpty()) {
			return false;
		}
		Role role = Roles.of(state, kingdomId, player);
		if (role == Role.NONE) {
			return false;
		}
		if (role == Role.RULER && Members.of(state, kingdomId).size() <= 1) {
			return true;
		}
		return forRole(kingdom.get(), role).contains(right);
	}

	public static boolean set(CivWorldState state, int kingdomId, PlayerRef giver, Role role, Right right,
			boolean allowed) {
		if (!has(state, kingdomId, giver, Right.ROLES)) {
			return false;
		}
		if (role == Role.NONE) {
			return false;
		}
		if (role == Role.RULER && !allowed && (right == Right.ROLES || right == Right.INVITE)) {
			return false;
		}
		Optional<Kingdom> kingdom = Kingdoms.byId(state, kingdomId);
		if (kingdom.isEmpty()) {
			return false;
		}
		Set<Right> current = forRole(kingdom.get(), role);
		if (allowed) {
			current.add(right);
		} else {
			current.remove(right);
		}
		kingdom.get().roleRights.put(role, current);
		return true;
	}
}
