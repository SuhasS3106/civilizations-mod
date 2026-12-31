package io.github.suhass3106.civilizations.sim.military.brain;

import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record Look(double x, double z, double lookX, double lookZ) {
	public static final double FAR = 64;
	public static final double MOST_AMMUNITION = 32;
	public static final double FULL_ARMOUR = 20;
	public static final double FRIEND_DISTANCE = 16;
	public static final double NEEDS_HELP_BELOW = 0.4;
	public static final double SHOOTER_BACKS_AWAY = 8;
	private static final double MOST_FRIENDS = 12;
	private static final double COVER_FAR = 8;
	private static final double HIGH = 4;
	private static final double SIDE_DISTANCE = 6;
	private static final double SIDE_PART = 0.5;
	private static final double LINE_WIDTH = 0.8;

	public record Friend(double x, double z, double healthPart) {
	}

	public record Place(double x, double z) {
	}

	public static Look at(double x, double z, double targetX, double targetZ) {
		double length = Math.hypot(targetX - x, targetZ - z);
		return length == 0 ? new Look(x, z, 1, 0) : new Look(x, z, (targetX - x) / length, (targetZ - z) / length);
	}

	private double distance(double toX, double toZ) {
		return Vec3d.horizontalDistance(x, z, toX, toZ);
	}

	private double forward(double toX, double toZ) {
		double length = distance(toX, toZ);
		return length == 0 ? 0 : ((toX - x) * lookX + (toZ - z) * lookZ) / length;
	}

	private double right(double toX, double toZ) {
		double length = distance(toX, toZ);
		return length == 0 ? 0 : ((toZ - z) * lookX - (toX - x) * lookZ) / length;
	}

	public Senses.Foe foe(double atX, double atZ, double healthPart, double reach, boolean aimsAtMe) {
		return new Senses.Foe(distance(atX, atZ) / FAR, forward(atX, atZ), right(atX, atZ), healthPart, reach / FAR,
			aimsAtMe ? 1 : 0);
	}

	public Senses.Duty attack(boolean strict) {
		return new Senses.Duty(0, 1, 0, strict ? 1 : 0, 0, 0, 0);
	}

	public Senses.Duty hold(boolean strict, double postX, double postZ) {
		return new Senses.Duty(1, 0, 0, strict ? 1 : 0, distance(postX, postZ) / FAR, forward(postX, postZ),
			right(postX, postZ));
	}

	public Senses.Friends friends(List<Friend> friends, double targetX, double targetZ) {
		Optional<Friend> nearest = friends.stream()
			.min(Comparator.comparingDouble(friend -> distance(friend.x, friend.z)));
		List<Friend> near = friends.stream()
			.filter(friend -> distance(friend.x, friend.z) <= FRIEND_DISTANCE).toList();
		return new Senses.Friends(
			nearest.map(friend -> distance(friend.x, friend.z) / FAR).orElse(1.0),
			nearest.map(friend -> forward(friend.x, friend.z)).orElse(0.0),
			nearest.map(friend -> right(friend.x, friend.z)).orElse(0.0),
			near.stream().anyMatch(friend -> friend.healthPart < NEEDS_HELP_BELOW) ? 1 : 0,
			near.size() / MOST_FRIENDS,
			friends.stream().anyMatch(friend -> isInLine(friend, targetX, targetZ)) ? 1 : 0);
	}

	public boolean isInLine(Friend friend, double targetX, double targetZ) {
		double along = (friend.x - x) * lookX + (friend.z - z) * lookZ;
		double across = Math.abs((friend.z - z) * lookX - (friend.x - x) * lookZ);
		return along > 0 && along < distance(targetX, targetZ) && across < LINE_WIDTH;
	}

	public double openSide(List<Friend> friends) {
		boolean right = friends.stream().anyMatch(friend -> covers(friend, 1));
		boolean left = friends.stream().anyMatch(friend -> covers(friend, -1));
		return (left ? 1 : 0) - (right ? 1 : 0);
	}

	private boolean covers(Friend friend, int side) {
		return distance(friend.x, friend.z) <= SIDE_DISTANCE && side * right(friend.x, friend.z) > SIDE_PART;
	}

	public Senses.Land land(double heightAboveTarget, Optional<Place> cover, boolean inCover) {
		return new Senses.Land(heightAboveTarget / HIGH,
			cover.map(place -> distance(place.x, place.z) / COVER_FAR).orElse(1.0),
			cover.map(place -> forward(place.x, place.z)).orElse(0.0),
			cover.map(place -> right(place.x, place.z)).orElse(0.0),
			inCover ? 1 : 0);
	}
}
