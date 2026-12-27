#include "fight.h"
#include <algorithm>
#include <chrono>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <map>
#include <numeric>
#include <random>
#include <string>
#include <thread>
#include <thrust/copy.h>
#include <thrust/device_vector.h>
#include <thrust/sequence.h>
#include <vector>

constexpr int GROUNDS = 192;
constexpr int KINDS = 2;
constexpr int ELITES = 16;
constexpr int CHUNK_TICKS = 25;
constexpr int MOST_TICKS = 1200;
constexpr int VALIDATION_SETUPS = 512;
constexpr int REPORT_EVERY = 10;
constexpr int OLDER_WINNERS = 6;

static void check(cudaError_t error, const char* what) {
	if (error != cudaSuccess) {
		std::fprintf(stderr, "%s: %s\n", what, cudaGetErrorString(error));
		std::exit(1);
	}
}

template<typename Work>
static void parallel(int count, Work work) {
	int threads = std::max(1, (int) std::thread::hardware_concurrency() - 2);
	std::vector<std::thread> all;
	for (int t = 0; t < threads; t++) {
		all.emplace_back([=] {
			for (int i = t; i < count; i += threads) {
				work(i);
			}
		});
	}
	for (std::thread& thread : all) {
		thread.join();
	}
}

struct Outcome {
	float score;
	int result;
	float edge;
};

ANY inline float edgeOf(const Battle& battle) {
	float dealt[2] = {0, 0};
	for (int i = 0; i < battle.count; i++) {
		dealt[battle.fighters[i].side] += battle.fighters[i].dealt;
	}
	return (dealt[battle.ownSide] - dealt[1 - battle.ownSide]) / (battle.count * 10);
}

struct IsRunning {
	const Battle* battles;

	__device__ bool operator()(int index) const {
		return !battles[index].over;
	}
};

__global__ void fightOn(Battle* battles, const int* active, int count, const Ground* grounds, const uint8_t* ways,
		const Mind* minds, int lanes) {
	int place = blockIdx.x * lanes + threadIdx.x;
	if (threadIdx.x >= lanes || place >= count) {
		return;
	}
	int index = active[place];
	Battle& battle = battles[index];
	const uint8_t* own = ways + (size_t) battle.ground * CELLS * CELLS;
	Mind sides[2];
	sides[battle.ownSide] = minds[battle.own];
	sides[1 - battle.ownSide] = minds[battle.opponent];
	for (int i = 0; i < CHUNK_TICKS && !battle.over; i++) {
		step(battle, grounds[battle.ground], own, sides, MOST_TICKS);
	}
}

__global__ void judge(const Battle* battles, int count, Outcome* outcomes) {
	int index = blockIdx.x * blockDim.x + threadIdx.x;
	if (index >= count) {
		return;
	}
	const Battle& battle = battles[index];
	outcomes[index] = {scoreOf(battle), battle.winner < 0 ? 0 : battle.winner == battle.ownSide ? 1 : -1,
		edgeOf(battle)};
}

static void fill(uint8_t* cells, int fromX, int fromZ, int toX, int toZ, uint8_t value) {
	for (int z = std::max(0, fromZ); z <= std::min(GRID - 1, toZ); z++) {
		for (int x = std::max(0, fromX); x <= std::min(GRID - 1, toX); x++) {
			cells[z * GRID + x] = value;
		}
	}
}

static void makeGround(Ground& ground, uint32_t random) {
	std::memset(&ground, 0, sizeof ground);
	ground.halfDistance = (float) whole(random, 5, 18);
	ground.open = unit(random) < 0.25f;
	if (!ground.open) {
		for (int hills = whole(random, 0, 3); hills > 0; hills--) {
			int x = whole(random, 0, GRID - 8), z = whole(random, 0, GRID - 8);
			int width = whole(random, 4, 12), depth = whole(random, 4, 12);
			fill(ground.height, x, z, x + width, z + depth, 1);
			fill(ground.height, x + 2, z + 2, x + width - 2, z + depth - 2, 2);
		}
		for (int walls = whole(random, 2, 8); walls > 0; walls--) {
			int x = whole(random, 0, GRID - 1), z = whole(random, 0, GRID - 1), length = whole(random, 2, 10);
			bool across = unit(random) < 0.5f;
			fill(ground.wall, x, z, across ? x + length : x, across ? z : z + length, 1);
		}
		for (int woods = whole(random, 0, 2); woods > 0; woods--) {
			int x = whole(random, 0, GRID - 8), z = whole(random, 0, GRID - 8);
			fill(ground.forest, x, z, x + whole(random, 4, 14), z + whole(random, 4, 14), 1);
		}
		int left = (int) (GRID / 2 - ground.halfDistance), right = (int) (GRID / 2 + ground.halfDistance);
		for (uint8_t* cells : {ground.wall, ground.height}) {
			fill(cells, left - 5, 0, left + 1, GRID - 1, 0);
			fill(cells, right - 1, 0, right + 5, GRID - 1, 0);
		}
	}
	for (int cell = 0; cell < CELLS; cell++) {
		float x = cell % GRID + 0.5f, z = cell / GRID + 0.5f;
		for (int i = 0; i < 8 && !ground.wall[cell]; i++) {
			float dx = (float) sideX(i), dz = (float) sideZ(i);
			if (canStep(ground, x, z, x + dx, z + dz) && (dx == 0 || dz == 0
					|| (canStep(ground, x, z, x + dx, z) && canStep(ground, x, z, x, z + dz)))) {
				ground.exits[cell] |= (uint8_t) (1 << i);
			}
		}
	}
}

static void findWays(const Ground& ground, uint8_t* ways) {
	std::memset(ways, UNREACHED, (size_t) CELLS * CELLS);
	std::vector<int> queue(CELLS);
	for (int target = 0; target < CELLS; target++) {
		uint8_t* found = ways + (size_t) target * CELLS;
		int end = 1;
		queue[0] = target;
		found[target] = 0;
		for (int i = 0; i < end; i++) {
			int cell = queue[i];
			for (int side = 0; side < 8; side++) {
				int x = cell % GRID - sideX(side), z = cell / GRID - sideZ(side);
				if (x < 0 || z < 0 || x >= GRID || z >= GRID) {
					continue;
				}
				int from = z * GRID + x;
				if (found[from] == UNREACHED && (ground.exits[from] & (1 << side))) {
					found[from] = (uint8_t) std::min(254, found[cell] + 1);
					queue[end++] = from;
				}
			}
		}
	}
}

static float closeOnly = 0.3f;
static int warps = 2112;

static Battle makeBattle(const std::vector<Ground>& grounds, uint32_t random, bool equal, int ownSide) {
	Battle battle;
	std::memset(&battle, 0, sizeof battle);
	battle.ground = whole(random, 0, GROUNDS - 1);
	battle.ownSide = ownSide;
	battle.winner = -1;
	float order = unit(random);
	battle.attacks[ownSide] = equal || order < 0.8f;
	battle.attacks[1 - ownSide] = equal || order >= 0.8f || order < 0.65f;
	bool strict = unit(random) < 0.3f;
	battle.strict[0] = battle.strict[1] = strict;
	int each = whole(random, 4, 12);
	float mix = unit(random);
	int same = mix < closeOnly ? each : mix < 0.6f ? 0 : whole(random, 1, each - 1);
	bool swordsAgainstBows = unit(random) < 0.2f && !equal;
	int swordSide = whole(random, 0, 1);
	bool onTheOpenField = swordsAgainstBows && unit(random) < 0.75f;
	while (onTheOpenField && !grounds[battle.ground].open) {
		battle.ground = (battle.ground + 1) % GROUNDS;
	}
	Fighter sword{}, bow{};
	sword.damage = between(random, 4, 8);
	sword.interval = whole(random, 12, 30);
	sword.reach = between(random, 2.5f, 4);
	sword.armour = between(random, 0, 15);
	sword.shield = unit(random) < 0.6f;
	sword.speed = bow.speed = between(random, 0.2f, 0.28f);
	bow.ranged = true;
	bow.damage = between(random, 4, 8);
	bow.interval = whole(random, 30, 80);
	bow.reach = between(random, 12, 40);
	bow.armour = between(random, 0, 8);
	bow.ammunition = whole(random, 8, 40);
	bool likeTheGame = unit(random) < 0.6f;
	int width = likeTheGame ? 3 : whole(random, 3, 6);
	float spacing = likeTheGame ? 1 : between(random, 1, 1.8f);
	if (likeTheGame) {
		sword.damage = 6;
		sword.interval = 20;
		sword.reach = 2.5f;
		sword.armour = 7;
		sword.shield = true;
		bow.damage = 5;
		bow.interval = 40;
		bow.reach = 16;
		bow.armour = 3;
		bow.ammunition = 16;
		sword.speed = bow.speed = 0.25f;
	}
	float half = grounds[battle.ground].halfDistance;
	battle.count = 2 * each;
	battle.living[0] = battle.living[1] = each;
	battle.morale[0] = battle.morale[1] = 100;
	battle.backwards = between(random, 0.8f, 1.06f);
	for (int side = 0; side < 2; side++) {
		float way = side == 0 ? -1.0f : 1.0f;
		int close = !swordsAgainstBows ? same : side == swordSide ? each : 0;
		for (int i = 0; i < each; i++) {
			Fighter fighter = i < close ? sword : bow;
			int place = i < close ? i : i - close;
			float depth = place / width * spacing + 0.4f * unit(random) + (i < close || close == 0 ? 0 : 4);
			fighter.x = fighter.homeX = GRID / 2 + way * (half + depth);
			fighter.z = fighter.homeZ = GRID / 2 + (place % width - (width - 1) / 2.0f) * spacing
				+ 0.4f * (unit(random) - 0.5f);
			fighter.health = 20;
			fighter.target = -1;
			fighter.side = (int8_t) side;
			for (float& trait : fighter.traits) {
				trait = unit(random);
			}
			if (likeTheGame) {
				fighter.traits[0] = fighter.traits[1] = fighter.traits[2] = 0;
			}
			battle.fighters[side * each + i] = fighter;
		}
	}
	battle.random = random;
	return battle;
}

static size_t sizeOf(int level) {
	Level shape = levelOf(level);
	size_t size = 0;
	for (int i = 1; i < shape.layerCount; i++) {
		size += (size_t) (shape.layers[i - 1] + 1) * shape.layers[i];
	}
	return size;
}

using Weights = std::vector<float>;

struct Pair {
	int level;
	Weights nets[KINDS];
};

struct Member {
	Pair pair;
	double fitness = 0;
	int seen = 0;
};

class Gpu {
	const std::vector<Ground>& grounds;
	Ground* groundsThere = nullptr;
	uint8_t* waysThere = nullptr;

public:
	explicit Gpu(const std::vector<Ground>& made) : grounds(made) {
		check(cudaDeviceSetLimit(cudaLimitStackSize, 16384), "stack");
		size_t size = (size_t) CELLS * CELLS;
		std::vector<uint8_t> ways(size * GROUNDS);
		parallel(GROUNDS, [&, size](int i) { findWays(made[i], ways.data() + i * size); });
		check(cudaMalloc(&waysThere, ways.size()), "ways");
		check(cudaMemcpy(waysThere, ways.data(), ways.size(), cudaMemcpyHostToDevice), "copy ways");
		check(cudaMalloc(&groundsThere, sizeof(Ground) * GROUNDS), "grounds");
		check(cudaMemcpy(groundsThere, made.data(), sizeof(Ground) * GROUNDS, cudaMemcpyHostToDevice), "copy grounds");
	}

	std::vector<Outcome> fight(std::vector<Battle>& battles, const std::vector<const Pair*>& pairs) {
		size_t total = 0;
		for (const Pair* pair : pairs) {
			total += pair == nullptr ? 0 : KINDS * sizeOf(pair->level);
		}
		Weights joined;
		joined.reserve(total);
		std::vector<size_t> starts;
		for (const Pair* pair : pairs) {
			starts.push_back(joined.size());
			for (int kind = 0; pair != nullptr && kind < KINDS; kind++) {
				joined.insert(joined.end(), pair->nets[kind].begin(), pair->nets[kind].end());
			}
		}
		float* weightsThere;
		check(cudaMalloc(&weightsThere, std::max<size_t>(4, joined.size() * sizeof(float))), "weights");
		check(cudaMemcpy(weightsThere, joined.data(), joined.size() * sizeof(float), cudaMemcpyHostToDevice), "copy weights");
		std::vector<Mind> minds;
		for (size_t i = 0; i < pairs.size(); i++) {
			minds.push_back(pairs[i] == nullptr ? Mind{RULES, nullptr, nullptr}
				: Mind{pairs[i]->level, weightsThere + starts[i], weightsThere + starts[i] + sizeOf(pairs[i]->level)});
		}
		int count = (int) battles.size();
		Mind* mindsThere;
		Battle* battlesThere;
		Outcome* outcomesThere;
		check(cudaMalloc(&mindsThere, minds.size() * sizeof(Mind)), "minds");
		check(cudaMemcpy(mindsThere, minds.data(), minds.size() * sizeof(Mind), cudaMemcpyHostToDevice), "copy minds");
		check(cudaMalloc(&battlesThere, count * sizeof(Battle)), "battles");
		check(cudaMemcpy(battlesThere, battles.data(), count * sizeof(Battle), cudaMemcpyHostToDevice), "copy battles");
		check(cudaMalloc(&outcomesThere, count * sizeof(Outcome)), "outcomes");
		thrust::device_vector<int> active(count), next(count);
		thrust::sequence(active.begin(), active.end());
		int left = count;
		while (left > 0) {
			int lanes = std::min(32, (left + warps - 1) / warps);
			fightOn<<<(left + lanes - 1) / lanes, 32>>>(battlesThere, thrust::raw_pointer_cast(active.data()), left, groundsThere,
				waysThere, mindsThere, lanes);
			left = (int) (thrust::copy_if(active.begin(), active.begin() + left, next.begin(), IsRunning{battlesThere}) - next.begin());
			active.swap(next);
		}
		judge<<<(count + 63) / 64, 64>>>(battlesThere, count, outcomesThere);
		check(cudaGetLastError(), "fight");
		std::vector<Outcome> outcomes(count);
		check(cudaMemcpy(outcomes.data(), outcomesThere, count * sizeof(Outcome), cudaMemcpyDeviceToHost), "outcomes");
		cudaFree(weightsThere);
		cudaFree(mindsThere);
		cudaFree(battlesThere);
		cudaFree(outcomesThere);
		return outcomes;
	}

	std::vector<Battle> battles(int owns, int setups, const std::vector<int>& opponents, uint32_t seed, bool equal) const {
		std::vector<Battle> made(setups * 2);
		parallel(setups * 2, [&](int i) {
			made[i] = makeBattle(grounds, seed + 7919u * (i / 2), equal, i % 2);
			made[i].opponent = opponents[(i / 2) % opponents.size()];
		});
		std::vector<Battle> all((size_t) owns * made.size());
		parallel(owns, [&](int own) {
			for (size_t i = 0; i < made.size(); i++) {
				Battle& battle = all[own * made.size() + i];
				battle = made[i];
				battle.own = own;
			}
		});
		return all;
	}

	std::vector<Battle> twinBattles(int twins, int setups, const std::vector<int>& opponents, uint32_t seed, float equal) const {
		std::vector<Battle> all((size_t) twins * setups * 4);
		parallel(twins * setups, [&](int i) {
			uint32_t own = seed + 7919u * (uint32_t) i;
			uint32_t dice = own ^ 0x5bd1e995u;
			bool isEqual = unit(dice) < equal;
			int opponent = opponents[whole(dice, 0, (int) opponents.size() - 1)];
			for (int side = 0; side < 2; side++) {
				for (int twin = 0; twin < 2; twin++) {
					Battle& battle = all[(size_t) i * 4 + side * 2 + twin];
					battle = makeBattle(grounds, own, isEqual, side);
					battle.opponent = opponent;
					battle.own = i / setups * 2 + twin;
				}
			}
		});
		return all;
	}
};

struct Share {
	int wins = 0, draws = 0, losses = 0;

	double won() const {
		return 100.0 * wins / std::max(1, wins + draws + losses);
	}
};

static std::vector<Share> measure(Gpu& gpu, const std::vector<const Pair*>& owns, const Pair* opponent, uint32_t seed,
		int setups = VALIDATION_SETUPS) {
	std::vector<const Pair*> pairs = owns;
	pairs.push_back(opponent);
	std::vector<Battle> battles = gpu.battles((int) owns.size(), setups, {(int) owns.size()}, seed, true);
	std::vector<Outcome> outcomes = gpu.fight(battles, pairs);
	std::vector<Share> shares(owns.size());
	for (size_t i = 0; i < outcomes.size(); i++) {
		Share& share = shares[battles[i].own];
		(outcomes[i].result > 0 ? share.wins : outcomes[i].result < 0 ? share.losses : share.draws)++;
	}
	return shares;
}

static Pair firstPair(std::mt19937& random) {
	Pair pair{0, {}};
	Level shape = levelOf(0);
	for (Weights& net : pair.nets) {
		for (int layer = 1; layer < shape.layerCount; layer++) {
			bool last = layer == shape.layerCount - 1;
			float scale = (last ? 0.2f : 1.0f) / std::sqrt((float) shape.layers[layer - 1]);
			std::normal_distribution<float> noise(0, scale);
			for (int node = 0; node < shape.layers[layer]; node++) {
				net.push_back(last && node == ATTACK ? 0.5f : 0.0f);
				for (int i = 0; i < shape.layers[layer - 1]; i++) {
					net.push_back(noise(random));
				}
			}
		}
	}
	return pair;
}

static Weights grow(const Weights& old, int lower, int level, std::mt19937& random) {
	Level from = levelOf(lower), to = levelOf(level);
	int added = to.layerCount - from.layerCount;
	int lastHidden = from.layerCount - 2;
	std::vector<size_t> starts(from.layerCount, 0);
	for (int layer = 2; layer < from.layerCount; layer++) {
		starts[layer] = starts[layer - 1] + (size_t) (from.layers[layer - 2] + 1) * from.layers[layer - 1];
	}
	auto weight = [&](int layer, int node, int in) {
		return old[starts[layer] + (size_t) node * (from.layers[layer - 1] + 1) + in];
	};
	Weights made;
	for (int layer = 1; layer < to.layerCount; layer++) {
		bool last = layer == to.layerCount - 1;
		bool copies = last || layer <= lastHidden;
		int source = last ? from.layerCount - 1 : layer;
		std::normal_distribution<float> noise(0, 1.0f / std::sqrt((float) to.layers[layer - 1]));
		for (int node = 0; node < to.layers[layer]; node++) {
			bool known = copies ? node < from.layers[source] : node < from.layers[lastHidden];
			for (int in = 0; in <= to.layers[layer - 1]; in++) {
				float value = 0;
				if (!known) {
					value = in == 0 ? 0 : noise(random);
				} else if (!copies) {
					value = in == node + 1 ? 0.5f : 0;
				} else if (in <= from.layers[source - 1]) {
					bool hiddenFromLower = layer == 1 && in > 0 && !seesInput(from, in - 1);
					value = hiddenFromLower ? 0 : weight(source, node, in) * (last && in > 0 && added > 0 ? 2.0f : 1.0f);
				}
				made.push_back(value);
			}
		}
	}
	return made;
}

static void mutate(Weights& net, std::mt19937& random) {
	std::uniform_real_distribution<float> part(0, 1);
	const float shares[] = {1, 0.3f, 0.1f, 0.02f};
	float share = shares[random() % 4];
	std::normal_distribution<float> noise(0, 0.003f * std::pow(40.0f, part(random)) / std::sqrt(std::sqrt(share)));
	for (float& weight : net) {
		if (share == 1 || part(random) < share) {
			weight += noise(random);
		}
	}
}

static Pair child(const std::vector<Member>& elites, uint32_t seed, int trained) {
	std::mt19937 random(seed);
	auto pick = [&]() -> const Pair& { return elites[std::min(random() % elites.size(), random() % elites.size())].pair; };
	Pair made = pick();
	if (random() % 2 == 0) {
		const Pair& other = pick();
		for (int kind = 0; kind < KINDS; kind++) {
			for (size_t i = 0; i < made.nets[kind].size(); i++) {
				made.nets[kind][i] = random() & 1 ? made.nets[kind][i] : other.nets[kind][i];
			}
		}
	}
	int part = random() % 5;
	if (trained < KINDS) {
		mutate(made.nets[trained], random);
	} else if (part != 0) {
		mutate(made.nets[part < 3 ? 0 : 1], random);
	} else {
		mutate(made.nets[0], random);
		mutate(made.nets[1], random);
	}
	return made;
}

static void put(std::ofstream& out, uint32_t value, int bytes) {
	for (int i = bytes - 1; i >= 0; i--) {
		out.put((char) (value >> (8 * i)));
	}
}

static std::string fileOf(const std::string& folder, int kind, int level) {
	return folder + (kind == 0 ? "/close_" : "/shooter_") + std::to_string(level + 1) + ".bin";
}

static void save(const Pair& pair, const std::string& folder) {
	std::filesystem::create_directories(folder);
	Level shape = levelOf(pair.level);
	for (int kind = 0; kind < KINDS; kind++) {
		std::ofstream out(fileOf(folder, kind, pair.level), std::ios::binary);
		put(out, shape.layerCount, 1);
		for (int i = 0; i < shape.layerCount; i++) {
			put(out, shape.layers[i], 2);
		}
		for (float weight : pair.nets[kind]) {
			uint32_t bits;
			std::memcpy(&bits, &weight, sizeof bits);
			put(out, bits, 4);
		}
	}
}

static bool load(Pair& pair, int level, const std::string& folder) {
	pair.level = level;
	for (int kind = 0; kind < KINDS; kind++) {
		std::ifstream in(fileOf(folder, kind, level), std::ios::binary);
		if (!in) {
			return false;
		}
		in.ignore(1 + 2 * levelOf(level).layerCount);
		pair.nets[kind].resize(sizeOf(level));
		for (float& weight : pair.nets[kind]) {
			uint32_t bits = 0;
			for (int i = 0; i < 4; i++) {
				bits = bits << 8 | (uint32_t) (unsigned char) in.get();
			}
			std::memcpy(&weight, &bits, sizeof bits);
		}
	}
	return true;
}

static std::map<std::string, std::string> options(int count, char** words) {
	std::map<std::string, std::string> found{{"level", "1"}, {"generations", "200"}, {"population", "128"},
		{"setups", "64"}, {"seed", "1"}, {"folder", "build/brains"}, {"resume", "no"}, {"target", "72"},
		{"kind", "both"}, {"drawcost", "0"}, {"lower", "6"}, {"method", "genetic"}, {"rules", "2"}, {"noise", "0.03"},
		{"rate", "0.005"}, {"equal", "0.8"}, {"winpoints", "60"}, {"edgepoints", "40"}, {"seconds", "100000"},
		{"warps", "2112"}};
	for (int i = 1; i + 1 < count; i += 2) {
		found[words[i] + 2] = words[i + 1];
	}
	return found;
}

struct Climber {
	Weights slope, speed, spread, smooth;

	explicit Climber(const Weights& net) : slope(net.size()), speed(net.size()), spread(net.size()), smooth(net) {
	}

	void climb(Weights& net, int step, float rate) {
		float speedPart = 1 - std::pow(0.9f, (float) step), spreadPart = 1 - std::pow(0.99f, (float) step);
		float keep = std::min(0.95f, step / (step + 5.0f));
		for (size_t i = 0; i < net.size(); i++) {
			speed[i] = 0.9f * speed[i] + 0.1f * slope[i];
			spread[i] = 0.99f * spread[i] + 0.01f * slope[i] * slope[i];
			net[i] += rate * (speed[i] / speedPart) / (std::sqrt(spread[i] / spreadPart) + 1e-8f);
			smooth[i] = keep * smooth[i] + (1 - keep) * net[i];
		}
	}
};

static int climb(Gpu& gpu, std::map<std::string, std::string>& option, Pair centre, const Pair* lower, std::mt19937& random) {
	int twins = std::stoi(option["population"]) / 2, setups = std::stoi(option["setups"]);
	int trained = option["kind"] == "close" ? 0 : option["kind"] == "shooter" ? 1 : KINDS;
	float sigma = std::stof(option["noise"]), rate = std::stof(option["rate"]), equal = std::stof(option["equal"]);
	float winPoints = std::stof(option["winpoints"]), edgePoints = std::stof(option["edgepoints"]);
	double drawCost = std::stod(option["drawcost"]);
	uint32_t seed = (uint32_t) std::stoul(option["seed"]);
	std::vector<Climber> climbers{Climber(centre.nets[0]), Climber(centre.nets[1])};
	std::vector<Pair> members(twins * 2, centre);
	double best = measure(gpu, {&centre}, lower, seed + 99, 2 * VALIDATION_SETUPS)[0].won();
	auto begin = std::chrono::steady_clock::now();
	for (int generation = 1; generation <= std::stoi(option["generations"]); generation++) {
		uint32_t base = random();
		parallel(twins, [&](int twin) {
			std::mt19937 own(base + twin * 31u);
			std::normal_distribution<float> normal(0, sigma);
			for (int kind = 0; kind < KINDS; kind++) {
				bool still = trained < KINDS && kind != trained;
				const Weights& middle = centre.nets[kind];
				for (size_t i = 0; i < middle.size(); i++) {
					float step = still ? 0 : normal(own);
					members[twin * 2].nets[kind][i] = middle[i] + step;
					members[twin * 2 + 1].nets[kind][i] = middle[i] - step;
				}
			}
		});
		std::vector<const Pair*> pairs;
		for (const Pair& member : members) {
			pairs.push_back(&member);
		}
		std::vector<int> opponents(std::stoi(option["rules"]), (int) pairs.size());
		pairs.push_back(nullptr);
		if (lower != nullptr) {
			opponents.insert(opponents.end(), std::stoi(option["lower"]), (int) pairs.size());
			pairs.push_back(lower);
		}
		std::vector<Battle> battles = gpu.twinBattles(twins, setups, opponents, random(), equal);
		std::vector<Outcome> outcomes = gpu.fight(battles, pairs);
		std::vector<float> better(twins, 0);
		double mean = 0, wins = 0;
		for (size_t i = 0; i < outcomes.size(); i++) {
			const Battle& battle = battles[i];
			double value = outcomes[i].score;
			if (battle.attacks[battle.ownSide]) {
				value += winPoints * (outcomes[i].result > 0) + edgePoints * outcomes[i].edge - drawCost * (outcomes[i].result == 0);
			}
			better[battle.own / 2] += (float) (battle.own % 2 == 0 ? value : -value);
			mean += value / outcomes.size();
			wins += 100.0 * (outcomes[i].result > 0) / outcomes.size();
		}
		double spread = 0;
		for (float value : better) {
			spread += (double) value * value / twins;
		}
		float scale = 1 / (float) (std::sqrt(spread) * twins * sigma + 1e-9);
		for (int kind = 0; kind < KINDS; kind++) {
			if (trained < KINDS && kind != trained) {
				continue;
			}
			size_t size = centre.nets[kind].size();
			parallel((int) (size / 256 + 1), [&, size](int part) {
				size_t from = part * (size_t) 256, to = std::min(size, from + 256);
				std::fill(climbers[kind].slope.begin() + from, climbers[kind].slope.begin() + to, 0.0f);
				for (int twin = 0; twin < twins; twin++) {
					const Weights& net = members[twin * 2].nets[kind];
					for (size_t i = from; i < to; i++) {
						climbers[kind].slope[i] += better[twin] * scale * (net[i] - centre.nets[kind][i]);
					}
				}
			});
			climbers[kind].climb(centre.nets[kind], generation, rate);
		}
		double seconds = std::chrono::duration<double>(std::chrono::steady_clock::now() - begin).count();
		bool last = seconds > std::stod(option["seconds"]);
		if (generation % REPORT_EVERY != 0 && !last) {
			continue;
		}
		Pair smooth{centre.level, {climbers[0].smooth, climbers[1].smooth}};
		Share share = measure(gpu, {&smooth}, lower, seed + 99, 2 * VALIDATION_SETUPS)[0];
		Share rules = measure(gpu, {&smooth}, nullptr, seed + 98)[0];
		std::printf("generation %d: score %.1f, won %.1f%%, against the level below %.1f%% (%d draws of %d), against the rules %.1f%%, %.0f s\n",
			generation, mean, wins, share.won(), share.draws, 4 * VALIDATION_SETUPS, rules.won(), seconds);
		std::fflush(stdout);
		if (share.won() > best) {
			best = share.won();
			save(smooth, option["folder"]);
		}
		if (last || best >= std::stod(option["target"])) {
			break;
		}
	}
	std::printf("level %d: best %.1f%%\n", centre.level + 1, best);
	return 0;
}

int main(int count, char** words) {
	auto option = options(count, words);
	int level = std::stoi(option["level"]) - 1;
	int population = std::stoi(option["population"]);
	int setups = std::stoi(option["setups"]);
	uint32_t seed = (uint32_t) std::stoul(option["seed"]);
	std::string folder = option["folder"];
	int trained = option["kind"] == "close" ? 0 : option["kind"] == "shooter" ? 1 : KINDS;
	warps = std::stoi(option["warps"]);
	closeOnly = trained == 0 ? 0.6f : trained == 1 ? 0.0f : 0.3f;
	std::mt19937 random(seed * 1000003u + level);
	std::vector<Ground> grounds(GROUNDS);
	for (int i = 0; i < GROUNDS; i++) {
		makeGround(grounds[i], seed * 65537u + i * 104729u);
	}
	Gpu gpu(grounds);
	Pair lower{}, start{};
	bool hasLower = level > 0;
	if (hasLower && !load(lower, level - 1, folder)) {
		std::fprintf(stderr, "level %d needs level %d first\n", level + 1, level);
		return 1;
	}
	if (option["resume"] != "yes" || !load(start, level, folder)) {
		start = hasLower ? Pair{level, {grow(lower.nets[0], level - 1, level, random),
			grow(lower.nets[1], level - 1, level, random)}} : firstPair(random);
	}
	const Pair* measuredAgainst = hasLower ? &lower : nullptr;
	Share first = measure(gpu, {&start}, measuredAgainst, seed + 99)[0];
	std::printf("level %d starts with %.1f%% wins, %d draws of %d\n", level + 1, first.won(), first.draws,
		2 * VALIDATION_SETUPS);
	std::fflush(stdout);
	if (option["method"] == "climb") {
		return climb(gpu, option, start, measuredAgainst, random);
	}
	std::vector<Member> members{Member{start}};
	std::vector<Pair> older;
	double best = option["resume"] == "yes" ? first.won() : -1;
	double drawCost = std::stod(option["drawcost"]);
	for (int generation = 1; generation <= std::stoi(option["generations"]); generation++) {
		auto begin = std::chrono::steady_clock::now();
		int parents = (int) members.size();
		std::vector<Member> elites = members;
		members.resize(population);
		uint32_t base = random();
		parallel(population - parents, [&](int i) { members[parents + i].pair = child(elites, base + i * 31u, trained); });
		std::vector<const Pair*> pairs;
		for (const Member& member : members) {
			pairs.push_back(&member.pair);
		}
		std::vector<int> opponents;
		auto oppose = [&](const Pair* pair, int times) {
			for (int i = 0; i < times; i++) {
				opponents.push_back((int) pairs.size());
			}
			pairs.push_back(pair);
		};
		oppose(nullptr, hasLower ? OLDER_WINNERS / 2 : OLDER_WINNERS);
		if (hasLower) {
			oppose(&lower, std::stoi(option["lower"]));
		}
		for (const Pair& pair : older) {
			oppose(&pair, 1);
		}
		std::vector<Battle> battles = gpu.battles(population, setups, opponents, random(), false);
		std::vector<Outcome> outcomes = gpu.fight(battles, pairs);
		std::vector<double> scores(population, 0);
		for (size_t i = 0; i < outcomes.size(); i++) {
			double cost = outcomes[i].result == 0 ? drawCost : 0;
			scores[battles[i].own] += (outcomes[i].score - cost) / (2.0 * setups);
		}
		double mean = std::accumulate(scores.begin(), scores.end(), 0.0) / population;
		for (int i = 0; i < population; i++) {
			Member& member = members[i];
			member.seen = std::min(member.seen + 1, 6);
			member.fitness += (scores[i] - mean - member.fitness) / member.seen;
		}
		std::stable_sort(members.begin(), members.end(),
			[](const Member& a, const Member& b) { return a.fitness > b.fitness; });
		members.resize(ELITES);
		double seconds = std::chrono::duration<double>(std::chrono::steady_clock::now() - begin).count();
		if (generation % REPORT_EVERY != 0) {
			continue;
		}
		std::vector<const Pair*> champions;
		for (const Member& member : members) {
			champions.push_back(&member.pair);
		}
		std::vector<Share> shares = measure(gpu, champions, measuredAgainst, random());
		int winner = (int) (std::max_element(shares.begin(), shares.end(),
			[](const Share& a, const Share& b) { return a.wins < b.wins; }) - shares.begin());
		Share again = measure(gpu, {champions[winner]}, measuredAgainst, seed + 99)[0];
		Share rules = measure(gpu, {champions[winner]}, nullptr, seed + 98)[0];
		std::printf("generation %d: score %.1f, against the level below %.1f%% (%d draws), against the rules %.1f%%, %.2f s\n",
			generation, mean, again.won(), again.draws, rules.won(), seconds);
		std::fflush(stdout);
		older.push_back(*champions[winner]);
		if (older.size() > OLDER_WINNERS) {
			older.erase(older.begin());
		}
		if (again.won() > best) {
			best = again.won();
			save(*champions[winner], folder);
		}
		if (best >= std::stod(option["target"])) {
			break;
		}
	}
	std::printf("level %d: best %.1f%%\n", level + 1, best);
	return 0;
}
