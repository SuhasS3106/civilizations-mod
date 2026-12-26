#pragma once
#include "arena.h"

struct Bearing {
	float x, z, lookX, lookZ;

	ANY float distance(float toX, float toZ) const {
		return lengthOf(toX - x, toZ - z);
	}

	ANY float forward(float toX, float toZ) const {
		float length = distance(toX, toZ);
		return length == 0 ? 0 : ((toX - x) * lookX + (toZ - z) * lookZ) / length;
	}

	ANY float right(float toX, float toZ) const {
		float length = distance(toX, toZ);
		return length == 0 ? 0 : ((toZ - z) * lookX - (toX - x) * lookZ) / length;
	}

	ANY bool isInLine(float friendX, float friendZ, float range) const {
		float along = (friendX - x) * lookX + (friendZ - z) * lookZ;
		float across = fabsf((friendZ - z) * lookX - (friendX - x) * lookZ);
		return along > 0 && along < range && across < 0.8f;
	}
};

ANY inline Bearing bearing(const Fighter& self, const Fighter& target) {
	float length = lengthOf(target.x - self.x, target.z - self.z);
	return length == 0 ? Bearing{self.x, self.z, 1, 0}
		: Bearing{self.x, self.z, (target.x - self.x) / length, (target.z - self.z) / length};
}

ANY inline float distanceOf(const Fighter& a, const Fighter& b) {
	return lengthOf(a.x - b.x, a.z - b.z);
}

ANY inline bool canShoot(const Fighter& fighter) {
	return fighter.ranged && fighter.ammunition > 0;
}

ANY inline void setTarget(Battle& battle, int index, int enemy) {
	Fighter& self = battle.fighters[index];
	if (self.target >= 0) {
		battle.fighters[self.target].attackers--;
	}
	self.target = enemy;
	if (enemy >= 0) {
		battle.fighters[enemy].attackers++;
	}
}

ANY inline int nearestEnemy(const Battle& battle, const Fighter& self) {
	int nearest = -1;
	float best = 1e9f;
	for (int i = 0; i < battle.count; i++) {
		const Fighter& other = battle.fighters[i];
		if (other.side != self.side && other.health > 0 && distanceOf(self, other) < best) {
			best = distanceOf(self, other);
			nearest = i;
		}
	}
	return nearest;
}

ANY inline int bestTarget(const Battle& battle, const Fighter& self) {
	int bestEnemy = -1;
	float lowest = 1e9f;
	int most = self.interval / 10 > 1 ? self.interval / 10 : 1;
	for (int i = 0; i < battle.count; i++) {
		const Fighter& other = battle.fighters[i];
		if (other.side == self.side || other.health <= 0) {
			continue;
		}
		bool isCurrent = i == self.target;
		float score = distanceOf(self, other) + other.health / 20 * 4 + (other.attackers - (isCurrent ? 1 : 0)) * 3.0f
			- (isCurrent ? self.ranged ? 6.0f : 2.0f : 0.0f);
		if (score < lowest && (isCurrent || other.attackers < most)) {
			lowest = score;
			bestEnemy = i;
		}
	}
	return bestEnemy < 0 ? nearestEnemy(battle, self) : bestEnemy;
}

ANY inline int targetFor(const Battle& battle, const Fighter& self, const Fighter& from) {
	int nearest = -1;
	int nearestFree = -1;
	float best = 1e9f;
	float bestFree = 1e9f;
	int most = self.interval / 10 > 1 ? self.interval / 10 : 1;
	for (int i = 0; i < battle.count; i++) {
		const Fighter& other = battle.fighters[i];
		if (other.side == self.side || other.health <= 0) {
			continue;
		}
		float distance = distanceOf(from, other);
		if (distance < best) {
			best = distance;
			nearest = i;
		}
		if (distance < bestFree && (i == self.target || other.attackers < most)) {
			bestFree = distance;
			nearestFree = i;
		}
	}
	return nearestFree < 0 ? nearest : nearestFree;
}

ANY inline int weakestFriend(const Battle& battle, int self) {
	int weakest = self;
	for (int i = 0; i < battle.count; i++) {
		const Fighter& other = battle.fighters[i];
		if (i != self && other.side == battle.fighters[self].side && other.health > 0
				&& (weakest == self || other.health < battle.fighters[weakest].health)) {
			weakest = i;
		}
	}
	return weakest;
}

ANY inline bool friendInLine(const Battle& battle, int index, const Bearing& look, float range) {
	for (int i = 0; i < battle.count; i++) {
		const Fighter& other = battle.fighters[i];
		if (i != index && other.side == battle.fighters[index].side && other.health > 0
				&& look.isInLine(other.x, other.z, range)) {
			return true;
		}
	}
	return false;
}

ANY inline Action ruleAction(const Battle& battle, int index, bool seen) {
	const Fighter& self = battle.fighters[index];
	const Fighter& target = battle.fighters[self.target];
	float distance = distanceOf(self, target);
	if (!battle.attacks[self.side] && lengthOf(target.x - self.homeX, target.z - self.homeZ) > fmaxf(24, self.reach)) {
		return HOLD;
	}
	if (canShoot(self)) {
		bool mayShoot = self.cooldown == 0 && distance <= self.reach && seen && !self.friendInFront;
		return !mayShoot && distanceOf(self, battle.fighters[nearestEnemy(battle, self)]) < 6 ? BACK : ATTACK;
	}
	return self.cooldown > 0 && distance <= self.reach && self.shield ? BLOCK : ATTACK;
}

ANY inline void fillInputs(const Battle& battle, const Ground& ground, int index, bool seen, bool hasCover, float coverX,
		float coverZ, const Level& level, float* in) {
	const Fighter& self = battle.fighters[index];
	const Fighter& target = battle.fighters[self.target];
	Bearing look = bearing(self, target);
	for (int i = 0; i < INPUTS; i++) {
		in[i] = 0;
	}
	in[0] = self.health / 20;
	in[1] = self.armour / 20;
	in[2] = self.traits[0];
	in[3] = self.traits[1];
	in[4] = self.traits[2];
	in[5] = 1 - (float) self.cooldown / self.interval;
	in[6] = self.ammunition / 32.0f;
	in[7] = self.protection / 20.0f;
	bool attacks = battle.attacks[self.side];
	in[8] = attacks ? 0 : 1;
	in[9] = attacks ? 1 : 0;
	in[11] = battle.strict[self.side] ? 1 : 0;
	if (!attacks) {
		in[12] = look.distance(self.homeX, self.homeZ) / 64;
		in[13] = look.forward(self.homeX, self.homeZ);
		in[14] = look.right(self.homeX, self.homeZ);
	}
	int near[3] = {-1, -1, -1};
	float nearDistance[3] = {1e9f, 1e9f, 1e9f};
	int nearestFriend = -1;
	float friendDistance = 1e9f;
	int friendsNear = 0;
	bool needHelp = false, inLine = false, rightCovered = false, leftCovered = false;
	float range = look.distance(target.x, target.z);
	for (int i = 0; i < battle.count; i++) {
		const Fighter& other = battle.fighters[i];
		if (i == index || other.health <= 0) {
			continue;
		}
		float distance = distanceOf(self, other);
		if (other.side != self.side) {
			for (int k = 0; k < 3; k++) {
				if (distance < nearDistance[k]) {
					for (int m = 2; m > k; m--) {
						near[m] = near[m - 1];
						nearDistance[m] = nearDistance[m - 1];
					}
					near[k] = i;
					nearDistance[k] = distance;
					break;
				}
			}
			continue;
		}
		if (distance < friendDistance) {
			friendDistance = distance;
			nearestFriend = i;
		}
		if (distance <= 16) {
			friendsNear++;
			needHelp |= other.health < 8;
		}
		inLine |= look.isInLine(other.x, other.z, range);
		if (distance <= 6) {
			float right = look.right(other.x, other.z);
			rightCovered |= right > 0.5f;
			leftCovered |= right < -0.5f;
		}
	}
	for (int k = 0; k < level.foes; k++) {
		if (near[k] >= 0) {
			const Fighter& foe = battle.fighters[near[k]];
			float* at = in + 15 + 6 * k;
			at[0] = nearDistance[k] / 64;
			at[1] = look.forward(foe.x, foe.z);
			at[2] = look.right(foe.x, foe.z);
			at[3] = foe.health / 20;
			at[4] = foe.reach / 64;
			at[5] = foe.target == index ? 1 : 0;
		}
	}
	if (level.friends) {
		in[33] = nearestFriend < 0 ? 1 : friendDistance / 64;
		if (nearestFriend >= 0) {
			in[34] = look.forward(battle.fighters[nearestFriend].x, battle.fighters[nearestFriend].z);
			in[35] = look.right(battle.fighters[nearestFriend].x, battle.fighters[nearestFriend].z);
		}
		in[36] = needHelp ? 1 : 0;
		in[37] = friendsNear / 12.0f;
		in[38] = inLine ? 1 : 0;
	}
	if (level.ground) {
		in[39] = ((float) ground.height[cellOf(self.x, self.z)] - ground.height[cellOf(target.x, target.z)]) / 4;
		in[40] = hasCover ? look.distance(coverX, coverZ) / 8 : 1;
		in[41] = hasCover ? look.forward(coverX, coverZ) : 0;
		in[42] = hasCover ? look.right(coverX, coverZ) : 0;
		in[43] = seen ? 0 : 1;
		in[44] = 0.5f + self.traits[3] * 0.5f;
		in[45] = (float) battle.living[self.side] / (battle.living[0] + battle.living[1]);
		in[46] = (leftCovered ? 1.0f : 0.0f) - (rightCovered ? 1.0f : 0.0f);
	}
	for (int i = 0; i < INPUTS; i++) {
		in[i] = fminf(1, fmaxf(-1, in[i]));
	}
}

ANY inline void runNetwork(const Level& level, const float* weights, const float* in, float* out) {
	float now[WIDEST];
	float next[WIDEST];
	for (int i = 0; i < INPUTS; i++) {
		now[i] = in[i];
	}
	for (int layer = 1; layer < level.layerCount; layer++) {
		int from = level.layers[layer - 1];
		int nodes = level.layers[layer];
		bool hidden = layer < level.layerCount - 1;
		for (int node = 0; node < nodes; node++) {
			float sum = *weights++;
			for (int i = 0; i < from; i++) {
				sum += weights[i] * now[i];
			}
			weights += from;
			next[node] = hidden ? tanhf(sum) : sum;
		}
		for (int node = 0; node < nodes; node++) {
			now[node] = next[node];
		}
	}
	for (int i = 0; i < OUTPUTS; i++) {
		out[i] = now[i];
	}
}

constexpr float SHOOTER_BACKS_AWAY = 8;

ANY inline bool canStrike(const Battle& battle, const Fighter& self) {
	return self.cooldown == 0 && self.target >= 0 && distanceOf(self, battle.fighters[self.target]) <= self.reach;
}

ANY inline Action networkAction(const Battle& battle, const Ground& ground, int index, bool seen, const Mind& mind) {
	const Fighter& self = battle.fighters[index];
	const Fighter& target = battle.fighters[self.target];
	const Fighter& nearest = battle.fighters[nearestEnemy(battle, self)];
	Level level = levelOf(mind.level);
	float coverX = 0, coverZ = 0;
	bool hasCover = level.ground && coverNear(ground, self.x, self.z, target.x, target.z, coverX, coverZ);
	float in[INPUTS];
	float out[OUTPUTS];
	fillInputs(battle, ground, index, seen, hasCover, coverX, coverZ, level, in);
	runNetwork(level, canShoot(self) ? mind.shooter : mind.close, in, out);
	bool permitted[OUTPUTS] = {true, true, self.shield && !canStrike(battle, self), true, level.ground && (!seen || hasCover),
		!battle.strict[self.side] && (!canShoot(self) || !canShoot(nearest) && distanceOf(self, nearest) <= SHOOTER_BACKS_AWAY),
		battle.living[self.side] > 1};
	int best = -1;
	for (int i = 0; i < OUTPUTS; i++) {
		if (permitted[i] && out[i] == out[i] && (best < 0 || out[i] > out[best])) {
			best = i;
		}
	}
	return best < 0 ? HOLD : (Action) best;
}

ANY inline bool isAimedAt(const Battle& battle, int index) {
	for (int i = 0; i < battle.count; i++) {
		const Fighter& enemy = battle.fighters[i];
		if (enemy.side != battle.fighters[index].side && enemy.health > 0 && canShoot(enemy) && enemy.target == index
				&& enemy.cooldown <= 10) {
			return true;
		}
	}
	return false;
}

ANY inline void choose(Battle& battle, const Ground& ground, int index, const Mind& mind);

ANY inline void think(Battle& battle, const Ground& ground, int index, const Mind& mind) {
	Fighter& self = battle.fighters[index];
	bool weaponBecameReady = self.cooldown == 1;
	bool picksATarget = self.target < 0 || battle.fighters[self.target].health <= 0 || (battle.tick + index) % 10 == 0;
	self.cooldown = self.cooldown > 0 ? self.cooldown - 1 : 0;
	self.protection = self.protection > 0 ? self.protection - 1 : 0;
	int ticks = mind.level == RULES ? 10 : levelOf(mind.level).decisionTicks;
	int lastTarget = self.target;
	if (picksATarget) {
		setTarget(battle, index, bestTarget(battle, self));
	}
	if (picksATarget || weaponBecameReady) {
		const Fighter& target = battle.fighters[self.target];
		self.aimedAt = isAimedAt(battle, index);
		self.friendInFront = canShoot(self)
			&& friendInLine(battle, index, bearing(self, target), distanceOf(self, target));
	}
	bool lowersShield = mind.level != RULES && self.action == BLOCK && canStrike(battle, self);
	bool weaponWasUsed = self.weaponWasUsed;
	self.weaponWasUsed = false;
	if (self.target != lastTarget || weaponBecameReady || weaponWasUsed || lowersShield
			|| (battle.tick + index) % ticks == 0) {
		choose(battle, ground, index, mind);
	}
}

ANY inline void choose(Battle& battle, const Ground& ground, int index, const Mind& mind) {
	Fighter& self = battle.fighters[index];
	const Fighter* target = &battle.fighters[self.target];
	bool seen = sees(ground, self.x, self.z, target->x, target->z);
	self.action = mind.level == RULES ? ruleAction(battle, index, seen) : networkAction(battle, ground, index, seen, mind);
	if (self.action == HELP) {
		setTarget(battle, index, targetFor(battle, self, battle.fighters[weakestFriend(battle, index)]));
		target = &battle.fighters[self.target];
	}
	self.goalX = target->x;
	self.goalZ = target->z;
	self.straight = canWalkStraight(ground, self.x, self.z, self.goalX, self.goalZ);
}

ANY inline bool isFree(const Battle& battle, int index, float toX, float toZ) {
	const Fighter& self = battle.fighters[index];
	for (int i = 0; i < battle.count; i++) {
		const Fighter& other = battle.fighters[i];
		if (i != index && other.health > 0) {
			float now = (other.x - self.x) * (other.x - self.x) + (other.z - self.z) * (other.z - self.z);
			float then = (other.x - toX) * (other.x - toX) + (other.z - toZ) * (other.z - toZ);
			if (then < 0.36f && then < now) {
				return false;
			}
		}
	}
	return true;
}

constexpr float SLOW = 0.6f;
constexpr float SIDEWAYS = 0.42f;

ANY inline void walk(Battle& battle, const Ground& ground, int index, float wayX, float wayZ, float speedPart = 1) {
	constexpr float cosines[5] = {1, 0.70710678f, 0.70710678f, 0, 0};
	constexpr float sines[5] = {0, 0.70710678f, -0.70710678f, 1, -1};
	Fighter& self = battle.fighters[index];
	float length = lengthOf(wayX, wayZ);
	if (length == 0 || self.pushTicks > 0) {
		return;
	}
	float stepX = wayX / length * self.speed * speedPart;
	float stepZ = wayZ / length * self.speed * speedPart;
	for (int i = 0; i < 5; i++) {
		float toX = self.x + stepX * cosines[i] - stepZ * sines[i];
		float toZ = self.z + stepX * sines[i] + stepZ * cosines[i];
		if (canStep(ground, self.x, self.z, toX, toZ) && isFree(battle, index, toX, toZ)) {
			self.x = toX;
			self.z = toZ;
			return;
		}
	}
}

ANY inline void slide(Battle& battle, const Ground& ground, int index) {
	Fighter& self = battle.fighters[index];
	if (self.pushTicks == 0) {
		return;
	}
	self.pushTicks--;
	float toX = self.x + self.pushX;
	float toZ = self.z + self.pushZ;
	if (canStep(ground, self.x, self.z, toX, toZ) && isFree(battle, index, toX, toZ)) {
		self.x = toX;
		self.z = toZ;
	}
	self.pushX *= 0.87f;
	self.pushZ *= 0.87f;
}

ANY inline void approach(Battle& battle, const Ground& ground, const uint8_t* ways, int index) {
	Fighter& self = battle.fighters[index];
	if (self.straight) {
		const Fighter& target = battle.fighters[self.target];
		walk(battle, ground, index, target.x - self.x, target.z - self.z);
		return;
	}
	const uint8_t* toGoal = ways + (size_t) cellOf(self.goalX, self.goalZ) * CELLS;
	int from = cellOf(self.x, self.z);
	int best = from;
	for (int i = 0; i < 8; i++) {
		if (ground.exits[from] & (1 << i)) {
			int next = from + sideZ(i) * GRID + sideX(i);
			best = toGoal[next] < toGoal[best] ? next : best;
		}
	}
	walk(battle, ground, index, best % GRID + 0.5f - self.x, best / GRID + 0.5f - self.z);
}

struct Strike {
	int attacker;
	int target;
	float damage;
	float push;
};

struct Strikes {
	Strike all[MOST_FIGHTERS + MOST_ARROWS];
	int count;
};

ANY inline void attack(Battle& battle, const Ground& ground, const uint8_t* ways, int index, Strikes& strikes) {
	Fighter& self = battle.fighters[index];
	const Fighter& target = battle.fighters[self.target];
	float distance = distanceOf(self, target);
	if (canShoot(self)) {
		if (distance > self.reach || !sees(ground, self.x, self.z, target.x, target.z)) {
			approach(battle, ground, ways, index);
		} else if (self.friendInFront) {
			float way = index % 2 == 0 ? 1.0f : -1.0f;
			walk(battle, ground, index, -(target.z - self.z) * way, (target.x - self.x) * way, SIDEWAYS);
		} else if (self.cooldown == 0) {
			self.ammunition--;
			self.shots++;
			self.cooldown = self.interval;
			self.weaponWasUsed = true;
			if (battle.arrowCount < MOST_ARROWS) {
				float spread = (unit(battle.random) - unit(battle.random)) * 0.069f;
				float rise = (unit(battle.random) - unit(battle.random)) * 0.069f;
				float angle = atan2f(target.z - self.z, target.x - self.x) + spread;
				battle.arrows[battle.arrowCount++] = {self.x, self.z, cosf(angle) * 1.6f, sinf(angle) * 1.6f, distance + 4,
					rise, 0, index};
			}
		}
		return;
	}
	float reach = self.ranged ? 2 : self.reach;
	if (distance > reach || !clearLine(ground, self.x, self.z, target.x, target.z)) {
		self.shieldRaised = self.aimedAt;
		approach(battle, ground, ways, index);
	} else if (self.cooldown > 0) {
		self.shieldRaised = true;
	} else if (target.protection <= 10) {
		strikes.all[strikes.count++] = {index, self.target, self.ranged ? 3 : self.damage, 0.22f};
		self.cooldown = self.ranged ? 20 : self.interval;
		self.weaponWasUsed = true;
	}
}

ANY inline void takeCover(Battle& battle, const Ground& ground, int index) {
	const Fighter& self = battle.fighters[index];
	const Fighter& target = battle.fighters[self.target];
	if (!sees(ground, self.x, self.z, target.x, target.z)) {
		return;
	}
	float coverX, coverZ;
	if (coverNear(ground, self.x, self.z, target.x, target.z, coverX, coverZ)) {
		walk(battle, ground, index, coverX - self.x, coverZ - self.z, SLOW);
	} else {
		walk(battle, ground, index, self.x - target.x, self.z - target.z, SLOW);
	}
}

ANY inline void act(Battle& battle, const Ground& ground, const uint8_t* ways, int index, Strikes& strikes) {
	Fighter& self = battle.fighters[index];
	float toX = battle.fighters[self.target].x - self.x;
	float toZ = battle.fighters[self.target].z - self.z;
	float length = lengthOf(toX, toZ);
	if (length > 0) {
		self.lookX = toX / length;
		self.lookZ = toZ / length;
	}
	float fromHome = lengthOf(self.homeX - self.x, self.homeZ - self.z);
	self.livedTicks++;
	self.postTicks += fromHome <= 12 ? 1 : 0;
	self.shieldRaised = self.action == BLOCK;
	switch (self.action) {
		case HOLD:
			if (fromHome > 1.5f) {
				walk(battle, ground, index, self.homeX - self.x, self.homeZ - self.z, SLOW);
			} else {
				self.idleTicks++;
			}
			break;
		case BLOCK:
			break;
		case DODGE:
			walk(battle, ground, index, -toZ, toX, SIDEWAYS);
			break;
		case COVER:
			takeCover(battle, ground, index);
			break;
		case BACK: {
			const Fighter& nearest = battle.fighters[nearestEnemy(battle, self)];
			walk(battle, ground, index, self.x - nearest.x, self.z - nearest.z, battle.backwards);
			break;
		}
		default:
			attack(battle, ground, ways, index, strikes);
	}
	self.shieldTicks = self.shieldRaised ? self.shieldTicks + 1 : 0;
}

ANY inline bool arrowEnds(Battle& battle, const Ground& ground, Arrow& arrow, Strikes& strikes) {
	int hit = -1;
	float nearest = 1.6f * 1.6f;
	for (int i = 0; i < battle.count; i++) {
		const Fighter& body = battle.fighters[i];
		if (i == arrow.archer || body.health <= 0) {
			continue;
		}
		float dx = body.x - arrow.x;
		float dz = body.z - arrow.z;
		float along = dx * arrow.stepX + dz * arrow.stepZ;
		float across = fabsf(dx * arrow.stepZ - dz * arrow.stepX);
		if (along >= 0 && along <= nearest && across <= 0.45f * 1.6f) {
			hit = i;
			nearest = along;
		}
	}
	float toX = hit < 0 ? arrow.x + arrow.stepX : battle.fighters[hit].x;
	float toZ = hit < 0 ? arrow.z + arrow.stepZ : battle.fighters[hit].z;
	if (!canStand(ground, toX, toZ) || !clearLine(ground, arrow.x, arrow.z, toX, toZ)) {
		return true;
	}
	float high = arrow.rise * arrow.flown;
	if (hit >= 0 && high >= -0.6f && high <= 1.2f) {
		strikes.all[strikes.count++] = {arrow.archer, hit, battle.fighters[arrow.archer].damage, 0.29f};
		return true;
	}
	arrow.x += arrow.stepX;
	arrow.z += arrow.stepZ;
	arrow.left -= 1.6f;
	arrow.flown += 1.6f;
	return arrow.left <= 0 || high < -0.6f;
}

ANY inline float afterArmour(float damage, float armour) {
	float left = fminf(20, fmaxf(armour * 0.2f, armour - damage / 2));
	return damage * (1 - left / 25);
}

ANY inline void land(Battle& battle, const Strike& strike) {
	Fighter& attacker = battle.fighters[strike.attacker];
	Fighter& target = battle.fighters[strike.target];
	bool front = target.lookX * (attacker.x - target.x) + target.lookZ * (attacker.z - target.z) > 0;
	bool blocked = target.shieldTicks > 5 && target.shield && front;
	float damage = blocked ? 0 : strike.damage;
	float lost;
	if (target.protection > 10) {
		lost = damage <= target.lastDamage ? 0 : afterArmour(damage - target.lastDamage, target.armour);
		target.lastDamage = fmaxf(damage, target.lastDamage);
	} else {
		lost = afterArmour(damage, target.armour);
		target.lastDamage = damage;
		target.protection = 20;
		float awayX = target.x - attacker.x;
		float awayZ = target.z - attacker.z;
		float length = lengthOf(awayX, awayZ);
		if (!blocked && length > 0) {
			target.pushX = awayX / length * strike.push;
			target.pushZ = awayZ / length * strike.push;
			target.pushTicks = 10;
		}
	}
	target.health -= lost;
	if (target.side == attacker.side) {
		attacker.hitsOnFriends++;
	} else {
		attacker.hits++;
		attacker.dealt += lost;
	}
}

ANY inline void settle(Battle& battle) {
	int before[2] = {battle.living[0], battle.living[1]};
	int leader[2] = {-1, -1};
	for (int i = 0; i < battle.count; i++) {
		Fighter& fighter = battle.fighters[i];
		int side = fighter.side;
		if (fighter.counted) {
			continue;
		}
		leader[side] = leader[side] < 0 ? i : leader[side];
		if (fighter.health > 0) {
			continue;
		}
		float balance = fminf(1.5f, fmaxf(1, (float) before[1 - side] / battle.living[side]));
		float lost = 130.0f / battle.living[side] * balance + (leader[side] == i ? 15 : 0);
		battle.morale[side] = fmaxf(0, battle.morale[side] - lost);
		battle.living[side]--;
		fighter.counted = true;
		setTarget(battle, i, -1);
	}
}

ANY inline void step(Battle& battle, const Ground& ground, const uint8_t* ways, const Mind* minds, int mostTicks) {
	Strikes strikes;
	strikes.count = 0;
	for (int i = 0; i < battle.count; i++) {
		if (battle.fighters[i].health > 0) {
			think(battle, ground, i, minds[battle.fighters[i].side]);
			slide(battle, ground, i);
			act(battle, ground, ways, i, strikes);
		}
	}
	int kept = 0;
	for (int i = 0; i < battle.arrowCount; i++) {
		Arrow arrow = battle.arrows[i];
		if (!arrowEnds(battle, ground, arrow, strikes)) {
			battle.arrows[kept++] = arrow;
		}
	}
	battle.arrowCount = kept;
	for (int i = 0; i < strikes.count; i++) {
		land(battle, strikes.all[i]);
	}
	settle(battle);
	battle.tick++;
	bool beaten[2];
	for (int side = 0; side < 2; side++) {
		beaten[side] = battle.living[side] == 0 || battle.morale[side] < 20;
	}
	if (beaten[0] || beaten[1] || battle.tick >= mostTicks) {
		battle.over = true;
		battle.winner = beaten[0] == beaten[1] ? -1 : beaten[0] ? 1 : 0;
	}
}

ANY inline float scoreOf(const Battle& battle) {
	int side = battle.ownSide;
	float dealt = 0, enemies = 0, own = 0, alive = 0, hitsOnFriends = 0, idle = 0, post = 0, lived = 0, shots = 0, hits = 0;
	for (int i = 0; i < battle.count; i++) {
		const Fighter& fighter = battle.fighters[i];
		if (fighter.side != side) {
			enemies++;
			continue;
		}
		own++;
		alive += fighter.health > 0 ? 1 : 0;
		dealt += fighter.dealt;
		hitsOnFriends += fighter.hitsOnFriends;
		idle += fighter.idleTicks;
		post += fighter.postTicks;
		lived += fighter.livedTicks;
		shots += fighter.shots;
		hits += fighter.hits;
	}
	float damage = fminf(1, dealt / (enemies * 20));
	float order = battle.attacks[side] ? damage : post / fmaxf(1, lived);
	float win = battle.winner == side ? 1.0f : 0.0f;
	float penalty = fminf(10, hitsOnFriends) + fminf(5, 0.1f * fmaxf(0, shots - hits));
	penalty += battle.attacks[side] ? 5 * idle / fmaxf(1, lived) : 0;
	float kept = battle.attacks[side] ? win * alive / own : alive / own;
	return 40 * order + 30 * win + 20 * kept + 10 * damage - penalty;
}
