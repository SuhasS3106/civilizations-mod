const HORN_ORDERS = [
	["move", "Move"], ["hold", "Hold"], ["charge", "Charge"], ["retreat", "Retreat"], ["follow", "Follow me"],
	["column", "Column"], ["line", "Line"], ["loose", "Loose"], ["arc", "Arc"]
];

function orderBar(x, y, chosen, formation, off = []) {
	fill(x, y, 182, 22, "#25180E");
	outline(x, y, 182, 22, "#120B06");
	HORN_ORDERS.forEach(([name], i) => {
		const left = x + 1 + i * 20;
		const order = i < 5;
		const dim = off.includes(i + 1);
		const active = i + 1 === formation;
		fill(left, y + 1, 20, 20, dim ? "#2A211A" : active ? "#3D6890" : order ? "#4A2F1B" : "#22374A");
		outline(left, y + 1, 20, 20, dim ? "#4A3C2E" : order ? "callout_edge" : "#5E8AAE");
		symbol(name, left + 8, y + 9, dim ? "#7A6A56" : "banner_text");
		text(String(i + 1), left + 2, y + 3, dim ? "#7A6A56" : "banner_title");
	});
	const left = x + (chosen - 1) * 20;
	outline(left, y, 22, 22, "#FFFFFF");
	outline(left + 1, y + 1, 20, 20, "#FFFFFF");
}

function squadChips(x, y, squads, chosen) {
	squads.forEach((squad, i) => {
		const left = x + i * 46;
		const broken = squad.state === "BROKEN";
		callout(left, y, 44, 14, squad.name === chosen ? "#FFFFFF" : broken ? "#E0442F" : "callout_edge");
		if (broken) {
			fill(left + 1, y + 1, 42, 12, "#3E1610");
		}
		symbol(squad.unit, left + 3, y + 3, broken ? "banner_bad" : "banner_text");
		text(String(squad.men), left + 27, y + 3, broken ? "banner_bad" : "banner_text", { right: true });
		fill(left + 30, y + 4, 11, 6, "#000000");
		fill(left + 31, y + 5, Math.max(1, Math.round(9 * squad.morale / 100)), 4, moraleGlow(squad.morale));
	});
}

function orderPin(x, y, name) {
	const left = x - 7;
	const top = y - 20;
	plate(left - 1, top - 1, 16, 16, "callout_shadow");
	fill(left, top, 14, 14, "#FFFFFF");
	fill(left + 1, top + 1, 12, 12, "callout_gold");
	symbol(name, left + 3, top + 3, "ink");
	fill(x - 3, top + 14, 6, 1, "#FFFFFF");
	fill(x - 2, top + 15, 4, 1, "#FFFFFF");
	fill(x - 1, top + 16, 2, 2, "#FFFFFF");
}

function topBlock(x, z) {
	for (let y = TALL - 1; y >= 0; y--) {
		const type = at(x, y, z);
		if (type) {
			return { type, y };
		}
	}
	return { type: GRASS, y: 0 };
}

function fieldMap(left, top, w, h, fromX, fromZ, perBlock) {
	const columns = Math.ceil(w / perBlock);
	const rows = Math.ceil(h / perBlock);
	for (let dz = 0; dz < rows; dz++) {
		for (let dx = 0; dx < columns; dx++) {
			const x = fromX + dx;
			const z = fromZ + dz;
			const here = topBlock(x, z);
			const slope = here.y - topBlock(x, z - 1).y;
			const light = (1 + Math.max(-2, Math.min(2, slope)) * 0.13) * (0.94 + speck(x, z, 2) * 0.12);
			const base = here.type === GRASS ? [112, 158, 72] : BASE[here.type];
			const wide = Math.min(perBlock, w - dx * perBlock);
			const tall = Math.min(perBlock, h - dz * perBlock);
			fill(left + dx * perBlock, top + dz * perBlock, wide, tall,
				`rgb(${base.map(c => Math.min(255, Math.round(c * light))).join(",")})`);
		}
	}
	outline(left - 1, top - 1, w + 2, h + 2, "frame_edge");
	outline(left - 2, top - 2, w + 4, h + 4, "callout_shadow");
}

function mapBadge(x, y, unit, side, chosen) {
	if (chosen) {
		outline(x - 7, y - 7, 15, 15, "#FFFFFF");
	}
	fill(x - 6, y - 6, 13, 13, "header");
	fill(x - 5, y - 5, 11, 11, side);
	symbol(unit, x - 4, y - 4, "#FFFFFF");
}

function youMarker(x, y) {
	fill(x - 3, y - 3, 7, 7, "callout_shadow");
	fill(x - 2, y - 2, 5, 5, "#FFFFFF");
	fill(x - 1, y - 5, 3, 2, "#FFFFFF");
	fill(x - 1, y - 1, 3, 3, "#BD8B72");
}

const HORN_ENEMIES = [
	{ unit: "sword", men: 12, morale: 71, state: "", spot: [100, 70] },
	{ unit: "spear", men: 12, morale: 80, state: "", spot: [90, 63] }
];

const HORN_SPOTS = [[90, 82], [101.5, 80], [90.6, 89], [106.5, 88.5]];

function hornUnits() {
	return [
		...rank("spear", OWN, 90, 81, 11, 6, AWAY, { flag: true }),
		...rank("sword", OWN, 101, 79.5, 10, 5, AWAY),
		...rank("bow", OWN, 90.6, 88, 8, 8, AWAY, { gap: 1.5, loose: 0.5 }),
		...rank("militia", OWN, 106.5, 88, 4, 4, TOWARDS, { gap: 1.9, loose: 2.2, turn: 1.4 }),
		...rank("sword", FOE, 100, 70, 12, 6, TOWARDS, { flag: true, loose: 0.6 }),
		...rank("spear", FOE, 90, 63, 12, 6, TOWARDS, { flag: true })
	];
}

function hornMarkers(chosen) {
	HORN_ENEMIES.forEach(enemy => fieldMarker(enemy, { side: "foe", up: 3.4 }));
	SQUADS.forEach((squad, i) => fieldMarker({ ...squad, spot: HORN_SPOTS[i] },
		{ up: 3.1, chosen: squad.name === chosen }));
}
