const SIZE = 192;
const TALL = 48;
const AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, BRICKS = 4, LOG = 5, LEAVES = 6, PLANKS = 7, PATH = 8, WATER = 9, WOOL = 10;
const BASE = {
	[GRASS]: [104, 150, 66], [DIRT]: [126, 92, 62], [STONE]: [126, 126, 126], [BRICKS]: [132, 131, 128],
	[LOG]: [98, 74, 44], [LEAVES]: [58, 104, 38], [PLANKS]: [160, 128, 78], [PATH]: [150, 124, 74],
	[WATER]: [58, 98, 190], [WOOL]: [46, 134, 193]
};

function hash(a, b, c = 0) {
	let h = Math.imul(a, 374761393) ^ Math.imul(b, 668265263) ^ Math.imul(c, 1274126177);
	h = Math.imul(h ^ h >>> 13, 1274126177);
	return ((h ^ h >>> 16) >>> 0) / 4294967296;
}

function smooth(x, z, size, seed) {
	const gx = Math.floor(x / size);
	const gz = Math.floor(z / size);
	let fx = x / size - gx;
	let fz = z / size - gz;
	fx = fx * fx * (3 - 2 * fx);
	fz = fz * fz * (3 - 2 * fz);
	const top = hash(gx, gz, seed) * (1 - fx) + hash(gx + 1, gz, seed) * fx;
	const low = hash(gx, gz + 1, seed) * (1 - fx) + hash(gx + 1, gz + 1, seed) * fx;
	return top * (1 - fz) + low * fz;
}

const blocks = new Uint8Array(SIZE * SIZE * TALL);
const heights = new Uint8Array(SIZE * SIZE);

function put(x, y, z, type) {
	if (x >= 0 && z >= 0 && y >= 0 && x < SIZE && z < SIZE && y < TALL) {
		blocks[(y * SIZE + z) * SIZE + x] = type;
	}
}

function at(x, y, z) {
	return x < 0 || z < 0 || y < 0 || x >= SIZE || z >= SIZE || y >= TALL ? AIR : blocks[(y * SIZE + z) * SIZE + x];
}

function groundAt(x, z) {
	return heights[Math.floor(z) * SIZE + Math.floor(x)] + 1;
}

function tree(x, z, tall) {
	const y = groundAt(x, z);
	for (let dy = 2; dy < tall + 3; dy++) {
		const reach = dy > tall ? 1 : 2;
		for (let dx = -reach; dx <= reach; dx++) {
			for (let dz = -reach; dz <= reach; dz++) {
				if (Math.abs(dx) + Math.abs(dz) < reach * 2 || hash(x + dx, z + dz, dy) > 0.6) {
					put(x + dx, y + dy, z + dz, LEAVES);
				}
			}
		}
	}
	for (let dy = 0; dy < tall; dy++) {
		put(x, y + dy, z, LOG);
	}
}

function buildWorld() {
	for (let z = 0; z < SIZE; z++) {
		for (let x = 0; x < SIZE; x++) {
			const far = Math.max(0, 70 - z) / 70;
			const side = Math.max(0, Math.abs(x - 96) - 34) / 62;
			const rise = smooth(x, z, 26, 1) * 4 + far * far * 20 * smooth(x, z, 22, 2) + side * 9 * smooth(x, z, 18, 3);
			const top = Math.floor(8 + rise * (z > 72 && Math.abs(x - 96) < 34 ? 0.45 : 1));
			heights[z * SIZE + x] = top;
			for (let y = 0; y <= top; y++) {
				put(x, y, z, y === top ? GRASS : y > top - 3 ? DIRT : STONE);
			}
			const road = 96 + Math.sin(z / 17) * 5;
			if (Math.abs(x - road) < 1.6 && z < 150) {
				put(x, top, z, PATH);
			}
		}
	}
	for (let i = 0; i < 260; i++) {
		const x = Math.floor(hash(i, 5) * (SIZE - 8)) + 4;
		const z = Math.floor(hash(i, 9) * (SIZE - 8)) + 4;
		if (Math.abs(x - 96) > 30 || z < 52) {
			tree(x, z, 4 + Math.floor(hash(i, 12) * 3));
		}
	}
	for (let x = 108; x < 150; x++) {
		const z = 58;
		const y = groundAt(x, z);
		for (let dz = 0; dz < 2; dz++) {
			for (let dy = -3; dy < 6; dy++) {
				put(x, y + dy, z + dz, BRICKS);
			}
			if (x % 2 === 0) {
				put(x, y + 6, z + dz, BRICKS);
			}
		}
	}
	for (const [cx, cz] of [[108, 57], [150, 57]]) {
		const y = groundAt(cx, cz);
		for (let dx = -3; dx <= 3; dx++) {
			for (let dz = -3; dz <= 3; dz++) {
				for (let dy = -4; dy < 11; dy++) {
					put(cx + dx, y + dy, cz + dz, BRICKS);
				}
				if ((dx + dz) % 2 === 0 && Math.max(Math.abs(dx), Math.abs(dz)) === 3) {
					put(cx + dx, y + 11, cz + dz, BRICKS);
				}
			}
		}
	}
	for (const [hx, hz] of [[121, 46], [134, 48]]) {
		const y = groundAt(hx, hz);
		for (let dx = 0; dx < 9; dx++) {
			for (let dz = 0; dz < 7; dz++) {
				for (let dy = 0; dy < 6; dy++) {
					put(hx + dx, y + dy, hz + dz, dx % 8 === 0 && dz % 6 === 0 ? LOG : PLANKS);
				}
				for (let dy = 0; dy < 5; dy++) {
					if (dz >= dy - 1 && dz <= 7 - dy) {
						put(hx + dx, y + 6 + dy, hz + dz, LOG);
					}
				}
			}
		}
	}
}

const PARTS = {
	body: [
		{ from: [-4, 24, -4], to: [4, 34, 4], skin: "head" },
		{ from: [-1, 23, 4], to: [1, 27, 6], skin: "nose" },
		{ from: [-4.5, 6, -3.2], to: [4.5, 24, 3.2], skin: "cloth" },
		{ from: [-4.5, 14, -3.3], to: [4.5, 15.5, 3.3], skin: "belt" },
		{ from: [-4, 0, -2], to: [-0.2, 6, 2], skin: "boot" },
		{ from: [0.2, 0, -2], to: [4, 6, 2], skin: "boot" },
		{ from: [-7, 15, -1], to: [-4.5, 23, 3], skin: "sleeve" },
		{ from: [4.5, 15, -1], to: [7, 23, 3], skin: "sleeve" }
	],
	sword: [
		{ from: [5, 16, 4], to: [6.4, 18, 6], skin: "wood" },
		{ from: [4, 18, 4.3], to: [7.4, 19.2, 5.7], skin: "iron" },
		{ from: [5, 19, 4.5], to: [6.4, 32, 5.5], skin: "steel" }
	],
	spear: [
		{ from: [5.2, 2, 4], to: [6.4, 42, 5.2], skin: "wood" },
		{ from: [4.7, 42, 3.7], to: [6.9, 47, 5.5], skin: "steel" }
	],
	level: [
		{ from: [5.2, 18, -10], to: [6.4, 19.2, 28], skin: "wood" },
		{ from: [4.7, 17.5, 28], to: [6.9, 19.7, 34], skin: "steel" }
	],
	bow: [
		{ from: [-6.6, 14, 6], to: [-5.4, 28, 7.4], skin: "wood" },
		{ from: [-6.6, 11, 4.2], to: [-5.4, 14, 6], skin: "wood" },
		{ from: [-6.6, 28, 4.2], to: [-5.4, 31, 6], skin: "wood" }
	],
	militia: [
		{ from: [5.2, 6, 4], to: [6.4, 34, 5.2], skin: "wood" },
		{ from: [3.4, 34, 4], to: [8.2, 35.2, 5.2], skin: "iron" },
		{ from: [3.4, 35, 4], to: [4.4, 40, 5.2], skin: "iron" },
		{ from: [7.2, 35, 4], to: [8.2, 40, 5.2], skin: "iron" }
	],
	flag: [
		{ from: [5.2, 2, 4], to: [6.6, 60, 5.4], skin: "wood" },
		{ from: [6.6, 40, 4.4], to: [22, 58, 5], skin: "banner" }
	],
	none: []
};
const SKINS = {
	head: [189, 139, 114], nose: [160, 112, 90], belt: [62, 42, 26], boot: [70, 52, 40], wood: [120, 86, 50],
	iron: [120, 124, 128], steel: [214, 220, 226]
};

const scene = document.getElementById("scene");
const WIDE = 960;
const HIGH = 540;
let camera;
let marks = [];
const depth = new Float32Array(WIDE * HIGH);

function look(x, y, z, yaw, pitch, fov = 70) {
	const cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
	camera = {
		pos: [x, y, z], f: [sy * cp, sp, -cy * cp], r: [cy, 0, sy], u: [-sy * sp, cp, cy * sp],
		k: HIGH / 2 / Math.tan(fov * Math.PI / 360)
	};
}

function dot(a, b) {
	return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
}

function toPixel(x, y, z) {
	const d = [x - camera.pos[0], y - camera.pos[1], z - camera.pos[2]];
	const w = dot(d, camera.f);
	return [WIDE / 2 + dot(d, camera.r) / w * camera.k, HIGH / 2 - dot(d, camera.u) / w * camera.k, w];
}

function toGui(x, z, up = 0) {
	const [px, py] = toPixel(x, groundAt(x, z) + up, z);
	return [Math.round(px / 2), Math.round(py / 2)];
}

function rayAt(px, py) {
	const a = (px + 0.5 - WIDE / 2) / camera.k;
	const b = (HIGH / 2 - py - 0.5) / camera.k;
	const d = [0, 1, 2].map(i => camera.f[i] + camera.r[i] * a + camera.u[i] * b);
	const n = Math.hypot(...d);
	return d.map(v => v / n);
}

function sky(d) {
	const t = Math.max(0, Math.min(1, d[1] * 2.2 + 0.1));
	return [184 - 66 * t, 208 - 42 * t, 246 - 2 * t];
}

function decal(base, x, z) {
	let out = base;
	for (const mark of marks) {
		let strength = 0;
		if (mark.kind === "ring") {
			const d = Math.hypot(x - mark.x, z - mark.z);
			strength = Math.abs(d - mark.r) < (mark.w || 0.09) ? 0.95 : d < mark.r ? mark.fill || 0 : 0;
		} else if (mark.kind === "path") {
			const vx = mark.x2 - mark.x, vz = mark.z2 - mark.z;
			const length = Math.hypot(vx, vz);
			const t = ((x - mark.x) * vx + (z - mark.z) * vz) / length;
			const away = Math.abs((x - mark.x) * vz - (z - mark.z) * vx) / length;
			strength = t > 0 && t < length && away < mark.w && (mark.solid || t % 1.6 < 0.95) ? 0.8 : 0;
			const tip = length - t;
			if (mark.head && t < length + 1.6 && tip < 0.2 && away < (1.6 + tip) * 0.9) {
				strength = 0.9;
			}
		} else if (mark.kind === "shade") {
			const d = Math.hypot(x - mark.x, z - mark.z);
			strength = d < mark.r ? 0.34 : 0;
		}
		if (strength) {
			out = out.map((v, i) => v + (mark.rgb[i] - v) * strength);
		}
	}
	return out;
}

function shadeBlock(type, face, hit, cell, distance) {
	let base = BASE[type];
	const u = Math.floor((face === 0 ? hit[2] : hit[0]) * 16);
	const v = Math.floor((face === 1 ? hit[2] : hit[1]) * 16);
	if (type === GRASS && face !== 1) {
		base = ((v % 16) + 16) % 16 > 11 + hash(u, 3) * 3 ? BASE[GRASS] : BASE[DIRT];
	}
	const detail = Math.max(0, 1 - distance / 60);
	let tone = 1 + (hash(u, v, type) - 0.5) * 0.3 * detail + (hash(cell[0], cell[1], cell[2]) - 0.5) * 0.08;
	const row = ((v % 16) + 16) % 16;
	const column = ((u % 16) + 16) % 16;
	if (type === BRICKS && detail > 0.15 && (row % 8 === 0 || (column + (row > 7 ? 8 : 0)) % 16 === 0)) {
		tone *= 0.78;
	}
	if (type === PLANKS && detail > 0.15 && row % 4 === 0) {
		tone *= 0.82;
	}
	if (type === LEAVES && hash(u >> 1, v >> 1, 77) > 0.7) {
		tone *= 0.72;
	}
	const light = face === 1 ? 1 : face === 2 ? 0.8 : 0.62;
	const lit = base.map(c => c * tone * light);
	return face === 1 && marks.length ? decal(lit, hit[0], hit[2]) : lit;
}

function castWorld(d) {
	const p = camera.pos;
	const cell = p.map(Math.floor);
	const step = d.map(v => v > 0 ? 1 : -1);
	const delta = d.map(v => Math.abs(1 / v));
	const next = d.map((v, i) => (v > 0 ? cell[i] + 1 - p[i] : p[i] - cell[i]) * delta[i]);
	let face = 1;
	let t = 0;
	for (let i = 0; i < 420; i++) {
		face = next[0] < next[1] ? next[0] < next[2] ? 0 : 2 : next[1] < next[2] ? 1 : 2;
		t = next[face];
		next[face] += delta[face];
		cell[face] += step[face];
		if (t > 230 || cell[1] < 0 || cell[1] >= TALL && step[1] > 0) {
			return null;
		}
		const type = at(cell[0], cell[1], cell[2]);
		if (type) {
			return { t, face, type, cell };
		}
	}
	return null;
}

function haze(rgbColour, d, distance) {
	const amount = Math.min(0.85, Math.max(0, (distance - 45) / 170));
	const far = sky(d);
	return rgbColour.map((v, i) => v + (far[i] - v) * amount);
}

function boxHit(o, d, part) {
	let near = -Infinity;
	let away = Infinity;
	let face = 0;
	for (let i = 0; i < 3; i++) {
		const a = (part.from[i] / 16 - o[i]) / d[i];
		const b = (part.to[i] / 16 - o[i]) / d[i];
		const low = Math.min(a, b);
		if (low > near) {
			near = low;
			face = i;
		}
		away = Math.min(away, Math.max(a, b));
	}
	return near < away && near > 0.05 ? { t: near, face } : null;
}

function skinColour(part, unit, local, face) {
	const cloth = unit.rgb;
	const u = Math.floor(local[0] * 16 + 8);
	const v = Math.floor(local[1] * 16);
	if (part.skin === "cloth" || part.skin === "sleeve") {
		return cloth.map(c => c * (0.92 + hash(u, v, 4) * 0.16));
	}
	if (part.skin === "banner") {
		return v > 44 && v < 50 ? [245, 230, 184] : cloth;
	}
	if (part.skin === "head" && face === 2 && local[2] > 0) {
		if (v === 29) {
			return [74, 47, 27];
		}
		if (v === 28 && (u === 6 || u === 9)) {
			return [44, 138, 60];
		}
		if (v === 28 && (u === 5 || u === 10)) {
			return [240, 240, 240];
		}
	}
	if (part.skin === "head" && v > 31) {
		return [92, 62, 44];
	}
	return SKINS[part.skin];
}

function drawUnit(image, unit) {
	const ground = unit.y ?? groundAt(unit.x, unit.z);
	const cos = Math.cos(unit.yaw), sin = Math.sin(unit.yaw);
	const parts = PARTS.body.concat(PARTS[unit.kind] || []);
	const reach = unit.kind === "level" ? 2.2 : 1.3;
	const tall = unit.kind === "flag" ? 3.9 : 3;
	let left = WIDE, right = 0, top = HIGH, low = 0;
	for (const dx of [-reach, reach]) {
		for (const dz of [-reach, reach]) {
			for (const dy of [0, tall]) {
				const [px, py, w] = toPixel(unit.x + dx, ground + dy, unit.z + dz);
				if (w < 0.2) {
					return;
				}
				left = Math.min(left, px);
				right = Math.max(right, px);
				top = Math.min(top, py);
				low = Math.max(low, py);
			}
		}
	}
	const rel = [camera.pos[0] - unit.x, camera.pos[1] - ground, camera.pos[2] - unit.z];
	const o = [rel[0] * cos - rel[2] * sin, rel[1], rel[0] * sin + rel[2] * cos];
	for (let py = Math.max(0, Math.floor(top)); py < Math.min(HIGH, low); py++) {
		for (let px = Math.max(0, Math.floor(left)); px < Math.min(WIDE, right); px++) {
			const ray = rayAt(px, py);
			const d = [ray[0] * cos - ray[2] * sin, ray[1], ray[0] * sin + ray[2] * cos];
			let best = null;
			for (const part of parts) {
				const hit = boxHit(o, d, part);
				if (hit && (!best || hit.t < best.t)) {
					best = { ...hit, part };
				}
			}
			const index = py * WIDE + px;
			if (best && best.t < depth[index]) {
				depth[index] = best.t;
				const local = o.map((v, i) => v + d[i] * best.t);
				const light = best.face === 1 ? 1.05 : best.face === 2 ? 0.88 : 0.7;
				const lit = skinColour(best.part, unit, local, best.face).map(c => c * light);
				paintPixel(image, index, haze(lit, ray, best.t));
			}
		}
	}
}

function paintPixel(image, index, value) {
	image.data[index * 4] = value[0];
	image.data[index * 4 + 1] = value[1];
	image.data[index * 4 + 2] = value[2];
	image.data[index * 4 + 3] = 255;
}

function renderScene(units) {
	scene.width = WIDE;
	scene.height = HIGH;
	const context = scene.getContext("2d");
	const image = context.createImageData(WIDE, HIGH);
	units.forEach(unit => marks.push({ kind: "shade", x: unit.x, z: unit.z, r: 0.45, rgb: [20, 30, 10] }));
	for (let py = 0; py < HIGH; py++) {
		for (let px = 0; px < WIDE; px++) {
			const d = rayAt(px, py);
			const hit = castWorld(d);
			const index = py * WIDE + px;
			depth[index] = hit ? hit.t : 1e9;
			paintPixel(image, index, hit ? haze(shadeBlock(hit.type, hit.face,
				camera.pos.map((v, i) => v + d[i] * hit.t), hit.cell, hit.t), d, hit.t) : sky(d));
		}
	}
	units.forEach(unit => drawUnit(image, unit));
	context.putImageData(image, 0, 0);
	return context;
}

const OWN = [46, 134, 193];
const FOE = [192, 57, 43];

function rank(kind, side, x, z, count, wide, yaw, options = {}) {
	return Array.from({ length: count }, (ignored, i) => {
		const jitter = options.loose || 0.12;
		return {
			kind: i === 0 && options.flag ? "flag" : kind, rgb: side,
			x: x + (i % wide - (Math.min(wide, count) - 1) / 2) * (options.gap || 1.35) + (hash(i, x | 0, 5) - 0.5) * jitter,
			z: z + Math.floor(i / wide) * (options.gap || 1.5) + (hash(i, z | 0, 6) - 0.5) * jitter,
			yaw: yaw + (hash(i, 8, z | 0) - 0.5) * (options.turn || 0.15)
		};
	});
}

const AWAY = Math.PI;
const TOWARDS = 0;

function heldItem(context, name, x, y, size) {
	const cell = size / 16;
	ICONS[name].forEach((row, dy) => [...row].forEach((c, dx) => {
		if (c !== "." && c !== "o") {
			context.fillStyle = PAINT[c];
			context.fillRect(Math.round(x + dx * cell), Math.round(y + dy * cell), Math.ceil(cell), Math.ceil(cell));
		}
	}));
}

buildWorld();
