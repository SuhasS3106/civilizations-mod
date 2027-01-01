package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.sim.ApprovalBreakdown;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Mood;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.JobStage;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.economy.Power;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns.Stage;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.tactic.Appeal;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.sim.research.Missing;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;

public final class RealmPartCodec {
	private static final int HEADER = 0;
	private static final int CITIZENS = 1;
	private static final int BUILD = 2;
	private static final int TREASURY = 3;
	private static final int APPROVAL = 4;
	private static final int MARKERS = 5;
	private static final int MAP = 6;
	private static final int LINES = 7;
	private static final int TERRITORY = 8;
	private static final int KINGDOMS = 9;
	private static final int RESOURCES = 10;
	private static final int SETTLEMENTS = 11;
	private static final int SIGHT = 12;
	private static final int RESEARCH = 13;
	private static final int RADAR = 14;
	private static final int PLANS = 15;
	private static final int DAMAGE = 16;
	private static final int AIR = 17;

	private static final int DEFAULT_MAX_LIST_SIZE = 16384;
	private static final int MAX_RLE_BYTES = 262144;
	private static final int MAX_RLE_RUN = 128;

	private RealmPartCodec() {
	}

	public static void writeAll(FriendlyByteBuf buf, List<ViewPart> parts) {
		writeList(buf, parts, RealmPartCodec::write);
	}

	public static List<ViewPart> readAll(FriendlyByteBuf buf) {
		return readList(buf, RealmPartCodec::read);
	}

	public static void write(FriendlyByteBuf buf, ViewPart part) {
		switch (part) {
			case ViewPart.Header h -> {
				buf.writeByte(HEADER);
				buf.writeVarInt(h.villageId());
				buf.writeUtf(h.villageName());
				buf.writeVarInt(h.kingdomId());
				buf.writeUtf(h.kingdomName());
				buf.writeInt(h.kingdomColour());
				writeBanner(buf, h.kingdomBanner());
				writeList(buf, h.settlements(), (b, s) -> {
					b.writeVarInt(s.villageId());
					b.writeUtf(s.name());
					b.writeBoolean(s.capital());
				});
				buf.writeUtf(h.era());
				buf.writeVarLong(h.coins());
				buf.writeDouble(h.approval());
				buf.writeVarLong(h.food());
				buf.writeVarLong(h.foodDelta());
				buf.writeVarInt(h.living());
				buf.writeVarInt(h.beds());
				buf.writeVarInt(h.radius());
				writeOptional(buf, h.stage(), FriendlyByteBuf::writeEnum);
				writeList(buf, h.chronicle(), FriendlyByteBuf::writeUtf);
				buf.writeEnum(h.complex());
			}
			case ViewPart.CitizensPart c -> {
				buf.writeByte(CITIZENS);
				writeList(buf, List.copyOf(c.targets().entrySet()), (b, e) -> {
					b.writeEnum(e.getKey());
					b.writeVarInt(e.getValue());
				});
				writeList(buf, c.rows(), RealmPartCodec::writeCitizenRow);
			}
			case ViewPart.BuildPart b -> {
				buf.writeByte(BUILD);
				writeList(buf, b.catalogue(), RealmPartCodec::writeCatalogueEntry);
				writeList(buf, b.jobs(), RealmPartCodec::writeJobRow);
				writeList(buf, b.buildings(), RealmPartCodec::writeBuildingRow);
				buf.writeBoolean(b.growth().on());
				writeOptional(buf, b.growth().need(), FriendlyByteBuf::writeEnum);
				writeOptional(buf, b.growth().jobId(), FriendlyByteBuf::writeVarInt);
				buf.writeVarLong(b.growth().reserve());
			}
			case ViewPart.TreasuryPart t -> {
				buf.writeByte(TREASURY);
				buf.writeVarLong(t.balance());
				buf.writeDouble(t.taxRate());
				writeAccount(buf, t.forecast());
				writeList(buf, t.ledger(), RealmPartCodec::writeAccount);
				writeList(buf, List.copyOf(t.stockpile().entrySet()), (b, e) -> {
					b.writeUtf(e.getKey());
					b.writeVarLong(e.getValue());
				});
				buf.writeVarLong(t.capacity());
				buf.writeVarLong(t.emeraldRate());
				buf.writeBoolean(t.seatIsBell());
			}
			case ViewPart.ApprovalPart a -> {
				buf.writeByte(APPROVAL);
				buf.writeDouble(a.value());
				writeList(buf, a.breakdown().factors(), (b, l) -> {
					b.writeUtf(l.key());
					b.writeDouble(l.contribution());
					b.writeDouble(l.max());
					b.writeBoolean(l.positive());
				});
				writeList(buf, a.breakdown().events(), (b, e) -> {
					b.writeUtf(e.key());
					b.writeDouble(e.current());
				});
				buf.writeDouble(a.strikeThreshold());
				buf.writeDouble(a.emigrationThreshold());
			}
			case ViewPart.MarkersPart m -> {
				buf.writeByte(MARKERS);
				writePos(buf, m.centre());
				buf.writeVarInt(m.radius());
				writeList(buf, m.buildings(), RealmPartCodec::writeOutline);
				writeList(buf, m.citizens(), (b, k) -> {
					b.writeInt(k.x());
					b.writeInt(k.z());
					b.writeEnum(k.job());
				});
			}
			case ViewPart.MapPart m -> {
				buf.writeByte(MAP);
				buf.writeVarInt(m.revision());
				buf.writeInt(m.minX());
				buf.writeInt(m.minZ());
				buf.writeVarInt(m.size());
				writeRleBytes(buf, m.colours());
			}
			case ViewPart.LinesPart l -> {
				buf.writeByte(LINES);
				writeList(buf, l.lines(), RealmPartCodec::writeLine);
				writeList(buf, l.stations(), RealmPartCodec::writeStation);
				buf.writeVarLong(l.terms().coinsPerBlock());
				buf.writeVarInt(l.terms().maxRouteLength());
				buf.writeVarLong(l.terms().wagonItems());
				buf.writeVarInt(l.terms().coachSeats());
				writeList(buf, l.withoutLine(), RealmPartCodec::writeTrain);
				writeList(buf, l.abroad(), RealmPartCodec::writeStation);
				writeList(buf, l.deals(), RealmPartCodec::writeDeal);
			}
			case ViewPart.TerritoryPart t -> {
				buf.writeByte(TERRITORY);
				buf.writeInt(t.minChunkX());
				buf.writeInt(t.minChunkZ());
				buf.writeVarInt(t.size());
				writeRleBytes(buf, t.holderIndex());
				writeList(buf, t.holders(), (b, h) -> {
					writeOptional(b, h.kingdomId(), FriendlyByteBuf::writeVarInt);
					b.writeUtf(h.name());
					b.writeInt(h.colour());
				});
				writeList(buf, t.places(), (b, p) -> {
					b.writeUtf(p.name());
					b.writeInt(p.x());
					b.writeInt(p.z());
					b.writeUtf(p.kind());
				});
			}
			case ViewPart.KingdomsPart k -> {
				buf.writeByte(KINGDOMS);
				writeList(buf, k.rows(), (b, r) -> {
					b.writeVarInt(r.id());
					b.writeUtf(r.name());
					b.writeInt(r.colour());
					writeBanner(b, r.banner());
					b.writeVarInt(r.reputation());
					b.writeEnum(r.standing());
					b.writeVarInt(r.settlements());
					b.writeVarLong(r.fine());
				});
			}
			case ViewPart.ResourcesPart r -> {
				buf.writeByte(RESOURCES);
				writeGoods(buf, r.goods());
				buf.writeVarLong(r.capacity());
				buf.writeVarLong(r.energy());
				writeList(buf, r.flows(), RealmPartCodec::writeFlow);
				writeList(buf, r.outposts(), RealmPartCodec::writeOutpostRow);
				writeList(buf, r.links(), RealmPartCodec::writeLinkRow);
				writeList(buf, r.lands(), RealmPartCodec::writeLandRow);
			}
			case ViewPart.SettlementsPart s -> {
				buf.writeByte(SETTLEMENTS);
				writeList(buf, s.rows(), RealmPartCodec::writeSettlement);
				writeRect(buf, s.reach());
			}
			case ViewPart.SightPart s -> {
				buf.writeByte(SIGHT);
				buf.writeInt(s.minChunkX());
				buf.writeInt(s.minChunkZ());
				buf.writeVarInt(s.size());
				writeRleBytes(buf, s.seen());
			}
			case ViewPart.RadarPart r -> {
				buf.writeByte(RADAR);
				writeList(buf, r.areas(), (b, area) -> {
					b.writeInt(area.x());
					b.writeInt(area.z());
					b.writeVarInt(area.radius());
				});
				writeList(buf, r.contacts(), (b, contact) -> {
					b.writeInt(contact.x());
					b.writeInt(contact.z());
					b.writeEnum(contact.domain());
				});
			}
			case ViewPart.ResearchPart r -> {
				buf.writeByte(RESEARCH);
				buf.writeVarInt(r.knowledge());
				writeList(buf, r.bands(), (b, band) -> {
					b.writeUtf(band.era());
					writeList(b, band.topics(), RealmPartCodec::writeTopic);
				});
				writeOptional(buf, r.active(), (b, a) -> {
					b.writeUtf(a.id());
					b.writeVarInt(a.percent());
					b.writeVarLong(a.hoursLeft());
					b.writeBoolean(a.paused());
				});
				writeList(buf, r.queue(), FriendlyByteBuf::writeUtf);
				writeList(buf, r.allies(), (b, a) -> {
					b.writeVarInt(a.kingdomId());
					b.writeUtf(a.kingdom());
					b.writeUtf(a.topic());
				});
			}
			case ViewPart.PlansPart p -> {
				buf.writeByte(PLANS);
				writeList(buf, p.armies(), (b, army) -> {
					b.writeVarInt(army.armyId());
					b.writeUtf(army.armyName());
					writeList(b, army.plans(), (pb, plan) -> {
						pb.writeUtf(plan.strategyId());
						pb.writeEnum(plan.reason());
						pb.writeVarInt(plan.chancePercent());
					});
				});
				writeList(buf, p.reports(), (b, report) -> {
					b.writeVarLong(report.day());
					b.writeByte(report.winnerSide());
					b.writeVarInt(report.ownLosses());
					b.writeVarInt(report.enemyLosses());
					b.writeUtf(report.enemy());
				});
			}
			case ViewPart.DamagePart d -> {
				buf.writeByte(DAMAGE);
				writeList(buf, d.rows(), (b, row) -> {
					writeStructure(b, row.id());
					b.writeUtf(row.name());
					b.writeVarInt(row.percent());
					writeCosts(b, row.price());
					b.writeBoolean(row.repairing());
				});
				buf.writeBoolean(d.siege());
			}
			case ViewPart.AirPart a -> {
				buf.writeByte(AIR);
				writeList(buf, a.bases(), RealmPartCodec::writeBase);
			}
		}
	}

	private static void writeBase(FriendlyByteBuf buf, ViewPart.BaseRow base) {
		buf.writeUtf(base.name());
		buf.writeBoolean(base.ship());
		buf.writeVarInt(base.places());
		writeList(buf, base.planes(), (b, plane) -> {
			b.writeVarInt(plane.craftId());
			b.writeUtf(plane.typeId());
			b.writeEnum(plane.state());
			b.writeVarInt(plane.fuelPercent());
			b.writeVarInt(plane.ammunition());
		});
	}

	private static ViewPart.BaseRow readBase(FriendlyByteBuf buf) {
		return new ViewPart.BaseRow(buf.readUtf(), buf.readBoolean(), buf.readVarInt(),
			readList(buf, b -> new ViewPart.PlaneRow(b.readVarInt(), b.readUtf(), b.readEnum(ViewPart.PlaneState.class),
				b.readVarInt(), b.readVarInt())));
	}

	private static void writeTopic(FriendlyByteBuf buf, ViewPart.TopicRow t) {
		buf.writeUtf(t.id());
		buf.writeEnum(t.state());
		buf.writeByte(t.branch());
		buf.writeVarInt(t.row());
		buf.writeVarInt(t.hours());
		writeList(buf, t.links(), (b, l) -> {
			b.writeUtf(l.from());
			b.writeBoolean(l.finished());
		});
		writeCosts(buf, t.cost());
		writeList(buf, t.missing(), (b, m) -> {
			b.writeEnum(m.kind());
			b.writeUtf(m.what());
			b.writeVarLong(m.wanted());
			b.writeVarLong(m.have());
		});
		writeList(buf, t.unlocks(), FriendlyByteBuf::writeUtf);
	}

	private static ViewPart.TopicRow readTopic(FriendlyByteBuf buf) {
		return new ViewPart.TopicRow(buf.readUtf(), buf.readEnum(ViewPart.TopicState.class), buf.readByte(),
			buf.readVarInt(), buf.readVarInt(),
			readList(buf, b -> new ViewPart.TopicLink(b.readUtf(), b.readBoolean())), readCosts(buf),
			readList(buf, b -> new Missing(b.readEnum(Missing.Kind.class), b.readUtf(), b.readVarLong(), b.readVarLong())),
			readList(buf, FriendlyByteBuf::readUtf));
	}

	public static ViewPart read(FriendlyByteBuf buf) {
		int tag = buf.readByte();
		return switch (tag) {
			case HEADER -> new ViewPart.Header(
				buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readUtf(), buf.readInt(), readBanner(buf),
				readList(buf, b -> new ViewPart.SettlementRow(b.readVarInt(), b.readUtf(), b.readBoolean())),
				buf.readUtf(), buf.readVarLong(), buf.readDouble(), buf.readVarLong(), buf.readVarLong(),
				buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
				readOptional(buf, b -> b.readEnum(JobStage.class)), readList(buf, FriendlyByteBuf::readUtf),
				buf.readEnum(ViewPart.ComplexSize.class));
			case CITIZENS -> readCitizens(buf);
			case BUILD -> new ViewPart.BuildPart(readList(buf, RealmPartCodec::readCatalogueEntry),
				readList(buf, RealmPartCodec::readJobRow), readList(buf, RealmPartCodec::readBuildingRow),
				new ViewPart.GrowthRow(buf.readBoolean(), readOptional(buf, b -> b.readEnum(Need.class)),
					readOptional(buf, FriendlyByteBuf::readVarInt), buf.readVarLong()));
			case TREASURY -> readTreasury(buf);
			case APPROVAL -> new ViewPart.ApprovalPart(buf.readDouble(), new ApprovalBreakdown(
				readList(buf, b -> new ApprovalBreakdown.Line(b.readUtf(), b.readDouble(), b.readDouble(),
					b.readBoolean())),
				readList(buf, b -> new ApprovalBreakdown.EventLine(b.readUtf(), b.readDouble()))),
				buf.readDouble(), buf.readDouble());
			case MARKERS -> new ViewPart.MarkersPart(readPos(buf), buf.readVarInt(),
				readList(buf, RealmPartCodec::readOutline),
				readList(buf, b -> new ViewPart.Marker(b.readInt(), b.readInt(), b.readEnum(Job.class))));
			case MAP -> new ViewPart.MapPart(buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readVarInt(),
				readRleBytes(buf, MAX_RLE_BYTES));
			case LINES -> new ViewPart.LinesPart(readList(buf, RealmPartCodec::readLine),
				readList(buf, RealmPartCodec::readStation),
				new ViewPart.RailTerms(buf.readVarLong(), buf.readVarInt(), buf.readVarLong(), buf.readVarInt()),
				readList(buf, RealmPartCodec::readTrain),
				readList(buf, RealmPartCodec::readStation),
				readList(buf, RealmPartCodec::readDeal));
			case TERRITORY -> new ViewPart.TerritoryPart(buf.readInt(), buf.readInt(), buf.readVarInt(),
				readRleBytes(buf, MAX_RLE_BYTES),
				readList(buf, b -> new ViewPart.HolderRow(readOptional(b, FriendlyByteBuf::readVarInt), b.readUtf(),
					b.readInt())),
				readList(buf, b -> new ViewPart.PlaceRow(b.readUtf(), b.readInt(), b.readInt(), b.readUtf())));
			case KINGDOMS -> new ViewPart.KingdomsPart(readList(buf, b -> new ViewPart.KingdomRow(
				b.readVarInt(), b.readUtf(), b.readInt(), readBanner(b), b.readVarInt(), b.readEnum(Standing.class),
				b.readVarInt(), b.readVarLong())));
			case RESOURCES -> new ViewPart.ResourcesPart(readGoods(buf), buf.readVarLong(),
				buf.readVarLong(), readList(buf, RealmPartCodec::readFlow),
				readList(buf, RealmPartCodec::readOutpostRow), readList(buf, RealmPartCodec::readLinkRow),
				readList(buf, RealmPartCodec::readLandRow));
			case SETTLEMENTS -> new ViewPart.SettlementsPart(readList(buf, RealmPartCodec::readSettlement),
				readRect(buf));
			case SIGHT -> new ViewPart.SightPart(buf.readInt(), buf.readInt(), buf.readVarInt(), readRleBytes(buf, MAX_RLE_BYTES));
			case RADAR -> new ViewPart.RadarPart(
				readList(buf, b -> new ViewPart.RadarArea(b.readInt(), b.readInt(), b.readVarInt())),
				readList(buf, b -> new ViewPart.ContactRow(b.readInt(), b.readInt(), b.readEnum(Domain.class))));
			case RESEARCH -> new ViewPart.ResearchPart(buf.readVarInt(),
				readList(buf, b -> new ViewPart.EraBand(b.readUtf(), readList(b, RealmPartCodec::readTopic))),
				readOptional(buf, b ->
					new ViewPart.ActiveTopic(b.readUtf(), b.readVarInt(), b.readVarLong(), b.readBoolean())),
				readList(buf, FriendlyByteBuf::readUtf),
				readList(buf, b -> new ViewPart.AllyTopic(b.readVarInt(), b.readUtf(), b.readUtf())));
			case PLANS -> new ViewPart.PlansPart(readList(buf, b -> new ViewPart.ArmyPlansRow(
				b.readVarInt(), b.readUtf(),
				readList(b, pb -> new ViewPart.PlanRow(pb.readUtf(), pb.readEnum(Appeal.Reason.class),
					pb.readVarInt())))),
				readList(buf, b -> new ViewPart.ReportRow(b.readVarLong(), b.readByte(), b.readVarInt(), b.readVarInt(),
					b.readUtf())));
			case DAMAGE -> new ViewPart.DamagePart(readList(buf, b -> new ViewPart.DamageRow(readStructure(b), b.readUtf(),
				b.readVarInt(), readCosts(b), b.readBoolean())), buf.readBoolean());
			case AIR -> new ViewPart.AirPart(readList(buf, RealmPartCodec::readBase));
			default -> throw new IllegalArgumentException("Unknown realm part tag " + tag);
		};
	}

	static void writeStructure(FriendlyByteBuf buf, StructureId id) {
		buf.writeVarInt(id.villageId());
		buf.writeEnum(id.part());
		buf.writeVarInt(id.number());
	}

	static StructureId readStructure(FriendlyByteBuf buf) {
		return new StructureId(buf.readVarInt(), buf.readEnum(StructureId.Part.class), buf.readVarInt());
	}

	private static void writeSettlement(FriendlyByteBuf buf, ViewPart.SettlementShape s) {
		buf.writeUtf(s.name());
		buf.writeUtf(s.kingdom());
		buf.writeInt(s.colour());
		buf.writeBoolean(s.capital());
		buf.writeInt(s.x());
		buf.writeInt(s.z());
		writeList(buf, s.streets(), RealmPartCodec::writeRect);
		writeList(buf, s.buildings(), RealmPartCodec::writeOutline);
	}

	private static void writeRect(FriendlyByteBuf buf, ViewPart.Rect r) {
		buf.writeInt(r.minX());
		buf.writeInt(r.minZ());
		buf.writeInt(r.maxX());
		buf.writeInt(r.maxZ());
	}

	private static ViewPart.Rect readRect(FriendlyByteBuf buf) {
		return new ViewPart.Rect(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
	}

	private static ViewPart.SettlementShape readSettlement(FriendlyByteBuf buf) {
		return new ViewPart.SettlementShape(buf.readUtf(), buf.readUtf(), buf.readInt(), buf.readBoolean(),
			buf.readInt(), buf.readInt(),
			readList(buf, RealmPartCodec::readRect),
			readList(buf, RealmPartCodec::readOutline));
	}

	private static void writeGoods(FriendlyByteBuf buf, Map<String, Long> goods) {
		buf.writeVarInt(goods.size());
		goods.forEach((good, amount) -> {
			buf.writeUtf(good);
			buf.writeVarLong(amount);
		});
	}

	private static Map<String, Long> readGoods(FriendlyByteBuf buf) {
		int count = buf.readVarInt();
		Map<String, Long> goods = new TreeMap<>();
		for (int i = 0; i < count; i++) {
			goods.put(buf.readUtf(), buf.readVarLong());
		}
		return goods;
	}

	private static void writeOutpostRow(FriendlyByteBuf buf, ViewPart.OutpostRow r) {
		buf.writeVarInt(r.villageId());
		buf.writeUtf(r.name());
		buf.writeEnum(r.resource());
		buf.writeEnum(r.stage());
		buf.writeVarInt(r.workers());
		buf.writeVarInt(r.workerSlots());
		buf.writeVarLong(r.perDay());
		buf.writeVarLong(r.stored());
		buf.writeVarLong(r.capacity());
	}

	private static void writeFlow(FriendlyByteBuf buf, ViewPart.FlowRow r) {
		buf.writeUtf(r.good());
		buf.writeVarLong(r.made());
		buf.writeVarLong(r.used());
		buf.writeVarLong(r.onTheWay());
	}

	private static ViewPart.FlowRow readFlow(FriendlyByteBuf buf) {
		return new ViewPart.FlowRow(buf.readUtf(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong());
	}

	private static ViewPart.OutpostRow readOutpostRow(FriendlyByteBuf buf) {
		return new ViewPart.OutpostRow(buf.readVarInt(), buf.readUtf(), buf.readEnum(Resource.class),
			buf.readEnum(Stage.class), buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(),
			buf.readVarLong());
	}

	private static void writeLinkRow(FriendlyByteBuf buf, ViewPart.LinkRow r) {
		buf.writeVarInt(r.from());
		buf.writeVarInt(r.to());
		buf.writeEnum(r.kind());
		buf.writeEnum(r.state());
		buf.writeVarInt(r.length());
		writePos(buf, r.fromAt());
		writePos(buf, r.toAt());
		buf.writeEnum(r.wire());
	}

	private static ViewPart.LinkRow readLinkRow(FriendlyByteBuf buf) {
		return new ViewPart.LinkRow(buf.readVarInt(), buf.readVarInt(), buf.readEnum(LinkKind.class),
			buf.readEnum(LinkState.class), buf.readVarInt(), readPos(buf), readPos(buf),
			buf.readEnum(Telegraph.Wire.class));
	}

	private static void writeLandRow(FriendlyByteBuf buf, ViewPart.LandRow r) {
		buf.writeUtf(r.key());
		buf.writeEnum(r.resource());
		buf.writeInt(r.x());
		buf.writeInt(r.z());
		buf.writeVarInt(r.distance());
		buf.writeBoolean(r.here());
		writeOptional(buf, r.refusal(), FriendlyByteBuf::writeEnum);
	}

	private static ViewPart.LandRow readLandRow(FriendlyByteBuf buf) {
		return new ViewPart.LandRow(buf.readUtf(), buf.readEnum(Resource.class), buf.readInt(), buf.readInt(),
			buf.readVarInt(), buf.readBoolean(), readOptional(buf, b -> b.readEnum(ClaimRefusal.class)));
	}

	public static void writeBanner(FriendlyByteBuf buf, Banner banner) {
		buf.writeInt(banner.base());
		writeList(buf, banner.layers(), (b, l) -> {
			b.writeUtf(l.pattern());
			b.writeInt(l.colour());
		});
	}

	public static Banner readBanner(FriendlyByteBuf buf) {
		return new Banner(buf.readInt(), readList(buf, b -> new Banner.Layer(b.readUtf(), b.readInt()), Banner.MAX_LAYERS));
	}

	private static ViewPart.CitizensPart readCitizens(FriendlyByteBuf buf) {
		Map<Job, Integer> targets = new EnumMap<>(Job.class);
		readList(buf, b -> Map.entry(b.readEnum(Job.class), b.readVarInt())).forEach(e -> targets.put(e.getKey(), e.getValue()));
		return new ViewPart.CitizensPart(targets, readList(buf, RealmPartCodec::readCitizenRow));
	}

	private static ViewPart.TreasuryPart readTreasury(FriendlyByteBuf buf) {
		long balance = buf.readVarLong();
		double taxRate = buf.readDouble();
		DayAccount forecast = readAccount(buf);
		List<DayAccount> ledger = readList(buf, RealmPartCodec::readAccount);
		Map<String, Long> stockpile = new LinkedHashMap<>();
		readList(buf, b -> Map.entry(b.readUtf(), b.readVarLong())).forEach(e -> stockpile.put(e.getKey(), e.getValue()));
		return new ViewPart.TreasuryPart(balance, taxRate, forecast, ledger, stockpile, buf.readVarLong(),
			buf.readVarLong(), buf.readBoolean());
	}

	private static void writeCitizenRow(FriendlyByteBuf buf, ViewPart.CitizenRow r) {
		buf.writeVarInt(r.id());
		buf.writeUtf(r.name());
		buf.writeEnum(r.job());
		writeOptional(buf, r.override(), FriendlyByteBuf::writeEnum);
		buf.writeBoolean(r.child());
		buf.writeBoolean(r.striking());
		buf.writeEnum(r.mood());
		writeOptional(buf, r.home(), FriendlyByteBuf::writeVarInt);
		buf.writeBoolean(r.canTrade());
	}

	private static ViewPart.CitizenRow readCitizenRow(FriendlyByteBuf buf) {
		return new ViewPart.CitizenRow(buf.readVarInt(), buf.readUtf(), buf.readEnum(Job.class),
			readOptional(buf, b -> b.readEnum(Job.class)), buf.readBoolean(), buf.readBoolean(),
			buf.readEnum(Mood.class), readOptional(buf, FriendlyByteBuf::readVarInt),
			buf.readBoolean());
	}

	private static void writeRequirement(FriendlyByteBuf buf, ViewPart.RequirementRow r) {
		buf.writeUtf(r.building());
		buf.writeVarInt(r.min());
		buf.writeVarInt(r.have());
	}

	private static ViewPart.RequirementRow readRequirement(FriendlyByteBuf buf) {
		return new ViewPart.RequirementRow(buf.readUtf(), buf.readVarInt(), buf.readVarInt());
	}

	private static void writeEffects(FriendlyByteBuf buf, Effects e) {
		buf.writeVarInt(e.beds());
		buf.writeVarInt(e.jobSlots());
		buf.writeVarInt(e.foodPerDay());
		buf.writeVarInt(e.buildRadius());
		buf.writeBoolean(e.seatOfGovernment());
		buf.writeVarInt(e.storage());
		buf.writeVarInt(e.staff());
	}

	private static Effects readEffects(FriendlyByteBuf buf) {
		return new Effects(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
			buf.readVarInt(), buf.readVarInt());
	}

	private static void writeCatalogueEntry(FriendlyByteBuf buf, ViewPart.CatalogueEntry e) {
		buf.writeUtf(e.id());
		buf.writeUtf(e.category());
		writeCosts(buf, e.cost());
		writeList(buf, e.requirements(), RealmPartCodec::writeRequirement);
		buf.writeBoolean(e.affordable());
		writeEffects(buf, e.effects());
	}

	private static ViewPart.CatalogueEntry readCatalogueEntry(FriendlyByteBuf buf) {
		return new ViewPart.CatalogueEntry(buf.readUtf(), buf.readUtf(), readCosts(buf),
			readList(buf, RealmPartCodec::readRequirement), buf.readBoolean(), readEffects(buf));
	}

	private static void writeCosts(FriendlyByteBuf buf, List<ViewPart.CostRow> costs) {
		writeList(buf, costs, (b, c) -> {
			b.writeUtf(c.good());
			b.writeVarLong(c.amount());
			b.writeVarLong(c.have());
		});
	}

	private static List<ViewPart.CostRow> readCosts(FriendlyByteBuf buf) {
		return readList(buf, b -> new ViewPart.CostRow(b.readUtf(), b.readVarLong(), b.readVarLong()));
	}

	private static void writeJobRow(FriendlyByteBuf buf, ViewPart.JobRow r) {
		buf.writeVarInt(r.id());
		buf.writeUtf(r.type());
		buf.writeUtf(r.definitionId());
		buf.writeVarInt(r.level());
		buf.writeEnum(r.stage());
		buf.writeVarInt(r.next());
		buf.writeVarInt(r.total());
	}

	private static ViewPart.JobRow readJobRow(FriendlyByteBuf buf) {
		return new ViewPart.JobRow(buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readVarInt(),
			buf.readEnum(JobStage.class), buf.readVarInt(), buf.readVarInt());
	}

	private static void writeBuildingRow(FriendlyByteBuf buf, ViewPart.BuildingRow r) {
		buf.writeVarInt(r.id());
		buf.writeUtf(r.definitionId());
		buf.writeVarInt(r.level());
		buf.writeBoolean(r.busy());
		buf.writeVarInt(r.staffWorking());
		buf.writeVarInt(r.staffRequired());
		writeOptional(buf, r.next(), (b, n) -> {
			writeCosts(b, n.cost());
			writeList(b, n.requirements(), RealmPartCodec::writeRequirement);
			b.writeBoolean(n.affordable());
			b.writeVarInt(n.staff());
		});
		buf.writeBoolean(r.upgradable());
		writeOptional(buf, r.problem(), FriendlyByteBuf::writeEnum);
	}

	private static ViewPart.BuildingRow readBuildingRow(FriendlyByteBuf buf) {
		return new ViewPart.BuildingRow(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readBoolean(),
			buf.readVarInt(), buf.readVarInt(),
			readOptional(buf, b -> new ViewPart.NextLevel(readCosts(b),
				readList(b, RealmPartCodec::readRequirement), b.readBoolean(), b.readVarInt())),
			buf.readBoolean(), readOptional(buf, b -> b.readEnum(Power.Problem.class)));
	}

	private static void writeAccount(FriendlyByteBuf buf, DayAccount a) {
		buf.writeVarLong(a.day());
		buf.writeVarLong(a.taxes());
		buf.writeVarLong(a.levy());
		buf.writeVarLong(a.wagesOwed());
		buf.writeVarLong(a.upkeepOwed());
		buf.writeVarLong(a.paid());
		buf.writeVarLong(a.foodProduced());
		buf.writeVarLong(a.foodEaten());
	}

	private static DayAccount readAccount(FriendlyByteBuf buf) {
		return new DayAccount(buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(),
			buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong());
	}

	private static void writePos(FriendlyByteBuf buf, Pos p) {
		buf.writeInt(p.x());
		buf.writeInt(p.y());
		buf.writeInt(p.z());
	}

	private static Pos readPos(FriendlyByteBuf buf) {
		return new Pos(buf.readInt(), buf.readInt(), buf.readInt());
	}

	private static void writeOutline(FriendlyByteBuf buf, ViewPart.Outline o) {
		buf.writeVarInt(o.id());
		buf.writeUtf(o.definitionId());
		buf.writeInt(o.minX());
		buf.writeInt(o.minZ());
		buf.writeInt(o.maxX());
		buf.writeInt(o.maxZ());
		buf.writeBoolean(o.site());
	}

	private static ViewPart.Outline readOutline(FriendlyByteBuf buf) {
		return new ViewPart.Outline(buf.readVarInt(), buf.readUtf(), buf.readInt(), buf.readInt(), buf.readInt(),
			buf.readInt(), buf.readBoolean());
	}

	private static void writeStation(FriendlyByteBuf buf, ViewPart.StationRow s) {
		buf.writeVarInt(s.villageId());
		buf.writeUtf(s.name());
		buf.writeInt(s.x());
		buf.writeInt(s.z());
	}

	private static ViewPart.StationRow readStation(FriendlyByteBuf buf) {
		return new ViewPart.StationRow(buf.readVarInt(), buf.readUtf(), buf.readInt(), buf.readInt());
	}

	private static void writeDeal(FriendlyByteBuf buf, ViewPart.DealRow deal) {
		buf.writeVarInt(deal.dealId());
		writeList(buf, deal.info(), RealmPartCodec::writeWords);
		writeList(buf, deal.buttons(), (b, button) -> {
			writeWords(b, button.label());
			b.writeEnum(button.verb());
			b.writeVarInt(button.target());
			b.writeVarLong(button.value());
		});
		writeList(buf, deal.route(), (b, at) -> {
			b.writeInt(at.x());
			b.writeInt(at.y());
			b.writeInt(at.z());
		});
	}

	private static ViewPart.DealRow readDeal(FriendlyByteBuf buf) {
		return new ViewPart.DealRow(buf.readVarInt(), readList(buf, RealmPartCodec::readWords),
			readList(buf, b -> new ViewPart.DealButton(readWords(b), b.readEnum(ViewPart.DealVerb.class),
				b.readVarInt(), b.readVarLong())),
			readList(buf, b -> new Pos(b.readInt(), b.readInt(), b.readInt())));
	}

	private static void writeWords(FriendlyByteBuf buf, ViewPart.Words words) {
		buf.writeUtf(words.key());
		writeList(buf, words.words(), FriendlyByteBuf::writeUtf);
	}

	private static ViewPart.Words readWords(FriendlyByteBuf buf) {
		return new ViewPart.Words(buf.readUtf(), readList(buf, FriendlyByteBuf::readUtf));
	}

	private static void writeLine(FriendlyByteBuf buf, ViewPart.LineRow r) {
		buf.writeVarInt(r.edgeId());
		buf.writeUtf(r.from());
		buf.writeUtf(r.to());
		buf.writeEnum(r.status());
		buf.writeDouble(r.builtDistance());
		buf.writeDouble(r.length());
		buf.writeVarLong(r.cost());
		writeList(buf, r.trains(), RealmPartCodec::writeTrain);
		buf.writeVarInt(r.fromVillageId());
		buf.writeVarInt(r.toVillageId());
		buf.writeDouble(r.longestTrain());
		buf.writeBoolean(r.hasRoom());
		buf.writeVarInt(r.tracks());
		buf.writeVarInt(r.laying());
		buf.writeBoolean(r.canGrow());
		writeList(buf, r.quotes(), RealmPartCodec::writeQuote);
		buf.writeBoolean(r.waitsForTrains());
		buf.writeBoolean(r.isABranch());
		buf.writeVarInt(r.levelForOneMoreTrack());
	}

	private static void writeTrain(FriendlyByteBuf buf, ViewPart.TrainRow t) {
		buf.writeVarInt(t.trainId());
		buf.writeEnum(t.phase());
		buf.writeVarLong(t.food());
		writeAmounts(buf, t.cargo());
		buf.writeVarInt(t.passengers());
		writeList(buf, t.cars(), FriendlyByteBuf::writeEnum);
		writeAmounts(buf, t.orders());
		writeList(buf, t.stops(), RealmPartCodec::writeStop);
		writeList(buf, t.choices(), RealmPartCodec::writeStop);
		writeOptional(buf, t.noWayTo(), FriendlyByteBuf::writeUtf);
	}

	private static ViewPart.TrainRow readTrain(FriendlyByteBuf buf) {
		return new ViewPart.TrainRow(buf.readVarInt(), buf.readEnum(TrainPhase.class), buf.readVarLong(),
			readAmounts(buf), buf.readVarInt(), readList(buf, b -> b.readEnum(CarKind.class)), readAmounts(buf),
			readList(buf, RealmPartCodec::readStop), readList(buf, RealmPartCodec::readStop),
			readOptional(buf, FriendlyByteBuf::readUtf));
	}

	private static void writeStop(FriendlyByteBuf buf, ViewPart.StopRow stop) {
		buf.writeVarInt(stop.villageId());
		buf.writeUtf(stop.name());
	}

	private static ViewPart.StopRow readStop(FriendlyByteBuf buf) {
		return new ViewPart.StopRow(buf.readVarInt(), buf.readUtf());
	}

	private static ViewPart.LineRow readLine(FriendlyByteBuf buf) {
		return new ViewPart.LineRow(buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readEnum(EdgeStatus.class),
			buf.readDouble(), buf.readDouble(), buf.readVarLong(), readList(buf, RealmPartCodec::readTrain),
			buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readBoolean(), buf.readVarInt(),
			buf.readVarInt(), buf.readBoolean(), readList(buf, RealmPartCodec::readQuote),
			buf.readBoolean(), buf.readBoolean(), buf.readVarInt());
	}

	private static void writeQuote(FriendlyByteBuf buf, ViewPart.QuoteRow quote) {
		buf.writeVarInt(quote.costs().tracks());
		buf.writeVarLong(quote.costs().track());
		buf.writeVarLong(quote.costs().earthwork());
		buf.writeVarLong(quote.costs().bridges());
		buf.writeVarLong(quote.costs().cantilevers());
		buf.writeVarLong(quote.costs().quotedAt());
		RailSyncPayload.writeJoints(buf, quote.costs().joints());
		buf.writeVarInt(quote.costs().bridgeTracks());
		buf.writeVarLong(quote.expiresInTicks());
	}

	private static ViewPart.QuoteRow readQuote(FriendlyByteBuf buf) {
		LineQuote costs = new LineQuote(buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(),
			buf.readVarLong(), buf.readVarLong(), RailSyncPayload.readJoints(buf), buf.readVarInt());
		return new ViewPart.QuoteRow(costs, buf.readVarLong());
	}

	private static void writeAmounts(FriendlyByteBuf buf, Map<String, Long> amounts) {
		writeList(buf, List.copyOf(amounts.entrySet()), (c, e) -> {
			c.writeUtf(e.getKey());
			c.writeVarLong(e.getValue());
		});
	}

	private static Map<String, Long> readAmounts(FriendlyByteBuf buf) {
		Map<String, Long> amounts = new TreeMap<>();
		readList(buf, c -> Map.entry(c.readUtf(), c.readVarLong())).forEach(e -> amounts.put(e.getKey(), e.getValue()));
		return amounts;
	}

	public static <T> void writeList(FriendlyByteBuf buf, List<T> list, BiConsumer<FriendlyByteBuf, T> writer) {
		buf.writeVarInt(list.size());
		list.forEach(item -> writer.accept(buf, item));
	}

	public static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
		return readList(buf, reader, DEFAULT_MAX_LIST_SIZE);
	}

	public static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader, int maxSize) {
		int size = buf.readVarInt();
		if (size < 0 || size > maxSize) {
			throw new DecoderException("List size " + size + " out of bounds [0, " + maxSize + "]");
		}
		List<T> list = new ArrayList<>(Math.min(size, 256));
		for (int i = 0; i < size; i++) {
			list.add(reader.apply(buf));
		}
		return list;
	}

	public static <T> void writeOptional(FriendlyByteBuf buf, Optional<T> value, BiConsumer<FriendlyByteBuf, T> writer) {
		buf.writeBoolean(value.isPresent());
		value.ifPresent(v -> writer.accept(buf, v));
	}

	public static <T> Optional<T> readOptional(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
		return buf.readBoolean() ? Optional.of(reader.apply(buf)) : Optional.empty();
	}

	public static void writeRleBytes(FriendlyByteBuf buf, byte[] data) {
		buf.writeVarInt(data.length);
		int i = 0;
		while (i < data.length) {
			int run = 1;
			while (i + run < data.length && run < MAX_RLE_RUN && data[i + run] == data[i]) {
				run++;
			}
			if (run >= 3) {
				buf.writeByte(-(run - 1));
				buf.writeByte(data[i]);
				i += run;
				continue;
			}
			int start = i;
			i++;
			while (i < data.length && i - start < MAX_RLE_RUN) {
				if (i + 2 < data.length && data[i] == data[i + 1] && data[i] == data[i + 2]) {
					break;
				}
				i++;
			}
			int count = i - start;
			buf.writeByte(count - 1);
			buf.writeBytes(data, start, count);
		}
	}

	public static byte[] readRleBytes(FriendlyByteBuf buf, int maxLength) {
		int length = buf.readVarInt();
		if (length < 0 || length > maxLength) {
			throw new DecoderException("Byte array length " + length + " out of bounds [0, " + maxLength + "]");
		}
		byte[] out = new byte[length];
		int pos = 0;
		while (pos < length) {
			int header = buf.readByte();
			if (header < 0) {
				int count = 1 - header;
				if (pos + count > length) {
					throw new DecoderException("RLE run overflows length " + length);
				}
				byte value = buf.readByte();
				for (int k = 0; k < count; k++) {
					out[pos++] = value;
				}
			} else {
				int count = header + 1;
				if (pos + count > length) {
					throw new DecoderException("RLE literal overflows length " + length);
				}
				buf.readBytes(out, pos, count);
				pos += count;
			}
		}
		return out;
	}
}
