function speck(a, b, c = 0) {
	let h = Math.imul(a, 374761393) ^ Math.imul(b, 668265263) ^ Math.imul(c, 1274126177);
	h = Math.imul(h ^ h >>> 13, 1274126177);
	return ((h ^ h >>> 16) >>> 0) / 4294967296;
}

function field(x, z, size, seed) {
	const gx = Math.floor(x / size);
	const gz = Math.floor(z / size);
	const fx = x / size - gx;
	const fz = z / size - gz;
	const a = speck(gx, gz, seed) * (1 - fx) + speck(gx + 1, gz, seed) * fx;
	const b = speck(gx, gz + 1, seed) * (1 - fx) + speck(gx + 1, gz + 1, seed) * fx;
	return a * (1 - fz) + b * fz;
}

const LANDS = [
	{ x: 112, z: 92, r: 48, side: "own" }, { x: 52, z: 50, r: 34, side: "own" }, { x: 62, z: 134, r: 32, side: "own" },
	{ x: 196, z: 66, r: 26, side: "own" }, { x: 300, z: 54, r: 44, side: "foe" }, { x: 268, z: 112, r: 34, side: "foe" }
];

const TOWNS = [
	{ x: 112, z: 92, name: "Brookfield", kingdom: "Eldermoor", side: "own" },
	{ x: 52, z: 50, name: "Hawkstone", side: "own" }, { x: 62, z: 134, name: "Fernhollow", side: "own" },
	{ x: 196, z: 66, name: "Ivybridge", side: "own" },
	{ x: 300, z: 54, name: "Dunwick", kingdom: "Varnmark", side: "foe" },
	{ x: 268, z: 112, name: "Coldbrook", side: "foe" }
];

function riverAt(z) {
	return 230 + Math.sin(z / 19) * 9 + Math.sin(z / 7) * 3;
}

function holder(x, z) {
	const cx = Math.floor(x / 4) * 4 + 2;
	const cz = Math.floor(z / 4) * 4 + 2;
	let best = null;
	let near = 1;
	LANDS.forEach(land => {
		const d = Math.hypot(cx - land.x, cz - land.z) / (land.r + (field(cx, cz, 14, 9) - 0.5) * 14);
		if (d < near) {
			near = d;
			best = land.side;
		}
	});
	return best;
}

function land(x, z) {
	const wet = Math.abs(x - riverAt(z));
	if (wet < 3.4) {
		return ["#3F76C4", "#3A6CB6"][speck(x, z, 1) > 0.6 ? 1 : 0];
	}
	const height = field(x, z, 40, 21) * 0.7 + field(x, z, 13, 22) * 0.3;
	const slope = height - (field(x - 1, z - 1, 40, 21) * 0.7 + field(x - 1, z - 1, 13, 22) * 0.3);
	const light = 1 + slope * 9;
	const wood = field(x, z, 24, 31) * 0.65 + field(x, z, 8, 32) * 0.35;
	let base = [112, 158, 72];
	if (height > 0.68) {
		base = height > 0.8 ? [168, 168, 166] : [128, 130, 122];
	} else if (wood > 0.56) {
		const crown = (x + (Math.floor(z / 3) % 2) * 2) % 4 < 2 && z % 3 < 2;
		base = crown ? [62, 112, 42] : [44, 84, 32];
	} else if (wet < 5) {
		base = [206, 194, 138];
	}
	const grain = 0.95 + speck(x, z, 2) * 0.1;
	return `rgb(${base.map(c => Math.round(c * light * grain)).join(",")})`;
}

const SEEN = [[112, 92, 86], [52, 50, 60], [62, 134, 60], [196, 66, 62], [262, 92, 40]];

function fog(x, z) {
	const wave = (field(x, z, 11, 41) - 0.5) * 16;
	return Math.min(...SEEN.map(([sx, sz, r]) => Math.hypot(x - sx, z - sz) - r + wave));
}

function drawMap(left, top, w, h, offX = 0, offZ = 0) {
	for (let dy = 0; dy < h; dy++) {
		for (let dx = 0; dx < w; dx++) {
			const x = dx + offX;
			const z = dy + offZ;
			fill(left + dx, top + dy, 1, 1, land(x, z));
			const side = holder(x, z);
			if (side) {
				const border = holder(x - 1, z) !== side || holder(x + 1, z) !== side || holder(x, z - 1) !== side
					|| holder(x, z + 1) !== side;
				fill(left + dx, top + dy, 1, 1, alpha(side, border ? 0.92 : 0.33));
			}
			const mist = fog(x, z);
			if (mist > 0) {
				const cloud = field(x, z, 9, 51) * 0.6 + field(x, z, 4, 52) * 0.4;
				fill(left + dx, top + dy, 1, 1, mix("map_fog_deep", "map_fog_light", Math.round(cloud * 6) / 6));
			} else if (mist > -4) {
				fill(left + dx, top + dy, 1, 1, alpha("map_fog_light", 0.45));
			}
		}
	}
	box(left - 1, top - 1, w + 2, h + 2, "rgba(0,0,0,0)", "frame_edge");
}

function townPins(left, top, w, h, offX = 0, offZ = 0, hidden = []) {
	TOWNS.filter(town => !hidden.includes(town.name)).forEach(town => {
		const x = left + town.x - offX;
		const y = top + town.z - offZ;
		if (x < left + 6 || x > left + w - 6 || y < top + 6 || y > top + h - 12) {
			return;
		}
		const r = town.kingdom ? 3 : 2;
		fill(x - r - 1, y - r - 1, 2 * r + 3, 2 * r + 3, "header");
		fill(x - r, y - r, 2 * r + 1, 2 * r + 1, town.side);
		if (town.kingdom) {
			fill(x - 1, y - 1, 3, 3, "callout_gold");
			text(town.kingdom, clampLabel(town.kingdom, x, left, w), y - r - 11, "banner_title", { shadow: true });
		}
		text(town.name, clampLabel(town.name, x, left, w), y + r + 3, "banner_text", { shadow: true });
	});
}

function clampLabel(label, middle, left, w) {
	const size = widthOf(label);
	return Math.max(left + 3, Math.min(left + w - size - 3, Math.round(middle - size / 2)));
}

function armyToken(x, y, unit, count, side, options = {}) {
	const w = 15 + widthOf(count) + 3;
	const left = x - Math.floor(w / 2);
	const top = y - 7;
	if (options.chosen) {
		outline(left - 2, top - 2, w + 4, 17, "#FFFFFF");
	}
	box(left, top, w, 13, options.old ? "#5B5B5B" : side, options.alarm ? "#FFFFFF" : "header");
	symbol(unit, left + 2, top + 2, options.old ? "#C9C9C9" : "#FFFFFF");
	text(count, left + 14, top + 3, options.old ? "#C9C9C9" : "#FFFFFF");
	fill(x - 1, top + 13, 3, 1, "header");
	fill(x, top + 14, 1, 1, "header");
}

function dots(points, token, size = 2, gap = 5) {
	for (let i = 1; i < points.length; i++) {
		const [x1, y1] = points[i - 1];
		const [x2, y2] = points[i];
		const length = Math.hypot(x2 - x1, y2 - y1);
		for (let t = 0; t < length; t += gap) {
			const x = Math.round(x1 + (x2 - x1) * t / length);
			const y = Math.round(y1 + (y2 - y1) * t / length);
			fill(x - 1, y - 1, size + 2, size + 2, "header");
			fill(x, y, size, size, token);
		}
	}
}

function mapControls(left, top, w, h) {
	callout(left + w - 19, top + 5, 14, 14);
	text("N", left + w - 14, top + 8, "banner_title");
	["-", "+"].forEach((label, i) => {
		callout(left + w - 19 - i * 15, top + h - 18, 12, 12);
		text(label, left + w - 13 - i * 15, top + h - 16, "banner_text", { center: true });
	});
}
