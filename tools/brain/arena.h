#pragma once
#include <cmath>
#include <cstdint>

#define ANY __host__ __device__

constexpr int GRID = 48;
constexpr int CELLS = GRID * GRID;
constexpr float OPEN_MARGIN = 56;
constexpr int MOST_FIGHTERS = 24;
constexpr int MOST_ARROWS = 48;
constexpr int INPUTS = 48;
constexpr int OUTPUTS = 7;
constexpr int LEVELS = 4;
constexpr int WIDEST = 128;
constexpr int RULES = -1;
constexpr int UNREACHED = 255;
constexpr float PI = 3.14159265358979f;

enum Action : int8_t { HOLD, ATTACK, BLOCK, DODGE, COVER, BACK, HELP };

struct Level {
	int decisionTicks;
	int foes;
	bool friends;
	bool ground;
	int layerCount;
	int layers[5];
};

ANY inline Level levelOf(int level) {
	switch (level) {
		case 0: return {20, 1, false, false, 4, {INPUTS, 24, 24, OUTPUTS, 0}};
		case 1: return {10, 3, true, false, 5, {INPUTS, 50, 50, 50, OUTPUTS}};
		case 2: return {10, 3, true, true, 5, {INPUTS, 80, 80, 80, OUTPUTS}};
		default: return {5, 3, true, true, 5, {INPUTS, 128, 128, 128, OUTPUTS}};
	}
}

ANY inline bool seesInput(const Level& level, int input) {
	if (input < 33) {
		return input < 15 + level.foes * 6;
	}
	if (input < 39) {
		return level.friends;
	}
	return input < 47 && level.ground;
}

struct Ground {
	uint8_t wall[CELLS];
	uint8_t forest[CELLS];
	uint8_t height[CELLS];
	uint8_t exits[CELLS];
	bool open;
	float halfDistance;
};

struct Mind {
	int level;
	const float* close;
	const float* shooter;
};

struct Fighter {
	float x, z, homeX, homeZ, lookX, lookZ, goalX, goalZ;
	float health, lastDamage, damage, reach, armour, speed;
	float traits[4];
	float dealt;
	int interval, cooldown, protection, ammunition;
	int hits, hitsOnFriends, shots, idleTicks, postTicks, livedTicks;
	int target, shieldTicks, attackers, pushTicks;
	float pushX, pushZ;
	int8_t action, side;
	bool ranged, shield, straight, shieldRaised, aimedAt, friendInFront, counted, weaponWasUsed;
};

struct Arrow {
	float x, z, stepX, stepZ, left, rise, flown;
	int archer;
};

struct Battle {
	Fighter fighters[MOST_FIGHTERS];
	Arrow arrows[MOST_ARROWS];
	int count;
	int living[2];
	float morale[2];
	int arrowCount;
	int tick;
	int ground;
	int winner;
	int ownSide;
	int own;
	int opponent;
	bool over;
	bool attacks[2];
	bool strict[2];
	float backwards;
	uint32_t random;
};

ANY inline uint32_t nextRandom(uint32_t& state) {
	state = state * 747796405u + 2891336453u;
	uint32_t word = ((state >> ((state >> 28) + 4)) ^ state) * 277803737u;
	return (word >> 22) ^ word;
}

ANY inline float unit(uint32_t& state) {
	return (nextRandom(state) >> 8) * (1.0f / 16777216.0f);
}

ANY inline float between(uint32_t& state, float least, float most) {
	return least + (most - least) * unit(state);
}

ANY inline int whole(uint32_t& state, int least, int most) {
	return least + (int) (nextRandom(state) % (uint32_t) (most - least + 1));
}

ANY inline int sideX(int i) {
	constexpr int8_t ways[8] = {1, -1, 0, 0, 1, 1, -1, -1};
	return ways[i];
}

ANY inline int sideZ(int i) {
	constexpr int8_t ways[8] = {0, 0, 1, -1, 1, -1, 1, -1};
	return ways[i];
}

ANY inline bool inside(const Ground& ground, float x, float z) {
	float margin = ground.open ? OPEN_MARGIN : 0;
	return x >= -margin && z >= -margin && x < GRID + margin && z < GRID + margin;
}

ANY inline int cellAlong(float at) {
	return (int) fminf(fmaxf(at, 0), GRID - 1);
}

ANY inline int cellOf(float x, float z) {
	return cellAlong(z) * GRID + cellAlong(x);
}

ANY inline bool canStand(const Ground& ground, float x, float z) {
	return inside(ground, x, z) && !ground.wall[cellOf(x, z)];
}

ANY inline bool canStep(const Ground& ground, float x, float z, float toX, float toZ) {
	return canStand(ground, toX, toZ)
		&& (int) ground.height[cellOf(toX, toZ)] - (int) ground.height[cellOf(x, z)] <= 1;
}

ANY inline float lengthOf(float x, float z) {
	return sqrtf(x * x + z * z);
}

ANY inline bool clearLine(const Ground& ground, float x, float z, float toX, float toZ) {
	if (ground.open) {
		return true;
	}
	float from = ground.height[cellOf(x, z)] + 1.6f;
	float to = ground.height[cellOf(toX, toZ)] + 1.6f;
	int steps = (int) ceilf(lengthOf(toX - x, toZ - z) / 0.25f);
	for (int i = 1; i < steps; i++) {
		float part = (float) i / steps;
		float atX = x + (toX - x) * part;
		float atZ = z + (toZ - z) * part;
		if (!canStand(ground, atX, atZ) || ground.height[cellOf(atX, atZ)] > from + (to - from) * part) {
			return false;
		}
	}
	return true;
}

ANY inline bool canWalkStraight(const Ground& ground, float x, float z, float toX, float toZ) {
	if (ground.open) {
		return true;
	}
	int steps = (int) ceilf(lengthOf(toX - x, toZ - z) / 0.25f);
	float atX = x;
	float atZ = z;
	for (int i = 1; i <= steps; i++) {
		float nextX = x + (toX - x) * i / steps;
		float nextZ = z + (toZ - z) * i / steps;
		if (!canStep(ground, atX, atZ, nextX, nextZ)) {
			return false;
		}
		atX = nextX;
		atZ = nextZ;
	}
	return true;
}

ANY inline bool sees(const Ground& ground, float x, float z, float toX, float toZ) {
	bool forest = ground.forest[cellOf(x, z)] || ground.forest[cellOf(toX, toZ)];
	return lengthOf(toX - x, toZ - z) <= (forest ? 24.0f : 48.0f) && clearLine(ground, x, z, toX, toZ);
}

ANY inline bool coverNear(const Ground& ground, float x, float z, float dangerX, float dangerZ, float& coverX,
		float& coverZ) {
	if (ground.open) {
		return false;
	}
	for (int ring = 0; ring < 2; ring++) {
		float distance = ring == 0 ? 2.0f : 5.0f;
		for (int i = 0; i < 8; i++) {
			float angle = 2 * PI * i / 8;
			float atX = x + cosf(angle) * distance;
			float atZ = z + sinf(angle) * distance;
			if (canStand(ground, atX, atZ) && !clearLine(ground, atX, atZ, dangerX, dangerZ)) {
				coverX = atX;
				coverZ = atZ;
				return true;
			}
		}
	}
	return false;
}
