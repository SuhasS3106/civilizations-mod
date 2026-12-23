# Military UI: concepts

Status: Concepts, wait for the author. Date: 2026-12-23. Branch: `plan/military-ui`.

Open `index.html` to see all pictures on one page. These are pictures to discuss, not a specification. No mod code changed.

- **Agreed** means that the author decided it in the [war engine decisions](../../specs/2026-12-19-war-engine-decisions.md).
- **Draft** means that it comes from the soldier AI design on branch `plan/soldier-ai`. That design waits for the author.
- **Proposed** means that it is new here.

## 1. The concepts

| Picture | What it shows |
|---|---|
| `01a-army-roster` | Army overview, direction A: a table of squads |
| `01b-army-map` | Army overview, direction B: the map first |
| `01c-army-cards` | Army overview, direction C: a card for each squad |
| `02a-orders-ring` | Orders in the field, direction A: a ring around the crosshair |
| `02b-orders-horn` | Orders in the field, direction B: a horn in the hand |
| `02c-orders-commander` | Orders in the field, direction C: a view from above |
| `03-battle-hud` | The screen during a battle |
| `04-map-orders` | Orders for a full army on the realm map |
| `05-squad-detail` | One squad: morale, soldiers and dead |
| `06-recruit` | A new squad and its cost |
| `07-declare-war` | The war declaration |
| `08-peace` | The peace agreement |
| `09-battle-report` | The result of a battle |

All pictures use one story, so the numbers can be compared. Two bad states occur in many pictures: the squad River Levy breaks, and the treasury can pay the army for only 2 more days. The pictures show different moments, so the number of soldiers changes.

## 2. Army overview: the difference

| | A. Roster | B. Map first | C. Squad cards |
|---|---|---|---|
| Question that it answers | What is wrong? | Where is my army? | Who are my soldiers? |
| Squads in view | 6, and more with scroll | 4, one army at a time | 6, and more with scroll |
| Good | All problems are in one list | See and order in one place | Losses are easy to feel |
| Bad | No place on the map | The map is only 160 pixels wide | Few numbers, much space |
| Work to build | Small: it uses the rows of the Citizens tab | Large: the map needs an army layer | Medium |

**Recommendation: A.** A ruler opens this tab to find a problem. A table with red rows is the fastest way. The button "On map" opens picture 04, which has a larger map than B. The faces of C can go into the squad detail later.

## 3. Orders in the field: the difference

| | A. Order ring | B. War horn | C. Commander view |
|---|---|---|---|
| How | Look, hold V, move the mouse, release | Hold the horn, select a slot, click | The camera rises, and the mouse selects squads |
| Can the player fight? | Yes, immediately after the order | Not with the horn in the hand | No |
| Precision | One place, and the formation turns by itself | The same as A | Exact width and direction |
| Number of steps | One. A formation needs a second ring. | One. All 9 choices are in view. | Two or more |
| Work to build | Small to medium | Medium: an item and a changed hotbar | Large: a camera, mouse selection and rules for the empty body |
| Risk | The ring covers a part of the view | The player must carry an item | A free camera can show hidden enemies |

**Recommendation: A.** The player stays in the fight, and one key gives all orders. It also agrees with the recommendation in decision 6 of the draft soldier AI design. B is a good second choice if the author wants an object in the world. C is a different type of game. It can come later, because it can use the same orders.

## 4. What is agreed and what is proposed

| Part of the pictures | Source |
|---|---|
| Seven unit types and their purpose | Agreed |
| Map orders: march, hold, escort, besiege, cut a road | Agreed |
| Field orders: formation, charge, hold, retreat | Agreed |
| Recruits leave their jobs. Dead soldiers do not return. | Agreed |
| Supplies for 1 day, and more from a depot | Agreed |
| Old reports with an age on the map | Agreed |
| War score, limited demands, aggressor, approval | Agreed |
| "Besiege" is grey, because the siege crew is not in this army | Proposed. That siege crews attack walls is agreed. |
| "Move here" and "Follow me" | Draft |
| Four formations: column, line, loose, arc | Draft |
| A squad has 5 to 12 soldiers. Morale is from 0 to 100. | Draft |
| A squad breaks by itself and then ignores orders | Draft |
| Coloured clothes show the side of a soldier | Draft idea |
| Four squads in the HUD, the balance bar, the squad markers | Proposed |
| Squad names, reasons for morale, reasons for the result | Proposed |
| Probable answer to a peace offer, "Send a demand first", "White peace" | Proposed |
| All costs, times, limits and scores in the pictures | Proposed stand-in numbers |

## 5. Assumptions

1. A soldier gets the same wage as a worker: 1 crown each day (`wagePerEmployed`). The war engine decisions do not name pay for soldiers.
2. Soldiers without pay lose morale. This is only a stand-in.
3. The army is a new tab in the royal screen. War and peace are pages of the Diplomacy tab.
4. The key V is free in Minecraft 26.2 by default. G is not free (quick actions). The mod already uses J, R, Enter and Backspace.
5. The keys 1 to 4 select a squad only while the player holds V. An army with more squads needs a second page.
6. The picture shows the morale of enemy squads. A different rule is possible (question 4).

## 6. Can the mod build this?

The pictures use the real style: the colours of `themes/medieval.json`, the sizes in `Sections` and `RoyalScreen`, the callout of the map, the bars of `ResourceHud`, and the width of each letter of the Minecraft font. The mod uses owo-lib for its screens.

These limits matter:

- **Space.** The content of a tab is 352 × 169 pixels at GUI scale 4 on a 1920 × 1080 screen. All pictures fit in it. In a smaller window, the tab scrolls sideways, as the other tabs do now.
- **Tabs.** Eight tabs already need a scrollbar. "Army" is the ninth.
- **Map.** `MapComponent` is a square of maximum 160 pixels. Picture 04 needs a wide map of 364 × 177 pixels, and layers for armies and routes.
- **Bars.** The colour `accent` is good for a bar, but too light for text on the paper background. The pictures use it only for bars there.
- **HUD.** `PlacementHud` writes in the same corner as the squad list. One of them must hide or move.
- **Unit symbols.** The symbols have 9 × 9 pixels and are new. The other icons in the pictures are new drawings of Minecraft items. The mod must use the real items.
- **World markers.** The rings on the ground and the markers above squads need new rendering. The placement preview already draws a ghost in the world.
- **Data.** The client gets no army data now. Each screen needs new network data.

## 7. Questions for the author

The most important questions are first.

1. **Which way to give orders in the field?** A (ring), B (horn) or C (view from above).
2. **Which army overview?** A (roster), B (map) or C (cards).
3. **Do soldiers get pay?** If yes, what happens when the treasury is empty: lower morale, desertion, or no new recruits? If no, the red "2 days left" becomes a food warning.
4. **How much does the player know about the enemy in a battle?** The pictures show the number and the morale. Other choices are only the number, or nothing.
5. **Does a broken squad ignore orders?** The pictures say yes. If not, the red states and the warning change.
6. **How does the player see the result of a peace offer before they send it?** The pictures show "Likely yes" and the reasons. The other choice is no help.
7. **Who selects the recruits?** The picture shows an automatic selection from different jobs. The other choice is that the ruler selects the jobs or the names.
8. **Can a ruler name squads?** The pictures use names, because names are easier to remember than numbers.

## 8. Not verified

- No picture was tested in the game. The pictures were checked only at GUI scale 4 on 1920 × 1080.
- The letters are a new drawing with the same widths as the Minecraft font. The shapes can differ a little.
- The battlefield is a drawing. It is not a screenshot of the mod.
- Nobody tested how fast or how easy the three ways to give orders are.

## 9. How to change a picture

Each HTML file draws one screen. The shared parts are in `shared/`. Open the HTML file in a browser with a window of 1920 × 1080 pixels, or take a picture with a headless browser. The files use nothing from the network.
