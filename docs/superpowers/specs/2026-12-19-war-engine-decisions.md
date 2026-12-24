# War engine: agreed decisions (part 2 of 4)

Status: decisions from the conversation of 2026-12-19. This is not a specification. The full design of part 2 comes after part 1 is built. Part 1 is [factions and territory](2026-12-19-factions-territory-design.md).

Newer decisions are in the [decisions of 2026-12-24](2026-12-24-war-engine-author-decisions.md).

## Intent

Players must be free to use any tactic or strategy with their friends. The rules must be realistic enough that logistics decide wars. Example: an army with no supply line is weaker, so an attack on it has a better chance.

## Simulation

- Armies march, use supplies and fight as numbers when no player is near. They have real bodies near a player.
- The near and far versions of a battle must give similar results. This is the main technical difficulty of part 2.
- The factors in a battle are: numbers, equipment, morale, supply, tiredness after a march, terrain, walls and surprise.
- An army usually breaks and runs before all its soldiers die.

## Soldiers

- Soldiers are citizens of the kingdom. A recruit leaves their job, so a large army decreases food and tax.
- Dead soldiers do not return.
- A kingdom of approximately 250 citizens can have 40 to 60 soldiers.

| Unit | Purpose |
|---|---|
| Militia | Cheap and weak, for emergencies |
| Spearmen | Hold a line, stop cavalry |
| Swordsmen | Strong in close combat |
| Archers | Ranged, weak in close combat |
| Cavalry | Fast, attack the side and the supplies |
| Siege crew | Rams and catapults against walls |
| Scouts | See the enemy, weak in combat |

## Equipment

- The army camp equips troops from stored metal and wood. The player does not make each item.
- Better equipment costs more metal.
- Players make their own equipment in the usual way.
- **Fabric** is a new good from sheep. A cotton plant is a possible second source. The author has not decided its use. Proposal: tents for field camps, and light armour.

## Camps

- There are no barracks.
- **Army camp:** a permanent building near a settlement. Recruits assemble, train, get equipment and heal there.
- **Field camp:** soldiers build it quickly on the march. It gives rest, a supply store and light defence. Its loss hurts the army that depends on it.

## Supply and travel

- An army uses food, water and ammunition. Soldiers carry supplies for 1 day. More supplies come from a depot by wagon or train.
- Camps near a river or a well have free water.
- Without supplies, an army first becomes slow, then loses morale, then soldiers desert or die.
- Roads give full speed. Open ground is slower. Forests and mountains are the slowest. A march between two capitals takes approximately half a day.
- Trains move troops and supplies quickly, so they are valuable targets.
- The links of part 1 (road and rail) are the supply lines.

## Command

- On the map: march, hold, escort, besiege, cut a road.
- On the battlefield: direct orders to near squads (formation, charge, hold, retreat).
- Players can also fight. Each friend can lead a squad.
- If a leader dies, they respawn at their capital. The army loses morale and continues its last orders. The death does not lose the war.

## Information

- The map shows enemy armies only near your settlements, camps, armies and scouts.
- In other places, it shows the last known position and the age of the report.

## Conquest

- To take a settlement: defeat the defenders, then hold the town hall for one full day.
- Settlements are taken one at a time. The loss of a capital hurts approval and the war score, but does not end the war.
- A captured settlement starts with low approval and can rebel.
- **Flag settlements** (part 1, section 6.6) can be attacked at any time, also in peace. The attacker that captures one gets the settlement and all its land. The flag is not destroyed.
  - Before the town hall is complete: the attacker captures it at the flag, immediately after the defenders lose (proposal).
  - After the town hall is complete: the usual rule applies, with one full day (proposal).
- An attack in peace starts a war. A flag that takes land from another kingdom makes its owner the aggressor in that war.
- A war ends by a peace agreement or by total conquest. The war score limits the demands: land, coins, resources or full surrender.

## Defeat

- No player becomes a subject of another player. Total conquest gives the land and the citizens to the winner. The losing player becomes an exile.
- An exile keeps their inventory. In the former land, the army is hostile to them. Civilians are not.
- An exile can earn a crown in a different kingdom, or start a revolt in the former land while the approval of the new ruler is low.
- A defeated NPC king goes to a friendly kingdom, if there is one, and can later lead a revolt.

## Approval in war

- Approval decreases after a lost war and during a long war.
- An aggressor that wins gets back only a part of the lost approval. It stays below the level before the war.
- A defender that wins gets approval above the level before the war.

## Damage

- Siege weapons break walls and gates. Buildings can be damaged, and do not operate until repaired.
- Ordinary soldiers do not destroy blocks.
- Tanks and bombs use the same damage system later.

## NPC kings and alliances

- An NPC king declares war when the relation is bad and victory is probable.
- It scouts, protects its supplies, attacks enemy supplies, retreats from bad battles and asks for peace.
- It obeys the same supply and recruitment rules as a player.
- A difficulty setting controls aggression. No NPC kingdom attacks a player in their first 10 days as king.
- Allies defend each other. They can join an attack. They share map information and let armies use their roads.
- A ruler that breaks an alliance loses standing with every kingdom.

## Part 3 notes

- Airstrips, aircraft factories, tank factories and paved roads need era progression. The era is only a stored word now.
- Energy: coal, then electricity. Oil fields become a part of world generation and are useful only in later eras. Worlds made before that change have no oil.
- These buildings and vehicles need models.

## Open for the part 2 design

1. The use of fabric, and sheep or cotton as the source.
2. How near and far battles give similar results.
3. The rules for players who are offline during a war (with part 4).
4. Siege length, and how a wall changes a distant battle.
