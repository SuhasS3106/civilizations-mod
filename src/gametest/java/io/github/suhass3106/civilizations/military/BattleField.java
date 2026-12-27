package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.debug.DebugActions;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class BattleField {
	static final String SWORDSMAN = "civilizations:swordsman";
	static final String ARCHER = "civilizations:archer";
	private static final double SPACE = 1.5;
	private static final int ROW = 6;

	final GameTestHelper context;
	final Village home;
	final Village other;
	final Kingdom kingdom;
	final Kingdom enemy;

	BattleField(GameTestHelper context, int firstId) {
		this.context = context;
		context.assertTrue(Villages.byId(state(), firstId).isEmpty() && Villages.byId(state(), firstId + 1).isEmpty(),
			"another test uses the village id " + firstId + " or " + (firstId + 1));
		BlockPos base = context.absolutePos(new BlockPos(8, 1, 8));
		home = new Village(firstId, "Home " + firstId, new Pos(base.getX(), base.getY(), base.getZ()), 1L);
		other = new Village(firstId + 1, "Other " + firstId, new Pos(base.getX() + 4000, base.getY(), base.getZ()), 2L);
		kingdom = TestKingdoms.ruled(state(), home);
		enemy = TestKingdoms.npc(state(), other);
		TestCleanup.onFinish(context, this::forget);
	}

	ServerLevel level() {
		return context.getLevel();
	}

	CivServer civ() {
		return CivServer.get(level().getServer());
	}

	CivWorldState state() {
		return civ().state();
	}

	private void forget() {
		CivWorldState state = state();
		state.military.battles.removeIf(battle -> battle.sides.stream().flatMap(side -> side.armyIds().stream())
			.anyMatch(id -> Armies.byId(state, id).filter(this::isOurs).isPresent()));
		state.military.armies.removeIf(this::isOurs);
		state.military.wars.removeIf(war -> war.attackers.contains(kingdom.id) || war.defenders.contains(kingdom.id));
		TestKingdoms.remove(state, home);
		TestKingdoms.remove(state, other);
		civ().soldierBodies().update(civ(), level());
	}

	private boolean isOurs(Army army) {
		return army.kingdomId == kingdom.id || army.kingdomId == enemy.id;
	}

	void war() {
		Wars.declare(state(), kingdom, enemy, "test", 0);
	}

	Vec3d place(double x, double z) {
		return LevelGround.vector(context.absoluteVec(new Vec3(x, 1, z)));
	}

	Army own(String unit, int count, double x, double z) {
		return army(kingdom, home, unit, count, x, z);
	}

	Army foe(String unit, int count, double x, double z) {
		return army(enemy, other, unit, count, x, z);
	}

	private Army army(Kingdom owner, Village village, String unit, int count, double x, double z) {
		Army army = Armies.create(state(), owner.id, owner.name);
		army.homeVillageId = village.id;
		NameGenerator names = new NameGenerator(village.id);
		Squad squad = null;
		for (int i = 0; i < count; i++) {
			if (i % Squad.MAX_SOLDIERS == 0) {
				squad = Armies.addSquad(state(), army, unit, place(x, z));
			}
			Citizen citizen = DebugActions.spawnCitizen(village, null, names);
			Soldier soldier = Armies.enlist(state(), squad.id, new SoldierId(village.id, citizen.id), unit).orElseThrow();
			soldier.position = place(x + i % ROW * SPACE, z + i / ROW * SPACE);
			soldier.ammunition = 16;
		}
		return army;
	}

	Battle battle(Army first, Army second) {
		Vec3d place = place(8, 8);
		for (Army army : List.of(first, second)) {
			army.squads.forEach(squad -> squad.order =
				Order.of(Order.ATTACK, new OrderTarget.Place(place), Order.Giver.NOBODY, 0));
		}
		return Battles.start(state(), CivServer.battleRules(), first, second, place, 0);
	}

	void updateBodies() {
		civ().soldierBodies().update(civ(), level());
	}

	SoldierBody body(Soldier soldier) {
		return civ().soldierBodies().body(soldier.id)
			.orElseThrow(() -> context.assertionException("no body for " + soldier.id));
	}

	boolean hasBody(Soldier soldier) {
		return civ().soldierBodies().body(soldier.id).isPresent();
	}

	String describe(Army army) {
		StringBuilder text = new StringBuilder();
		Vec3d origin = place(0, 0);
		for (Squad squad : army.squads) {
			text.append("squad morale ").append(squad.morale).append(' ').append(squad.report).append(": ");
			for (Soldier soldier : squad.members) {
				Vec3d at = soldier.position.subtract(origin);
				text.append(String.format("[%s %.2f at %.1f %.1f %.1f %s] ", soldier.state, soldier.healthPart, at.x(), at.y(),
					at.z(), hasBody(soldier) ? body(soldier).driver().action() : "no body"));
			}
		}
		return text.toString();
	}

	static Soldier soldier(Army army, int index) {
		return soldiers(army).get(index);
	}

	static List<Soldier> soldiers(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).toList();
	}
}
