const SQUADS = [
	{ slot: 1, name: "Oak Shields", unit: "spear", type: "Spearmen", men: 11, full: 12, morale: 82, state: "Hold, line", spot: [90, 82] },
	{ slot: 2, name: "Black Swans", unit: "sword", type: "Swordsmen", men: 10, full: 12, morale: 74, state: "Charge", spot: [101, 80] },
	{ slot: 3, name: "Long Bows", unit: "bow", type: "Archers", men: 8, full: 10, morale: 46, state: "Hold, loose", spot: [87.6, 87] },
	{ slot: 4, name: "River Levy", unit: "militia", type: "Militia", men: 4, full: 12, morale: 14, state: "BROKEN", spot: [105.5, 88] }
];

function moraleToken(value) {
	return value >= 60 ? "positive" : value >= 30 ? "accent" : "negative";
}

function moraleGlow(value) {
	return value >= 60 ? "#5BBF45" : value >= 30 ? "#E6B245" : "#E0442F";
}

function battleUnits() {
	return [
		...rank("spear", OWN, 90, 81, 11, 6, AWAY, { flag: true }),
		...rank("sword", OWN, 101, 79, 10, 5, AWAY, { flag: true }),
		...rank("bow", OWN, 91.5, 87, 8, 8, AWAY, { gap: 1.6, loose: 0.5 }),
		...rank("militia", OWN, 105.5, 88, 4, 4, TOWARDS, { gap: 1.9, loose: 2.2, turn: 1.4 }),
		...rank("sword", FOE, 101, 72, 12, 6, TOWARDS, { flag: true, loose: 0.6 }),
		...rank("spear", FOE, 91, 68, 12, 6, TOWARDS, { flag: true }),
		...rank("bow", FOE, 97, 62, 9, 9, TOWARDS, { gap: 1.9, loose: 0.7 }),
		...rank("militia", FOE, 112, 74, 8, 4, TOWARDS, { loose: 1.4, turn: 0.8 })
	];
}

const ENEMIES = [
	{ unit: "sword", spot: [101, 72], morale: 71, state: "" },
	{ unit: "spear", spot: [91, 68], morale: 80, state: "" },
	{ unit: "militia", spot: [112, 74], morale: 38, state: "" }
];

const FAR_ENEMIES = [
	{ unit: "sword", spot: [103, 65], morale: 71, state: "" },
	{ unit: "spear", spot: [91, 63], morale: 80, state: "" }
];

function farUnits() {
	return [
		...rank("spear", OWN, 90, 81, 11, 6, AWAY, { flag: true }),
		...rank("sword", OWN, 101, 81, 10, 5, AWAY, { flag: true }),
		...rank("bow", OWN, 91.5, 87, 8, 8, AWAY, { gap: 1.6, loose: 0.5 }),
		...rank("militia", OWN, 105.5, 88, 4, 4, TOWARDS, { gap: 1.9, loose: 2.2, turn: 1.4 }),
		...rank("sword", FOE, 103, 65, 12, 6, TOWARDS, { flag: true, loose: 0.6 }),
		...rank("spear", FOE, 91, 63, 12, 6, TOWARDS, { flag: true })
	];
}

function lookedAt() {
	const d = rayAt(WIDE / 2, HIGH / 2);
	const t = castWorld(d).t;
	return camera.pos.map((v, i) => v + d[i] * t);
}

function places(x, z, count, wide, rgbColour) {
	return rank("none", rgbColour, x, z, count, wide, 0, { loose: 0.001 }).map(unit =>
		({ kind: "ring", x: unit.x, z: unit.z, r: 0.42, w: 0.1, fill: 0.45, rgb: rgbColour }));
}

const BRIGHT = [150, 215, 255];
const WARM = [255, 214, 120];

function fieldView(mode) {
	let units = farUnits();
	if (mode === "above") {
		look(96, groundAt(96, 97) + 21, 97, 0.02, -0.86, 62);
		marks = [
			{ kind: "path", x: 90, z: 80, x2: 92.5, z2: 75, w: 0.28, head: true, rgb: BRIGHT },
			{ kind: "path", x: 101, z: 80, x2: 102, z2: 69, w: 0.28, head: true, rgb: WARM },
			{ kind: "path", x: 84.5, z: 71.6, x2: 98.2, z2: 71.6, w: 0.12, solid: true, rgb: [255, 255, 255] },
			...places(91.4, 72.6, 11, 9, BRIGHT)
		];
		renderScene(units);
		return;
	}
	if (mode === "ring") {
		look(94, groundAt(94, 99) + 9, 99, 0.03, -0.42);
		const [x, , z] = lookedAt();
		SQUADS[1].spot = [98.5, 87];
		units = [
			...rank("spear", OWN, 84.5, 84, 11, 6, AWAY, { flag: true }),
			...rank("bow", OWN, 84.5, 89, 8, 8, AWAY, { gap: 1.4, loose: 0.3 }),
			...rank("sword", OWN, 98.5, 87, 10, 5, AWAY),
			...rank("militia", OWN, 106.5, 88, 4, 4, TOWARDS, { gap: 1.9, loose: 2.2, turn: 1.4 }),
			...rank("sword", FOE, 103, 65, 12, 6, TOWARDS, { flag: true, loose: 0.6 }),
			...rank("spear", FOE, 91, 63, 12, 6, TOWARDS, { flag: true })
		];
		marks = [
			{ kind: "path", x: 97.6, z: 86, x2: x + 0.6, z2: z + 4, w: 0.2, head: true, rgb: BRIGHT },
			...places(x, z, 10, 5, BRIGHT)
		];
	} else {
		look(93, groundAt(93, 98) + 6.4, 98, 0.24, -0.15);
		units = units.filter(unit => unit.rgb !== FOE || unit.x < 98)
			.concat(rank("sword", FOE, 100, 70, 12, 6, TOWARDS, { flag: true, loose: 0.6 }));
		FAR_ENEMIES[0].spot = [100, 70];
		marks = [
			{ kind: "ring", x: 100, z: 70.8, r: 5.2, w: 0.2, fill: 0.16, rgb: [255, 120, 90] },
			{ kind: "path", x: 101, z: 79.5, x2: 100.5, z2: 76, w: 0.25, head: true, rgb: WARM }
		];
	}
	const context = renderScene(units);
	heldItem(context, mode === "horn" ? "horn" : "sword", mode === "horn" ? 760 : 770, mode === "horn" ? 400 : 370,
		mode === "horn" ? 190 : 210);
}

function battleView() {
	look(93, groundAt(93, 98) + 6.4, 98, 0.04, -0.27);
	const context = renderScene(battleUnits());
	heldItem(context, "sword", 770, 370, 210);
}

function battleMarkers(chosen = []) {
	ENEMIES.forEach(enemy => fieldMarker(enemy, { side: "foe", up: 3.4 }));
	SQUADS.forEach(squad => fieldMarker(squad, { up: 3.1, chosen: chosen.includes(squad.slot) }));
}

function pips(x, y, squad, columns = 12, token = "#7CC4F0") {
	for (let i = 0; i < squad.full; i++) {
		const left = x + i % columns * 5;
		const top = y + Math.floor(i / columns) * 6;
		fill(left, top, 4, 5, "#120B06");
		fill(left, top, 3, 4, i < squad.men ? token : "#5A4A3A");
	}
}

function fieldMarker(squad, options = {}) {
	const [x, y] = options.at || toGui(squad.spot[0], squad.spot[1], options.up ?? 4.6);
	const broken = squad.state === "BROKEN";
	const side = options.side || (broken ? "#6A6A6A" : "own");
	if (options.chosen) {
		outline(x - 10, y - 10, 20, 26, "#FFFFFF");
	}
	badge(squad.unit, x - 6, y - 7, side);
	plate(x - 11, y + 8, 22, 4, "#120B06");
	fill(x - 10, y + 9, Math.round(20 * squad.morale / 100), 2, moraleGlow(squad.morale));
	return [x, y];
}

function squadCard(squad, x, y, w, options = {}) {
	const broken = squad.state === "BROKEN";
	callout(x, y, w, 29, options.chosen ? "#FFFFFF" : broken ? "#E0442F" : "callout_edge");
	if (broken) {
		fill(x + 1, y + 1, w - 2, 27, "#3E1610");
	}
	text(String(squad.slot), x + 4, y + 4, "banner_title");
	symbol(squad.unit, x + 12, y + 3, broken ? "banner_bad" : "banner_text");
	text(squad.name, x + 24, y + 4, "banner_text", { max: w - 26 });
	pips(x + 4, y + 15, squad);
	plate(x + 4, y + 22, w - 8, 4, "#000000");
	fill(x + 5, y + 23, Math.round((w - 10) * squad.morale / 100), 2, moraleGlow(squad.morale));
	if (w > 100) {
		text(squad.state, x + w - 4, y + 13, broken ? "banner_bad" : "accent", { right: true });
	}
}
