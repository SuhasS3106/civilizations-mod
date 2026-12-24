package io.github.suhass3106.civilizations.sim.military.mind;

import java.util.List;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record Senses(Self self, Duty duty, List<Foe> foes, Friends friends, Land land, Group group) {
	public static final int INPUTS = 48;
	public static final int FOES = 3;

	public record Self(double health, double armour, double tiredness, double courage, double experience,
			double weaponReady, double ammunition, double underFire) {
		static final Self NONE = new Self(0, 0, 0, 0, 0, 0, 0, 0);

		DoubleStream inputs() {
			return DoubleStream.of(health, armour, tiredness, courage, experience, weaponReady, ammunition, underFire);
		}
	}

	public record Duty(double hold, double attack, double retreat, double strict, double postDistance,
			double postForward, double postRight) {
		static final Duty NONE = new Duty(0, 0, 0, 0, 0, 0, 0);

		DoubleStream inputs() {
			return DoubleStream.of(hold, attack, retreat, strict, postDistance, postForward, postRight);
		}
	}

	public record Foe(double distance, double forward, double right, double health, double reach, double aimsAtMe) {
		static final Foe NONE = new Foe(0, 0, 0, 0, 0, 0);

		DoubleStream inputs() {
			return DoubleStream.of(distance, forward, right, health, reach, aimsAtMe);
		}
	}

	public record Friends(double nearest, double forward, double right, double needHelp, double number,
			double inLineOfFire) {
		static final Friends NONE = new Friends(0, 0, 0, 0, 0, 0);

		DoubleStream inputs() {
			return DoubleStream.of(nearest, forward, right, needHelp, number, inLineOfFire);
		}
	}

	public record Land(double height, double coverDistance, double coverForward, double coverRight, double inCover) {
		static final Land NONE = new Land(0, 0, 0, 0, 0);

		DoubleStream inputs() {
			return DoubleStream.of(height, coverDistance, coverForward, coverRight, inCover);
		}
	}

	public record Group(double morale, double strength, double openSide, double askedForHelp) {
		static final Group NONE = new Group(0, 0, 0, 0);

		DoubleStream inputs() {
			return DoubleStream.of(morale, strength, openSide, askedForHelp);
		}
	}

	public static final Senses NONE = new Senses(Self.NONE, Duty.NONE, List.of(), Friends.NONE, Land.NONE, Group.NONE);

	public Senses {
		foes = foes.stream().limit(FOES).toList();
	}

	public double[] inputs() {
		DoubleStream threeFoes = IntStream.range(0, FOES)
			.mapToObj(i -> i < foes.size() ? foes.get(i) : Foe.NONE)
			.flatMapToDouble(Foe::inputs);
		return Stream.of(self.inputs(), duty.inputs(), threeFoes, friends.inputs(), land.inputs(), group.inputs())
			.flatMapToDouble(part -> part)
			.toArray();
	}
}
