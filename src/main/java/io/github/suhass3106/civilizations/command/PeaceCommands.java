package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.realm.ComplexActions;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Votes;
import io.github.suhass3106.civilizations.sim.kingdom.war.Peace;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer.Term;
import io.github.suhass3106.civilizations.sim.kingdom.war.Raids;
import io.github.suhass3106.civilizations.sim.kingdom.war.Removals;
import io.github.suhass3106.civilizations.sim.kingdom.war.TownHallClock;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Demand;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Removal;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarScore;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

final class PeaceCommands {
	private static final String TEXT = "civilizations.command.peace.";
	private static final long MINUTE = 1200;
	private static final int MOST = 100_000;
	private static final int MOST_DAYS = 100;

	private interface TermReader {
		Term read(CommandContext<CommandSourceStack> context);
	}

	private PeaceCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> peace() {
		return Commands.literal("peace")
			.executes(PeaceCommands::show)
			.then(Commands.argument("kingdom", IntegerArgumentType.integer(1))
				.then(Commands.literal("white").executes(context -> offer(context, false, List.of())))
				.then(terms("demand", true))
				.then(terms("give", false))
				.then(Commands.literal("pay").executes(context -> answerDemand(context, true)))
				.then(Commands.literal("defy").executes(context -> answerDemand(context, false)))
				.then(Commands.literal("accept").executes(PeaceCommands::accept))
				.then(Commands.literal("refuse").executes(PeaceCommands::refuse)));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> terms(String name, boolean demand) {
		return Commands.literal(name)
			.then(Commands.literal("weapon_limit").executes(context -> offer(context, demand, List.of(Term.weaponLimit()))))
			.then(Commands.literal("land").then(number("village", MOST, demand,
				context -> Term.land(IntegerArgumentType.getInteger(context, "village")))))
			.then(Commands.literal("crowns").then(number("amount", MOST, demand,
				context -> Term.crowns(IntegerArgumentType.getInteger(context, "amount")))))
			.then(Commands.literal("goods").then(Commands.argument("good", IdentifierArgument.id())
				.then(Commands.argument("amount", IntegerArgumentType.integer(1, MOST))
					.then(number("days", MOST_DAYS, demand, context -> Term.goods(
						IdentifierArgument.getId(context, "good").toString(),
						IntegerArgumentType.getInteger(context, "amount"),
						IntegerArgumentType.getInteger(context, "days")))))));
	}

	private static ArgumentBuilder<CommandSourceStack, ?> number(String name, int most, boolean demand,
			TermReader reader) {
		return Commands.argument(name, IntegerArgumentType.integer(1, most))
			.executes(context -> offer(context, demand, List.of(reader.read(context))));
	}

	private static int offer(CommandContext<CommandSourceStack> context, boolean demand, List<Term> terms) {
		CivServer civ = CivCommands.civ(context);
		int enemy = IntegerArgumentType.getInteger(context, "kingdom");
		return onKingdom(context, own -> {
			if (!ArmyCommands.hasRight(context.getSource(), civ.state(), own.id, Right.DIPLOMACY)) {
				return ArmyCommands.noRight(context, Right.DIPLOMACY);
			}
			Optional<War> war = Wars.between(civ.state(), own.id, enemy);
			if (war.isEmpty()) {
				return answer(context, Peace.Result.NO_WAR);
			}
			PeaceOffer offer = new PeaceOffer(war.get().id, own.id, enemy, demand ? enemy : own.id, terms);
			if (context.getSource().getPlayer() != null && Members.of(civ.state(), own.id).size() >= 2
					&& !own.rulerDecidesAlone) {
				return openPeaceVote(context, civ, offer);
			}
			return answer(context, Peace.offer(civ.state(), offer, Time.day(civ.state().lastTick)));
		});
	}

	private static int answer(CommandContext<CommandSourceStack> context, Peace.Result result) {
		String key = TEXT + "result." + result.name().toLowerCase(Locale.ROOT);
		if (result != Peace.Result.ACCEPTED && result != Peace.Result.SENT) {
			return fail(context, key);
		}
		CivCommands.civ(context).markDirty();
		return succeed(context, Component.translatable(key));
	}

	private static Optional<PeaceOffer> received(CommandContext<CommandSourceStack> context, Kingdom own) {
		int enemy = IntegerArgumentType.getInteger(context, "kingdom");
		return CivCommands.civ(context).state().military.records.offers.stream()
			.filter(offer -> offer.from() == enemy && offer.to() == own.id).findFirst();
	}

	private static int accept(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivCommands.civ(context);
		CivWorldState state = civ.state();
		return onKingdom(context, own -> {
			if (!ArmyCommands.hasRight(context.getSource(), state, own.id, Right.DIPLOMACY)) {
				return ArmyCommands.noRight(context, Right.DIPLOMACY);
			}
			return received(context, own)
			.map(offer -> {
				if (context.getSource().getPlayer() != null && Members.of(state, own.id).size() >= 2
						&& !own.rulerDecidesAlone) {
					return openPeaceVote(context, civ,
						new PeaceOffer(offer.warId(), own.id, offer.from(), offer.giver(), offer.terms()));
				}
				return answer(context, Peace.accept(state, offer, Time.day(state.lastTick)));
			})
			.orElseGet(() -> fail(context, TEXT + "no_offer"));
		});
	}

	private static int openPeaceVote(CommandContext<CommandSourceStack> context, CivServer civ, PeaceOffer offer) {
		PlayerRef ref = new PlayerRef(context.getSource().getPlayer().getUUID());
		Votes.OpenResult result = Votes.openPeace(civ.state(), offer, ref, civ.state().lastTick,
			System.currentTimeMillis());
		if (result instanceof Votes.Opened opened) {
			civ.markDirty();
			return succeed(context, Component.translatable("civilizations.command.vote.opened", opened.vote().id()));
		}
		if (result instanceof Votes.Refused) {
			return fail(context, "civilizations.command.vote.refused");
		}
		civ.markDirty();
		return succeed(context, Component.translatable(TEXT + "result.accepted"));
	}

	private static int refuse(CommandContext<CommandSourceStack> context) {
		return onKingdom(context, own -> {
			if (!ArmyCommands.hasRight(context.getSource(), CivCommands.civ(context).state(), own.id, Right.DIPLOMACY)) {
				return ArmyCommands.noRight(context, Right.DIPLOMACY);
			}
			return received(context, own).map(offer -> {
			CivCommands.civ(context).state().military.records.offers.remove(offer);
			CivCommands.civ(context).markDirty();
			return succeed(context, Component.translatable(TEXT + "offer_refused"));
		}).orElseGet(() -> fail(context, TEXT + "no_offer"));
		});
	}

	private static int answerDemand(CommandContext<CommandSourceStack> context, boolean pays) {
		CivWorldState state = CivCommands.civ(context).state();
		int from = IntegerArgumentType.getInteger(context, "kingdom");
		return onKingdom(context, own -> {
			if (!ArmyCommands.hasRight(context.getSource(), state, own.id, Right.DIPLOMACY)) {
				return ArmyCommands.noRight(context, Right.DIPLOMACY);
			}
			Optional<Removal> removal = Removals.between(state, from, own.id);
			if (removal.isPresent()) {
				return pays ? removeTheComplex(context, own, removal.get()) : keepTheComplex(context, state, removal.get());
			}
			Optional<Demand> demand = state.military.records.demands.stream()
				.filter(d -> d.from() == from && d.to() == own.id).findFirst();
			if (demand.isEmpty()) {
				return fail(context, TEXT + "no_demand");
			}
			if (pays && !Raids.pay(state, demand.get(), Time.day(state.lastTick))) {
				return fail(context, TEXT + "cannot_pay");
			}
			if (!pays) {
				Raids.refuse(state, demand.get(), Time.day(state.lastTick));
			}
			CivCommands.civ(context).markDirty();
			return succeed(context, Component.translatable(TEXT + (pays ? "paid" : "defied")));
		});
	}

	private static int removeTheComplex(CommandContext<CommandSourceStack> context, Kingdom own, Removal removal) {
		if (context.getSource().getEntity() instanceof ServerPlayer player
				&& !own.rulers.contains(new PlayerRef(player.getUUID()))) {
			return fail(context, TEXT + "only_the_ruler");
		}
		CivServer civ = CivCommands.civ(context);
		Village complex = Villages.byId(civ.state(), removal.villageId()).orElseThrow();
		Optional<String> refusal = ComplexActions.remove(context.getSource().getServer().overworld(), civ, complex);
		if (refusal.isPresent()) {
			return fail(context, refusal.get());
		}
		civ.markDirty();
		return succeed(context, Component.translatable("civilizations.complex.removed", complex.name));
	}

	private static int keepTheComplex(CommandContext<CommandSourceStack> context, CivWorldState state, Removal removal) {
		Removals.refuse(state, removal, Time.day(state.lastTick));
		CivCommands.civ(context).markDirty();
		return succeed(context, Component.translatable(TEXT + "base_stays"));
	}

	private static int show(CommandContext<CommandSourceStack> context) {
		CivWorldState state = CivCommands.civ(context).state();
		return onKingdom(context, own -> {
			int shown = 0;
			for (Kingdom enemy : state.kingdoms) {
				Optional<War> war = Wars.between(state, own.id, enemy.id);
				if (war.isPresent()) {
					shown += succeed(context, Component.translatable(TEXT + "war", enemy.name, enemy.id,
						WarScore.of(war.get(), own.id), WarScore.of(war.get(), enemy.id)));
				}
			}
			for (Demand demand : state.military.records.demands) {
				if (demand.to() == own.id) {
					shown += succeed(context, Component.translatable(TEXT + "demand", name(state, demand.from()),
						demand.from(), demand.amount(), demand.good(),
						Math.max(0, demand.lastDay() - Time.day(state.lastTick))));
				}
			}
			for (Removal removal : state.military.records.removals) {
				if (removal.to() == own.id) {
					shown += succeed(context, Component.translatable(TEXT + "removal", name(state, removal.from()),
						removal.from(), Villages.byId(state, removal.villageId()).map(v -> v.name).orElse(""),
						Math.max(0, removal.lastDay() - Time.day(state.lastTick))));
				}
			}
			state.military.records.offers.stream().filter(offer -> offer.to() == own.id)
				.forEach(offer -> succeed(context, Component.translatable(TEXT + "offer", name(state, offer.from()),
					text(state, offer, own))));
			state.military.records.clocks.values().forEach(clock -> Villages.byId(state, clock.villageId())
				.ifPresent(village -> succeed(context, Component.translatable(TEXT + "clock", village.name,
					name(state, clock.holderId()), clock.ticks() / MINUTE, TownHallClock.needed(village) / MINUTE))));
			return shown > 0 ? shown : answer(context, Peace.Result.NO_WAR);
		});
	}

	private static Component text(CivWorldState state, PeaceOffer offer, Kingdom reader) {
		if (offer.terms().isEmpty()) {
			return Component.translatable(TEXT + "nothing");
		}
		MutableComponent terms = Component.empty();
		for (Term term : offer.terms()) {
			terms.append(terms.getSiblings().isEmpty() ? "" : ", ").append(text(state, term));
		}
		return Component.translatable(TEXT + (offer.giver() == reader.id ? "we_give" : "they_give"), terms);
	}

	private static Component text(CivWorldState state, Term term) {
		return switch (term.kind()) {
			case LAND -> Component.translatable(TEXT + "term.land",
				Villages.byId(state, term.villageId()).map(v -> v.name).orElse(""));
			case CROWNS -> Component.translatable(TEXT + "term.crowns", term.amount());
			case GOODS -> Component.translatable(TEXT + "term.goods", term.good(), term.amount(), term.days());
			case WEAPON_LIMIT -> Component.translatable(TEXT + "term.weapon_limit", term.days());
		};
	}

	private static String name(CivWorldState state, int kingdomId) {
		return Kingdoms.byId(state, kingdomId).map(kingdom -> kingdom.name).orElse("");
	}
}
