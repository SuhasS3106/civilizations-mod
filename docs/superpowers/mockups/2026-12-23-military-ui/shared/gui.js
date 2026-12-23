const THEME = {
	ink: "#24170A", ink_muted: "#5A4526", head: "#7A3E06", positive: "#27661A", negative: "#9B1F14",
	accent: "#D9A441", surface: "#E8D8B0", panel: "#F3E7C6", card: "#E6D3A3", stripe: "#EBDCB2",
	edge: "#9C7B45", track: "#BBA674", frame: "#4A2F1B", frame_light: "#6B4527", frame_edge: "#C9963C",
	header: "#2F1D0F", tab: "#5C3B20", tab_hover: "#7D5531", banner_text: "#F6E7B8", banner_title: "#FFD873",
	banner_bad: "#FF7A6B", map_unexplored: "#2B1E14", map_fog_deep: "#3B3F49", map_fog_light: "#B4B6B8",
	map_ring: "#F2E2B8", map_highlight: "#FFFFFF", callout_bg: "#25180EF0", callout_edge: "#B88B44",
	callout_shadow: "#120B06", callout_track: "#18100A", good_coins: "#E6B245", good_food: "#C4553A",
	good_wood: "#A9713A", good_ore: "#B08D78", good_metal: "#A9B7C4", good_other: "#7C9A5A",
	hud_gain: "#8CE36B", callout_gold: "#E6B245", white: "#FFFFFF", own: "#2E86C1", foe: "#C0392B",
	third: "#28B463", own_light: "#7CC4F0", foe_light: "#FF8F80"
};

const GLYPHS = {
	A: "ehvhhhh0", B: "uhuhhhu0", C: "ehggghe0", D: "uhhhhhu0", E: "vgsgggv0", F: "vgsgggg0", G: "fgjhhhe0",
	H: "hhvhhhh0", I: "s88888s0", J: "11111he0", K: "hisihhh0", L: "ggggggv0", M: "hrlhhhh0", N: "hpljhhh0",
	O: "ehhhhhe0", P: "uhugggg0", Q: "ehhhhid0", R: "uhuhhhh0", S: "fge11he0", T: "v4444440", U: "hhhhhhe0",
	V: "hhhhaa40", W: "hhhhlrh0", X: "ha4ahhh0", Y: "ha444440", Z: "v1248gv0",
	a: "00e1fhf0", b: "ggmphhu0", c: "00ehghe0", d: "11djhhf0", e: "00ehvgf0", f: "68u88880", g: "00fhhf1u",
	h: "ggmphhh0", i: "g0ggggg0", j: "10111hhe", k: "ggikoki0", l: "gggggg80", m: "00qllhh0", n: "00uhhhh0",
	o: "00ehhhe0", p: "00mphugg", q: "00djhf11", r: "00mpggg0", s: "00fge1u0", t: "8s888840", u: "00hhhhf0",
	v: "00hhha40", w: "00hhllf0", x: "00ha4ah0", y: "00hhhf1u", z: "00v248v0",
	0: "ehjlphe0", 1: "4c4444v0", 2: "eh168hv0", 3: "eh161he0", 4: "359hv110", 5: "vgu11he0", 6: "68guhhe0",
	7: "vh124440", 8: "ehhehhe0", 9: "ehhf12c0",
	".": "00000gg0", ",": "00000ggg", ":": "0gg00gg0", "!": "ggggg0g0", "?": "eh124040", "'": "gg000000",
	"\"": "kk000000", "-": "000v0000", "+": "0044v440", "/": "122488g0", "%": "hi2489h0", "(": "48ggg840",
	")": "g84448g0", "<": "248g8420", ">": "g84248g0", "=": "00v00v00", "#": "aavavaa0", "[": "sggggg s",
	"]": "s44444s0", "·": "000gg000", "×": "00ha4ah0", "&": "4a4dmid0"
};

const SYMBOLS = {
	sword: ["......###", ".....####", "....####.", "...####..", "#.####...", "#####....", ".###.....", "#.###....", "##..#...."],
	spear: ["......###", ".....####", "....#.##.", "...#..#..", "...#.....", "..#......", ".#.......", "#........", "........."],
	bow: ["..#####..", ".....###.", "#....#.##", ".#..#...#", "..##....#", "..##....#", ".#..#...#", "#....#.##", "....####."],
	militia: ["#..#..#..", "#..#..#..", "#..#..#..", "#######..", "...##....", "....##...", ".....##..", "......##.", ".......##"],
	horse: ["...#.....", "..####...", ".######..", "#######..", "###.####.", ".#..####.", "...#####.", "..######.", "..######."],
	ram: ["....#....", "...###...", "..#.#.#..", ".#..#..#.", "#########", "..######.", ".........", ".##...##.", ".##...##."],
	eye: [".........", "..#####..", ".#.....#.", "#..###..#", "#..###..#", "#..###..#", ".#.....#.", "..#####..", "........."],
	tent: ["....#....", "....#....", "...###...", "...###...", "..#####..", "..##.##..", ".###.###.", ".##...##.", "###...###"],
	wagon: [".#######.", ".#######.", ".#######.", ".#######.", "#########", ".##...##.", "#..#.#..#", "#..#.#..#", ".##...##."],
	skull: [".#######.", "#########", "#..###..#", "#..###..#", "####.####", ".#######.", ".#.#.#.#.", ".#.#.#.#.", "........."],
	move: ["....#....", "...###...", "..#####..", ".#######.", "...###...", "...###...", "...###...", "...###...", "........."],
	hold: ["#########", "#########", "#########", "#########", ".#######.", ".#######.", "..#####..", "...###...", "....#...."],
	charge: ["....#....", "...###...", "..##.##..", ".##.#.##.", "##.###.##", "..##.##..", ".##...##.", "##.....##", "........."],
	retreat: ["..#......", ".##......", "########.", ".##....##", "..#.....#", "........#", ".......##", "..######.", "........."],
	follow: ["....#....", "#...#...#", "##.###.##", "#########", "#########", ".#######.", ".........", ".#######.", "........."],
	column: ["..##.##..", "..##.##..", ".........", "..##.##..", "..##.##..", ".........", "..##.##..", "..##.##..", "........."],
	line: [".........", ".........", "##.##.##.", "##.##.##.", ".........", "##.##.##.", "##.##.##.", ".........", "........."],
	loose: ["##.....##", "##.....##", ".........", "...##....", "...##....", ".........", "##.....##", "##.....##", "........."],
	arc: ["...##....", "...##....", ".##..##..", ".##..##..", "........#", "##.....##", "##.....#.", ".........", "........."],
	crack: [".##..##..", "####.####", "###.#####", "####.####", ".##.####.", "..##.##..", "...#.#...", "....#....", "........."],
	heart: [".##...##.", "####.####", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....", "........."],
	coin: ["..#####..", ".##...##.", "##..#..##", "##..#..##", "##..#..##", "##..#..##", ".##...##.", "..#####..", "........."],
	food: ["....#....", "..#.#.#..", "..#####..", "..#.#.#..", "..#####..", "..#.#.#..", "..#####..", "....#....", "....#...."],
	clock: ["..#####..", ".#..#..#.", "#...#...#", "#...#...#", "#...###.#", "#.......#", ".#.....#.", "..#####..", "........."],
	lock: ["..#####..", ".##...##.", ".##...##.", "#########", "####.####", "####.####", "#########", "#########", "........."],
	road: ["##..#..##", "##.....##", "##..#..##", "##.....##", "##..#..##", "##.....##", "##..#..##", "##.....##", "........."],
	escort: ["###...###", "#.......#", "#..###..#", "...###...", "...###...", "#..###..#", "#.......#", "###...###", "........."],
	cut: ["##..#..##", "##.....##", "#.#...#..", "...#.#...", "....#....", "...#.#...", "..#...#..", "##.....##", "##..#..##"],
	flag: ["#######..", "########.", "#########", "########.", "#######..", "#........", "#........", "#........", "#........"],
	down: [".........", ".........", "#########", ".#######.", "..#####..", "...###...", "....#....", ".........", "........."]
};

const PAINT = {
	o: "#2A1B10", b: "#6B4527", B: "#8A5C34", c: "#B07A45", y: "#FFE680", g: "#E6B245", G: "#A9762A", w: "#FFFFFF",
	l: "#D9DEE2", m: "#A2A9B0", d: "#686F76", k: "#3A3F44", r: "#C0392B", R: "#7E2219", e: "#4FD37A", E: "#1F8F4A",
	h: "#D8A25C", t: "#C98B4B", s: "#8B8B8B", S: "#666666", p: "#C79A7A", n: "#2E86C1", N: "#1D5C88"
};

const ICONS = {
	gold: ["................", "................", "................", "..........ooo...", ".......oooyyyo..", "....oooyyyyyggo.", "..ooyyyyyyggggo.", "..oyyyyyggggGGo.", "..oyygggggGGGo..", "..ogggggGGGoo...", "..oggGGGooo.....", "..oGGooo........", "...oo...........", "................", "................", "................"],
	iron: ["................", "................", "................", "..........ooo...", ".......ooowwwo..", "....ooowwwwwllo.", "..oowwwwwwllllo.", "..owwwwwllllmmo.", "..owwlllllmmmo..", "..olllllmmmoo...", "..ollmmmooo.....", "..ommooo........", "...oo...........", "................", "................", "................"],
	bread: ["................", "..........ooo...", "........oohhho..", ".......ohhthhto.", "......ohthhthho.", ".....ohhhthhtto.", "....ohthhhtttco.", "...ohhhthhttco..", "..ohthhhtttco...", "..ohhthhttco....", ".ohthhtttco.....", ".ohhhtttco......", ".ottttcoo.......", "..occoo.........", "...oo...........", "................"],
	log: ["................", ".oooooooooooooo.", ".oBcBBcBBBcBBco.", ".oBcBBbBBBcBBbo.", ".oBbBBbBcBbBBbo.", ".oBbBcBBcBbBBBo.", ".oBBBcBBcBBBcBo.", ".oBBBbBBbBBBcBo.", ".ocBBbBBbBcBbBo.", ".ocBBBBBBBcBbBo.", ".obBcBBcBBbBBBo.", ".obBcBBcBBbBBco.", ".oBBbBBbBBBBBco.", ".oBBbBBbBBBBBbo.", ".oooooooooooooo.", "................"],
	ore: ["................", "................", ".....ooooo......", "...oohhhppoo....", "..ohhhpppppto...", "..ohpppttpptto..", ".ohppttttpppto..", ".ohpttppttppbto.", ".oppttpppttpbbo.", ".optpppttttpbbo.", ".otpppttbbppbo..", "..ottttbbbbbbo..", "...ootbbbbboo...", ".....oooooo.....", "................", "................"],
	chest: ["................", "..oooooooooooo..", ".oBBBBBBBBBBBBo.", ".oBccccccccccBo.", ".oBccccccccccBo.", ".oBBBBBddBBBBBo.", ".ooooooddoooooo.", ".oBBBBBkkBBBBBo.", ".oBcccccccccccBo", ".oBccccccccccBo.", ".oBccccccccccBo.", ".oBccccccccccBo.", ".oBccccccccccBo.", ".oBBBBBBBBBBBBo.", ".oooooooooooooo.", "................"],
	emerald: ["................", "......oooo......", ".....oeeeeo.....", "....oeewweEo....", "...oeeweeeeEo...", "...oeweeeeEEo...", "...oeweeeeEEo...", "...oeweeeeEEo...", "...oeeeeeeEEo...", "...oeeeeeeEEo...", "...oeeeeeEEEo...", "....oeeeEEEo....", ".....oEEEEo.....", "......oooo......", "................", "................"],
	rail: ["................", "...mm......mm...", ".BBmmBBBBBBmmBB.", ".bbmmbbbbbbmmbb.", "...mm......mm...", "...mm......mm...", ".BBmmBBBBBBmmBB.", ".bbmmbbbbbbmmbb.", "...mm......mm...", "...mm......mm...", ".BBmmBBBBBBmmBB.", ".bbmmbbbbbbmmbb.", "...mm......mm...", "...mm......mm...", ".BBmmBBBBBBmmBB.", "................"],
	brick: ["................", "................", "................", "................", ".......ooooo....", "....ooorrrrro...", ".ooorrrrrrrrro..", "orrrrrrrrrrRRo..", "orrrrrrrRRRRRo..", "orrrrRRRRRRRo...", "orRRRRRRRooo....", "oRRRRooo........", ".oooo...........", "................", "................", "................"],
	shield: ["................", "...oooooooooo...", "...oBBBddBBBo...", "...oBccddccBo...", "...oBccddccBo...", "...oBccddccBo...", "...oddddddddo...", "...oddddddddo...", "...oBccddccBo...", "...oBccddccBo...", "...oBccddccBo...", "...oBccddccBo...", "....oBcddcBo....", ".....oBddBo.....", "......oooo......", "................"],
	sword: ["............ooo.", "...........ollo.", "..........olwlo.", ".........olwlo..", "........olwlo...", ".......olwlo....", "......olwlo.....", "..oo.olwlo......", "..okolwlo.......", "...okklo........", "...okkko........", "..ob.okko.......", ".oBo..ooo.......", "oBo.............", "oo..............", "................"],
	bow: ["......oooooo....", "......oBBBBBo...", ".......ooBBBBo..", "....w....ooBBBo.", "....w......oBBo.", ".....w......oBBo", ".....w......oBBo", "......w......oBo", "......w......oBo", ".......w.....oBo", ".......w.....oBo", "........w...oBBo", "........w...oBo.", ".........wooBBo.", "..........oBBo..", "...........oo..."],
	horn: ["................", "...........oo...", "..........ollo..", ".........olmlo..", "........olmmlo..", ".......ohlmlo...", "......ohhllo....", ".ooo.ohhhho.....", "ohhhohhhtoo.....", "ohhhhhhto.......", "ohhhhttogo......", ".ohhtto.ogo.....", "..oooo...og.....", "................", "................", "................"],
	spyglass: ["................", "............oo..", "...........oGgo.", "..........oGggyo", ".........oGggyo.", "........oGggyo..", ".......okggyo...", "......oGkgyo....", ".....oGgyko.....", "....obgyo.......", "...obBco........", "..obBco.........", "..oBco..........", "...oo...........", "................", "................"],
	arrow: ["............kkk.", "...........kdmk.", "..........kdmkk.", "...........kkk..", "..........Bk....", ".........B......", "........B.......", ".......B........", "......B.........", ".....B..........", "..w.B...........", ".lwB............", ".wlww...........", "ww.lw...........", ".w..............", "................"],
	cross: ["................", "................", "..oo........oo..", ".orro......orro.", ".orrro....orrro.", "..orrro..orrro..", "...orrroorrro...", "....orrrrrro....", ".....orrrro.....", "....orrrrrro....", "...orrroorrro...", "..orrro..orrro..", ".orrro....orrro.", ".orro......orro.", "..oo........oo..", "................"]
};

const gui = document.getElementById("gui").getContext("2d");
const glyphColumns = {};
for (const [letter, rows] of Object.entries(GLYPHS)) {
	const bits = [...rows].map(r => r === " " ? 0 : parseInt(r, 32));
	const used = bits.reduce((a, b) => a | b, 0);
	let last = 4;
	while (last > 0 && !(used >> (4 - last) & 1)) {
		last--;
	}
	glyphColumns[letter] = { bits, advance: last + 2 };
}

const crown = new Image();
crown.src = "shared/crown.png";

function colour(token) {
	return THEME[token] || token;
}

function rgb(token) {
	const hex = colour(token);
	return [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));
}

function mix(token, other, amount) {
	const a = rgb(token);
	const b = rgb(other);
	return "#" + a.map((v, i) => Math.round(v + (b[i] - v) * amount).toString(16).padStart(2, "0")).join("");
}

function lighten(token, amount) {
	return mix(token, "#FFFFFF", amount);
}

function darken(token, amount) {
	return mix(token, "#000000", amount);
}

function alpha(token, value) {
	const [r, g, b] = rgb(token);
	return `rgba(${r},${g},${b},${value})`;
}

function fill(x, y, w, h, token) {
	gui.fillStyle = colour(token);
	gui.fillRect(x, y, w, h);
}

function outline(x, y, w, h, token) {
	fill(x, y, w, 1, token);
	fill(x, y + h - 1, w, 1, token);
	fill(x, y + 1, 1, h - 2, token);
	fill(x + w - 1, y + 1, 1, h - 2, token);
}

function box(x, y, w, h, fillToken, edgeToken) {
	fill(x, y, w, h, fillToken);
	outline(x, y, w, h, edgeToken);
}

function plate(x, y, w, h, token) {
	fill(x + 1, y, w - 2, h, token);
	fill(x, y + 1, 1, h - 2, token);
	fill(x + w - 1, y + 1, 1, h - 2, token);
}

function widthOf(value) {
	return [...String(value)].reduce((sum, c) => sum + (c === " " ? 4 : (glyphColumns[c] || { advance: 6 }).advance), 0);
}

function glyphs(value, x, y, token, scale) {
	gui.fillStyle = colour(token);
	let at = x;
	for (const c of String(value)) {
		if (c === " ") {
			at += 4 * scale;
			continue;
		}
		const glyph = glyphColumns[c];
		if (!glyph) {
			throw new Error("No glyph for " + c);
		}
		glyph.bits.forEach((row, dy) => {
			for (let dx = 0; dx < 5; dx++) {
				if (row >> (4 - dx) & 1) {
					gui.fillRect(at + dx * scale, y + dy * scale, scale, scale);
				}
			}
		});
		at += glyph.advance * scale;
	}
}

function text(value, x, y, token = "ink", options = {}) {
	const scale = options.scale || 1;
	const size = widthOf(value) * scale;
	const left = Math.round(options.right ? x - size + scale : options.center ? x - size / 2 : x);
	if (options.max && size > options.max) {
		console.error(`TOO WIDE ${size} > ${options.max}: ${value}`);
	}
	if (options.shadow) {
		glyphs(value, left + scale, y + scale, darken(token, 0.75), scale);
	}
	glyphs(value, left, y, token, scale);
	return left + size;
}

function wrap(value, x, y, width, token = "ink_muted", options = {}) {
	let line = "";
	let top = y;
	for (const word of value.split(" ")) {
		const next = line ? line + " " + word : word;
		if (widthOf(next) > width && line) {
			text(line, x, top, token, options);
			top += 9;
			line = word;
		} else {
			line = next;
		}
	}
	text(line, x, top, token, options);
	return top + 9;
}

function gauge(x, y, w, h, percent, token, options = {}) {
	const top = y;
	const inner = w - 2;
	plate(x, top, w, h, "frame");
	fill(x + 1, top + 1, inner, h - 2, options.track || "track");
	(options.zones || []).forEach(zone => fill(x + 1 + Math.floor(inner * zone.from / 100), top + 1,
		Math.floor(inner * (zone.to - zone.from) / 100), h - 2, mix("track", zone.token, 0.45)));
	const filled = Math.floor(inner * Math.max(0, Math.min(100, percent)) / 100);
	if (filled > 0) {
		fill(x + 1, top + 1, filled, h - 2, token);
		fill(x + 1, top + 1, filled, 1, lighten(token, 0.35));
		fill(x + 1, top + h - 2, filled, 1, darken(token, 0.25));
		if (filled < inner) {
			fill(x + filled, top + 1, 1, h - 2, lighten(token, 0.5));
		}
	}
	for (let i = 1; i < (options.segments || 0); i++) {
		const notch = x + 1 + Math.floor(inner * i / options.segments);
		fill(notch, top + 2, 1, h - 4, darken(notch < x + 1 + filled ? token : "track", 0.22));
	}
	(options.marks || []).forEach(mark => {
		const at = x + 1 + Math.floor(inner * mark.at / 100);
		fill(at - 2, top - 4, 5, 1, "ink");
		fill(at - 1, top - 3, 3, 1, "ink");
		fill(at, top - 2, 1, 1, "ink");
		fill(at, top, 1, h, "ink");
		text(mark.label, at, top + h + 3, "ink_muted", { center: true });
	});
}

function button(x, y, w, h, label, options = {}) {
	fill(x, y, w, h, options.hover ? "#FFFFFF" : "#000000");
	fill(x + 1, y + 1, w - 2, h - 2, options.off ? "#2C2C2C" : "#6F6F6F");
	if (!options.off) {
		fill(x + 1, y + 1, w - 2, 1, "#A8A8A8");
		fill(x + 1, y + 1, 1, h - 2, "#A8A8A8");
		fill(x + 1, y + h - 3, w - 2, 2, "#565656");
	}
	text(label, x + w / 2, y + Math.floor((h - 8) / 2), options.off ? "#A0A0A0" : options.token || "#FFFFFF",
		{ center: true, shadow: true, max: w - 4 });
}

function callout(x, y, w, h, edge = "callout_edge") {
	plate(x - 1, y - 1, w + 2, h + 2, "callout_shadow");
	plate(x, y, w, h, edge);
	fill(x + 1, y + 1, w - 2, h - 2, "#25180E");
}

function icon(name, x, y, size = 16) {
	const step = 16 / size;
	const rows = ICONS[name];
	for (let dy = 0; dy < size; dy++) {
		for (let dx = 0; dx < size; dx++) {
			const c = rows[Math.floor(dy * step)][Math.floor(dx * step)];
			if (c && c !== ".") {
				fill(x + dx, y + dy, 1, 1, PAINT[c]);
			}
		}
	}
}

function symbol(name, x, y, token = "ink", scale = 1) {
	SYMBOLS[name].forEach((row, dy) => [...row].forEach((c, dx) => {
		if (c === "#") {
			fill(x + dx * scale, y + dy * scale, scale, scale, token);
		}
	}));
}

function badge(name, x, y, side = "own", scale = 1) {
	const size = 11 * scale + 2;
	box(x, y, size, size, side, "header");
	fill(x + 1, y + 1, size - 2, 1, lighten(side, 0.3));
	symbol(name, x + 1 + scale, y + 1 + scale, "#FFFFFF", scale);
}

function face(x, y, state = "well") {
	const dead = state === "dead";
	const skin = dead ? mix("track", "ink", 0.18) : "#BD8B72";
	const dark = dead ? mix("track", "ink", 0.34) : "#8F6450";
	fill(x, y, 8, 10, skin);
	fill(x, y, 8, 2, dead ? dark : "#A3745D");
	fill(x + 1, y + 4, 6, 1, dead ? dark : "#4A2F1B");
	fill(x + 1, y + 5, 2, 1, dead ? dark : "#FFFFFF");
	fill(x + 5, y + 5, 2, 1, dead ? dark : "#FFFFFF");
	fill(x + 2, y + 5, 1, 1, dead ? dark : "#2C8A3C");
	fill(x + 5, y + 5, 1, 1, dead ? dark : "#2C8A3C");
	fill(x + 3, y + 6, 2, 4, dark);
	if (state === "hurt") {
		fill(x, y, 8, 10, "rgba(200,30,20,0.42)");
	}
}

function banner(x, y, side, accent) {
	box(x, y, 16, 26, side, "edge");
	fill(x + 3, y + 3, 10, 4, accent);
	fill(x + 3, y + 10, 10, 4, accent);
}

function slotBadge(value, x, y) {
	plate(x, y, 9, 11, "header");
	text(value, x + 5, y + 2, "banner_title", { center: true });
}

const TABS = [["Realm", "crown"], ["Citizens", "face"], ["Build", "brick"], ["Treasury", "gold"],
	["Resources", "chest"], ["Army", "sword"], ["Approval", "emerald"], ["Railways", "rail"], ["Diplomacy", "shield"]];

const STRIP = [["gold", "62", -31], ["bread", "214", -18], ["log", "388", 24], ["ore", "40", 6], ["iron", "26", 4],
	["chest", "1,240/3,000", 0]];

function royalScreen(section, headline, headlineToken, buttons, scrolled = 0) {
	const shade = gui.createLinearGradient(0, 0, 0, 270);
	shade.addColorStop(0, "rgba(16,16,16,0.75)");
	shade.addColorStop(1, "rgba(16,16,16,0.82)");
	gui.fillStyle = shade;
	gui.fillRect(0, 0, 480, 270);
	box(7, 4, 466, 262, "frame", "frame_edge");
	box(13, 10, 454, 24, "header", "frame_edge");
	gui.drawImage(crown, 19, 14);
	text("Brookfield", 39, 18, "banner_text");
	text(headline, 240, 18, headlineToken, { center: true, max: 254 });
	box(13, 35, 454, 18, "tab", "frame_edge");
	STRIP.forEach(([item, amount, rate], i) => {
		const change = rate === 0 ? "" : (rate > 0 ? "+" : "") + rate;
		const size = 14 + 3 + widthOf(amount) + (change ? 3 + widthOf(change) : 0);
		const left = 13 + i * 75 + Math.floor((75 - size) / 2);
		icon(item, left, 37, 14);
		text(amount, left + 17, 40, "banner_text");
		if (change) {
			text(change, left + 20 + widthOf(amount), 40, rate > 0 ? "hud_gain" : "banner_bad");
		}
	});
	gui.save();
	gui.beginPath();
	gui.rect(13, 56, 86, 181);
	gui.clip();
	TABS.forEach(([name, item], i) => {
		const top = 56 + i * 28 - scrolled;
		const chosen = name === section;
		box(13, top, 80, 26, chosen ? "panel" : "tab", chosen ? "edge" : "header");
		if (item === "crown") {
			gui.drawImage(crown, 17, top + 5);
		} else if (item === "face") {
			face(21, top + 8);
		} else {
			icon(item, 17, top + 5);
		}
		text(name, 37, top + 9, chosen ? "ink" : "banner_text");
	});
	const thumb = Math.floor(181 * 181 / 250);
	fill(95, 56, 4, 181, "track");
	fill(95, 56 + Math.floor(scrolled * 181 / 250), 4, thumb, "edge");
	gui.restore();
	box(99, 56, 368, 181, "panel", "edge");
	buttons.forEach((label, i) => {
		const options = typeof label === "string" ? { label } : label;
		button(467 - (buttons.length - i) * 120 + 4, 240, 116, 20, options.label, options);
	});
}

function cursor(x, y) {
	const rows = ["#", "##", "#o#", "#oo#", "#ooo#", "#oooo#", "#ooooo#", "#oooo##", "#oo#o#", "## #o#", "#   ##"];
	rows.forEach((row, dy) => [...row].forEach((c, dx) => {
		if (c !== " ") {
			fill(x + dx, y + dy, 1, 1, c === "#" ? "#000000" : "#FFFFFF");
		}
	}));
}

function resourceHud(top = 6) {
	const rows = [["62", "good_coins", 100, "gold"], ["214", "good_food", 38, "bread"], ["388", "good_wood", 13, "log"],
		["40", "good_ore", 2, "ore"], ["26", "good_metal", 1, "iron"]];
	rows.forEach(([amount, token, percent, item], i) => {
		const y = top + i * 17;
		plate(389, y - 1, 80, 15, "callout_shadow");
		plate(390, y, 78, 13, "callout_edge");
		fill(391, y + 1, 76, 11, "callout_track");
		const filled = Math.floor(76 * percent / 100);
		fill(467 - filled, y + 1, filled, 11, darken(token, 0.3));
		fill(467 - filled, y + 1, filled, 1, lighten(token, 0.2));
		text(amount, 456, y + 3, "banner_text", { right: true, shadow: true });
		icon(item, 458, y - 2);
	});
}

function hotbar(items, selected, y = 247) {
	fill(149, y, 182, 22, "rgba(0,0,0,0.45)");
	outline(149, y, 182, 22, "#1B1B1B");
	for (let i = 0; i < 9; i++) {
		outline(150 + i * 20, y + 1, 20, 20, "#7A7A7A");
		if (items[i]) {
			icon(items[i], 152 + i * 20, y + 3);
		}
	}
	outline(148 + selected * 20, y - 1, 24, 24, "#FFFFFF");
	outline(149 + selected * 20, y, 22, 22, "#D0D0D0");
}

function vitals(hearts, food, y = 230) {
	for (let i = 0; i < 10; i++) {
		symbol("heart", 149 + i * 8, y, "#000000");
		symbol("heart", 149 + i * 8, y, i < hearts ? "#D92B1E" : "#3A1512");
		fill(151 + i * 8, y + 2, 1, 1, i < hearts ? "#FFB0A8" : "#3A1512");
		plate(323 - i * 8, y + 1, 7, 7, "#000000");
		plate(324 - i * 8, y + 2, 5, 5, i < food ? "#B5651D" : "#3A2512");
	}
	fill(149, y + 11, 182, 5, "#1B1B1B");
	fill(150, y + 12, 70, 3, "#7BD33A");
}

function crosshair() {
	fill(236, 134, 9, 1, "#E8E8E8");
	fill(240, 130, 1, 9, "#E8E8E8");
}

function toast(value, token = "ink") {
	box(276, 4, 200, 21, "panel", "accent");
	text(value, 282, 11, token, { max: 188 });
}

function key(label, x, y) {
	const w = widthOf(label) + 5;
	plate(x, y, w, 12, "#111111");
	plate(x + 1, y + 1, w - 2, 9, "#D8D8D8");
	text(label, x + 3, y + 2, "#1B1B1B");
	return x + w;
}

function keyHint(pairs, x, y) {
	let at = x;
	pairs.forEach(([label, meaning]) => {
		at = key(label, at, y) + 3;
		at = text(meaning, at, y + 2, "#FFFFFF", { shadow: true }) + 6;
	});
	return at;
}

function whenReady(paint) {
	window.addEventListener("load", paint);
}
