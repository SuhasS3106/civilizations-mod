const ROSTER = [
	{ name: "Oak Shields", unit: "spear", type: "Spearmen", men: 11, full: 12, morale: 82, state: "Hold, line", level: 2 },
	{ name: "Black Swans", unit: "sword", type: "Swordsmen", men: 10, full: 12, morale: 74, state: "Charge", level: 2 },
	{ name: "Long Bows", unit: "bow", type: "Archers", men: 8, full: 10, morale: 46, state: "Hold, loose", level: 1 },
	{ name: "River Levy", unit: "militia", type: "Militia", men: 4, full: 12, morale: 14, state: "Broken, runs", level: 0 },
	{ name: "Grey Riders", unit: "horse", type: "Cavalry", men: 6, full: 6, morale: 71, state: "Escort a wagon", level: 1 },
	{ name: "The Rams", unit: "ram", type: "Siege crew", men: 5, full: 5, morale: 60, state: "Ready in 2 days", level: 1 }
];

function moraleInk(value) {
	return value >= 60 ? "positive" : value >= 30 ? "accent" : "negative";
}

function backdrop() {
	look(96, groundAt(96, 101) + 6, 101, 0.05, -0.12);
	renderScene([]);
}

function stripeRow(x, y, w, h, index) {
	if (index % 2 === 0) {
		fill(x, y, w, h, "stripe");
	}
}

function factCard(x, y, w, symbolName, value, label, bad) {
	box(x, y, w, 25, "card", "edge");
	fill(x + 1, y + 1, 3, 23, bad ? "negative" : "accent");
	symbol(symbolName, x + 8, y + 8, bad ? "negative" : "head");
	text(value, x + 21, y + 4, bad ? "negative" : "ink", { max: w - 23 });
	text(label, x + 21, y + 14, bad ? "negative" : "ink_muted", { max: w - 23 });
}

function scrollbar(x, y, h, from, size) {
	fill(x, y, 4, h, "track");
	fill(x, y + from, 4, size, "edge");
}
