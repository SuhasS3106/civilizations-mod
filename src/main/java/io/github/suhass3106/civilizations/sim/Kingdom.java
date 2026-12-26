package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.military.Role;
import java.util.EnumMap;
import java.util.EnumSet;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class Kingdom {
	public final int id;
	public final List<PlayerRef> rulers = new ArrayList<>();
	public String governance = "monarchy";
	public String era = EraType.START;
	public final List<Integer> villageIds = new ArrayList<>();
	public String name = "";
	public int colour;
	public Banner banner = Banner.EMPTY;
	public Integer npcKingId;
	public int capitalId;
	public long crownedDay;
	public String siteCell;
	public final Map<PlayerRef, Integer> reputation = new HashMap<>();
	public final Map<PlayerRef, Long> lastContact = new HashMap<>();
	public final Set<PlayerRef> heroes = new HashSet<>();
	public final Set<PlayerRef> exiles = new HashSet<>();
	public Personality personality = Personality.DEFENSIVE;
	public long lastFlagDay = Long.MIN_VALUE / 2;
	public int annexations;
	public final Set<String> heldCells = new HashSet<>();
	public int unrestDays;
	public final List<String> pendingNotices = new ArrayList<>();
	public final Map<Integer, Integer> relations = new HashMap<>();
	public final Map<Integer, Map<String, Integer>> relationEvents = new HashMap<>();
	public final Map<Role, Set<Right>> roleRights = new EnumMap<>(Role.class);
	public final Map<PlayerRef, Long> memberLastSeen = new HashMap<>();
	public final Map<PlayerRef, Long> invitations = new HashMap<>();
	public boolean rulerDecidesAlone;
	public long offlineGraceUntil;

	public Kingdom(int id) {
		this.id = id;
	}

	public boolean playerRuled() {
		return !rulers.isEmpty();
	}

	public Kingdom copy() {
		Kingdom k = new Kingdom(id);
		k.rulers.addAll(rulers);
		k.governance = governance;
		k.era = era;
		k.villageIds.addAll(villageIds);
		k.name = name;
		k.colour = colour;
		k.banner = banner;
		k.npcKingId = npcKingId;
		k.capitalId = capitalId;
		k.crownedDay = crownedDay;
		k.siteCell = siteCell;
		k.reputation.putAll(reputation);
		k.lastContact.putAll(lastContact);
		k.heroes.addAll(heroes);
		k.exiles.addAll(exiles);
		k.personality = personality;
		k.lastFlagDay = lastFlagDay;
		k.annexations = annexations;
		k.heldCells.addAll(heldCells);
		k.unrestDays = unrestDays;
		k.pendingNotices.addAll(pendingNotices);
		k.relations.putAll(relations);
		relationEvents.forEach((id, events) -> k.relationEvents.put(id, new HashMap<>(events)));
		roleRights.forEach((role, rights) -> k.roleRights.put(role, rights.isEmpty() ? EnumSet.noneOf(Right.class) : EnumSet.copyOf(rights)));
		k.memberLastSeen.putAll(memberLastSeen);
		k.invitations.putAll(invitations);
		k.rulerDecidesAlone = rulerDecidesAlone;
		k.offlineGraceUntil = offlineGraceUntil;
		return k;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Kingdom k
			&& id == k.id
			&& rulers.equals(k.rulers)
			&& governance.equals(k.governance)
			&& era.equals(k.era)
			&& villageIds.equals(k.villageIds)
			&& name.equals(k.name)
			&& colour == k.colour
			&& Objects.equals(banner, k.banner)
			&& Objects.equals(npcKingId, k.npcKingId)
			&& capitalId == k.capitalId
			&& crownedDay == k.crownedDay
			&& Objects.equals(siteCell, k.siteCell)
			&& reputation.equals(k.reputation)
			&& lastContact.equals(k.lastContact)
			&& heroes.equals(k.heroes)
			&& exiles.equals(k.exiles)
			&& personality == k.personality
			&& lastFlagDay == k.lastFlagDay
			&& annexations == k.annexations
			&& heldCells.equals(k.heldCells)
			&& unrestDays == k.unrestDays
			&& pendingNotices.equals(k.pendingNotices)
			&& relations.equals(k.relations)
			&& relationEvents.equals(k.relationEvents)
			&& roleRights.equals(k.roleRights)
			&& memberLastSeen.equals(k.memberLastSeen)
			&& invitations.equals(k.invitations)
			&& rulerDecidesAlone == k.rulerDecidesAlone
			&& offlineGraceUntil == k.offlineGraceUntil;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, rulers, governance, era, villageIds, name, colour, banner, npcKingId, capitalId,
			crownedDay, siteCell, reputation, lastContact, heroes, exiles, personality, relations, relationEvents, lastFlagDay, annexations, heldCells, unrestDays, pendingNotices, roleRights, memberLastSeen, invitations, rulerDecidesAlone, offlineGraceUntil);
	}
}
