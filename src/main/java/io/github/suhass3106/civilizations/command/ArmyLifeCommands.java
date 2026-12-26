package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.position;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Pay;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.Upgrades;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftBuilding;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.MarchRoute;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.tactic.Landings;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LandRoutes;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;

final class ArmyLifeCommands {
	private static final int MOST_RECRUITS = 60;
	private static final int PERCENT = 100;

	private ArmyLifeCommands() {
	}

	static void addTo(LiteralArgumentBuilder<CommandSourceStack> army) {
		AirDropCommands.addTo(army);
		army.then(Commands.literal("recruit")
				.then(Commands.argument("unit", IdentifierArgument.id())
					.then(Commands.argument("count", IntegerArgumentType.integer(1, MOST_RECRUITS))
						.executes(ArmyLifeCommands::recruit))))
			.then(Commands.literal("upgrade")
				.then(Commands.argument("squad", IntegerArgumentType.integer(1)).executes(ArmyLifeCommands::upgrade)))
			.then(Commands.literal("build")
				.then(Commands.argument("unit", IdentifierArgument.id())
					.suggests((context, builder) -> SharedSuggestionProvider.suggest(
						CivilizationsMod.MILITARY.catalog().units().stream().filter(UnitType::isCraft).map(UnitType::id), builder))
					.executes(ArmyLifeCommands::build)))
			.then(Commands.literal("march")
				.then(Commands.argument("army", IntegerArgumentType.integer(1)).executes(ArmyLifeCommands::march)))
			.then(Commands.literal("sail")
				.then(Commands.argument("army", IntegerArgumentType.integer(1)).executes(ArmyLifeCommands::sail)))
			.then(Commands.literal("land")
				.then(Commands.argument("army", IntegerArgumentType.integer(1)).executes(ArmyLifeCommands::land)))
			.then(Commands.literal("stop")
				.then(Commands.argument("army", IntegerArgumentType.integer(1)).executes(ArmyLifeCommands::stop)))
			.then(Commands.literal("strategy")
				.then(Commands.argument("army", IntegerArgumentType.integer(1))
					.then(Commands.argument("strategy", StringArgumentType.word())
						.suggests((context, builder) ->
							SharedSuggestionProvider.suggest(CivilizationsMod.STRATEGIES.strategies().keySet(), builder))
						.executes(ArmyLifeCommands::strategy))))
			.then(Commands.literal("chest")
				.executes(ArmyLifeCommands::showChest)
				.then(Commands.literal("share")
					.then(Commands.argument("percent", IntegerArgumentType.integer(0, PERCENT))
						.executes(ArmyLifeCommands::setShare))));
	}

	private static CivServer civ(CommandContext<CommandSourceStack> context) {
		return CivServer.get(context.getSource().getServer());
	}

	private static int recruit(CommandContext<CommandSourceStack> context) {
		CivServer civ = civ(context);
		String unit = IdentifierArgument.getId(context, "unit").toString();
		int count = IntegerArgumentType.getInteger(context, "count");
		return onKingdom(context, kingdom -> {
			if (!ArmyCommands.hasRight(context.getSource(), civ.state(), kingdom.id, Right.RECRUIT)) {
				return ArmyCommands.noRight(context, Right.RECRUIT);
			}
			Optional<Village> village = nearestOwn(civ.state(), kingdom, position(context.getSource()));
			if (village.isEmpty()) {
				return fail(context, "civilizations.recruit.refused." + Recruitment.NO_KINGDOM);
			}
			return switch (Recruitment.order(civ.state(), CivilizationsMod.MILITARY.catalog(),
				CivilizationsMod.TOPICS.tree(), village.get().id, unit, count)) {
				case Recruitment.Refused refused -> fail(context, "civilizations.recruit.refused." + refused.reasonKey());
				case Recruitment.Accepted accepted -> {
					civ.markDirty();
					yield succeed(context, Component.translatable("civilizations.command.recruits", count,
						village.get().name, accepted.training().daysLeft()));
				}
			};
		});
	}

	private static int upgrade(CommandContext<CommandSourceStack> context) {
		CivServer civ = civ(context);
		int squadId = IntegerArgumentType.getInteger(context, "squad");
		return onKingdom(context, kingdom -> {
			if (!ArmyCommands.hasRight(context.getSource(), civ.state(), kingdom.id, Right.RECRUIT)) {
				return ArmyCommands.noRight(context, Right.RECRUIT);
			}
			if (Armies.ofSquad(civ.state(), squadId).filter(army -> army.kingdomId == kingdom.id).isEmpty()) {
				return fail(context, "civilizations.order.refused.other_kingdom");
			}
			Upgrades.Result result = Upgrades.order(civ.state(), CivilizationsMod.TOPICS.tree(),
				CivilizationsMod.MILITARY.catalog(), squadId);
			String key = "civilizations.upgrade." + result.name().toLowerCase(Locale.ROOT);
			if (result != Upgrades.Result.STARTED) {
				return fail(context, key);
			}
			civ.markDirty();
			return succeed(context, Component.translatable(key));
		});
	}

	private static int build(CommandContext<CommandSourceStack> context) {
		CivServer civ = civ(context);
		String unitId = IdentifierArgument.getId(context, "unit").toString();
		if (civ.debugEverything()) {
			return DebugCraftCommands.give(context, unitId);
		}
		return onKingdom(context, kingdom -> {
			if (!ArmyCommands.hasRight(context.getSource(), civ.state(), kingdom.id, Right.RECRUIT)) {
				return ArmyCommands.noRight(context, Right.RECRUIT);
			}
			Optional<String> refusal = CraftBuilding.order(civ.state(), CivilizationsMod.MILITARY.catalog(),
				CivilizationsMod.TOPICS.tree(), kingdom, unitId);
			if (refusal.isPresent()) {
				return fail(context, "civilizations.recruit.refused." + refusal.get());
			}
			civ.markDirty();
			int missing = CivilizationsMod.MILITARY.catalog().unit(unitId)
				.map(unit -> CraftBuilding.missingCrew(civ.state(), kingdom, unit)).orElse(0);
			Component name = ReadableIds.unit(unitId);
			return succeed(context, missing == 0
				? Component.translatable("civilizations.command.craft_ordered", name)
				: Component.translatable("civilizations.command.craft_ordered_without_crew", name, missing));
		});
	}

	private static Optional<Village> nearestOwn(CivWorldState state, Kingdom kingdom, Vec3d place) {
		return state.villages.stream()
			.filter(village -> kingdom.villageIds.contains(village.id))
			.min(Comparator.comparingDouble(village -> distance(village, place)));
	}

	private static double distance(Village village, Vec3d place) {
		return Math.hypot(village.centre.x() - place.x(), village.centre.z() - place.z());
	}

	private static int onArmy(CommandContext<CommandSourceStack> context, Function<Army, Integer> action) {
		int id = IntegerArgumentType.getInteger(context, "army");
		return Armies.byId(civ(context).state(), id).map(action)
			.orElseGet(() -> fail(context, "civilizations.command.no_army", id));
	}

	private static int march(CommandContext<CommandSourceStack> context) {
		return march(context, false);
	}

	private static int sail(CommandContext<CommandSourceStack> context) {
		return march(context, true);
	}

	private static int land(CommandContext<CommandSourceStack> context) {
		CivServer civ = civ(context);
		Vec3d place = position(context.getSource());
		return onArmy(context, army -> {
			Optional<Village> town = civ.state().villages.stream()
				.filter(village -> Kingdoms.of(civ.state(), village.id)
					.filter(owner -> Wars.atWar(civ.state(), army.kingdomId, owner.id)).isPresent())
				.min(Comparator.comparingDouble(village -> distance(village, place)));
			if (town.isEmpty()) {
				return fail(context, "civilizations.command.no_enemy_town");
			}
			new LandRoutes(context.getSource().getServer()).findLanding(civ.state(), army, town.get(),
				landing -> land(context, army.id, town.get(), landing));
			return 1;
		});
	}

	private static int land(CommandContext<CommandSourceStack> context, int armyId, Village town,
			Optional<Landing> landing) {
		CivServer civ = civ(context);
		Optional<String> refusal =
			Landings.begin(civ.state(), CivilizationsMod.MILITARY.catalog(), armyId, landing);
		civ.markDirty();
		return refusal.isPresent() ? fail(context, "civilizations.command." + refusal.get())
			: succeed(context, Component.translatable("civilizations.command.army_lands", armyId, town.name));
	}

	private static int march(CommandContext<CommandSourceStack> context, boolean onlyBySea) {
		CivServer civ = civ(context);
		Vec3d target = position(context.getSource());
		return onArmy(context, army -> {
			Optional<Vec3d> start = Battles.middle(army.squads.stream().flatMap(s -> s.members.stream()).toList());
			if (start.isEmpty() || army.isAboard() || Battles.battleOf(civ.state(), army.id).isPresent()) {
				return fail(context, "civilizations.command.army_cannot_march", army.name);
			}
			Voyages.Result fleet = Voyages.prepare(civ.state(), CivilizationsMod.MILITARY.catalog(), army);
			new LandRoutes(context.getSource().getServer()).findWithShips(civ.state(), army, fleet, onlyBySea,
				start.get(), target, route -> goWith(context, army.id, route, fleet));
			return 1;
		});
	}

	private static int goWith(CommandContext<CommandSourceStack> context, int armyId, Optional<March> route,
			Voyages.Result fleet) {
		if (route.isPresent()) {
			boolean sails = route.get().usesShips();
			return go(context, armyId, route, sails && fleet instanceof Voyages.Ready ready ? ready.ships() : List.of());
		}
		return fail(context, "civilizations.command."
			+ (fleet instanceof Voyages.Refused refused ? refused.reasonKey() : Voyages.NO_SEA_ROUTE));
	}

	private static int go(CommandContext<CommandSourceStack> context, int armyId, Optional<March> route,
			List<Integer> ships) {
		CivServer civ = civ(context);
		Optional<Army> army = Armies.byId(civ.state(), armyId);
		if (route.isEmpty()) {
			return fail(context, "civilizations.command." + MarchRoute.NO_LAND_ROUTE);
		}
		if (army.isEmpty() || !Voyages.board(civ.state(), CivilizationsMod.MILITARY.catalog(), army.get(), ships)
				|| !Marches.start(civ.state(), armyId, route.get(), Order.Giver.king(army.get().kingdomId))) {
			return fail(context, "civilizations.command.army_cannot_march", armyId);
		}
		civ.markDirty();
		return succeed(context, Component.translatable("civilizations.command.army_marches", army.get().name,
			Math.round(route.get().length())));
	}

	private static int stop(CommandContext<CommandSourceStack> context) {
		return onArmy(context, army -> {
			if (army.isAboard()) {
				return fail(context, "civilizations.command.army_at_sea", army.name);
			}
			Marches.stop(army);
			Strategies.clear(army);
			civ(context).markDirty();
			return succeed(context, Component.translatable("civilizations.command.army_stopped", army.name));
		});
	}

	private static int strategy(CommandContext<CommandSourceStack> context) {
		CivServer civ = civ(context);
		String id = StringArgumentType.getString(context, "strategy");
		Strategy strategy = CivilizationsMod.STRATEGIES.strategies().get(id);
		if (strategy == null) {
			return fail(context, "civilizations.command.unknown_strategy", id);
		}
		return onArmy(context, army -> {
			Optional<String> refusal =
				Strategies.select(civ.state(), CivilizationsMod.MILITARY.catalog(), strategy, army);
			if (refusal.isPresent()) {
				return fail(context, "civilizations.command." + refusal.get());
			}
			civ.markDirty();
			return succeed(context, Component.translatable("civilizations.command.strategy_selected", army.name,
				Component.translatable("civilizations.strategy." + id)));
		});
	}

	private static int showChest(CommandContext<CommandSourceStack> context) {
		CivWorldState state = civ(context).state();
		return onKingdom(context, kingdom -> {
			WarChest chest = WarChest.of(state, kingdom.id);
			return succeed(context, Component.translatable("civilizations.command.war_chest", chest.balance(),
				Math.round(chest.share() * PERCENT), Pay.dailyCost(state, kingdom.id)));
		});
	}

	private static int setShare(CommandContext<CommandSourceStack> context) {
		CivServer civ = civ(context);
		return onKingdom(context, kingdom -> {
			if (!ArmyCommands.hasRight(context.getSource(), civ.state(), kingdom.id, Right.TAXES)) {
				return ArmyCommands.noRight(context, Right.TAXES);
			}
			WarChest.setShare(civ.state(), kingdom.id, IntegerArgumentType.getInteger(context, "percent") / (double) PERCENT);
			civ.markDirty();
			return showChest(context);
		});
	}
}
