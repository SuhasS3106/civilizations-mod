# To be tested by a human

Each item has steps, an expected result and the commit SHA.

## Not played yet: the full rail network (branch `rail-step-6`, `886f2783`, 2027-01-01)

On 2027-01-01, the user has not played a part of the rail network. Steps 6, 7 and 8 are together on the branch `rail-step-6`. The branch goes into `main` after these play checks.

- [ ] Do the checks of step 6, "military complex". Start with the model of the military flag, because it needs an approval.
- [ ] Do the checks of step 7, "Rail network, part 7: shared railways".
- [ ] Do the checks of step 8, "computer kings".
- [ ] Do the open checks of steps 2 to 5.

## Rail network, step 8, computer kings (`rail-step-8`, 2027-01-01)

- [ ] Give a computer king two towns, a camp and enough money and wood. Check that the parent pays for the station of the outpost. The first line goes to the parent. At least ten days later the king can pay for the line to the capital. Check that 1,000 coins remain after payment. (`5a0e3b6d`)
- [ ] Check the first goods train. Leave goods for three days with a free platform. A second train must start. At stations of level 3 or higher, delay trains for more than a quarter of their time. Check the order for one more track. (`e6dfacd7`)
- [ ] Compare a weak king and a strong aggressive king near foreign land. Only the second king can put a base there. Check the flag, street, bunkhouse, army camp and warehouse. Leave the area and come back to check progress. (`d48a944d`)
- [ ] Give each partner a relation of 30 and give one town surplus goods that the other needs. Check the proposal. Ask for a share above the budget of the king. Check the new share and the reserve. Make the relation hostile and check that the king refuses. (`41595707`)

## Rail network, step 6: military complex (branch `rail-step-6`, 2027-01-01)

- [ ] Craft a military flag and plant it on free land, far from each settlement. Expected: the flag stands, the land has the colour of your kingdom, and the place is in the realm screen. (`c91f0099`)
- [ ] Look at the military flag in the world and in the hand. **Approve the model or say what to change.** (`c91f0099`)
- [ ] Plant a military flag inside the building area of a settlement. Expected: a text gives the reason, and the flag stays in your hand. (`c91f0099`)
- [ ] Place a camp in the complex. Expected: the nearest town pays, builders come, and a path goes from the camp to the flag. (`f167a6fd`)
- [ ] Open the building list in the complex. Expected: it has no house and no town hall. (`f167a6fd`)
- [ ] Try to place a building on a steep slope in the complex. Expected: a red text says that the ground is too steep. On a small slope, the builders make the ground flat. (`f167a6fd`)
- [ ] Place a camp, a bunkhouse and a works, and wait for some days. Expected: workers and food come from the nearest town, and recruits come to the camp. (`120e70b3`)
- [ ] Press Enlarge in the realm screen with less than three buildings, and again with three. Expected: a refusal, and then a radius of 144 blocks for 1,500 coins and 100 steel. (`09cb50f5`)
- [ ] Put a vehicle in the complex. Press Remove two times. Expected: the flag and the land go away, the buildings stay, the people and the goods are in the town, and the vehicle is still yours. (`09cb50f5`)
- [ ] Plant a military flag on the land of a kingdom with a computer king. Expected: a message demands the removal in 3 days. `/civ peace` shows the demand. Remove the complex in time. Expected: no war because of it. (`09cb50f5`)
- [ ] Do the same again and let the 3 days end with a weak army. Expected: the king can start a war, and the message names the base as the reason. (`09cb50f5`)
- [ ] In a war, hold the flag of an enemy complex for a full day. Expected: you get the complex, its buildings, its land and the empty vehicles in it. (`09cb50f5`)

## Rail network, step 4: outpost stations (branch `t3/rail-network-step-4-outpost-stations`, 2027-01-01)

- [ ] Look at the loading platform and at the new rails of the lumber camp. **Approve the two models or say what to change.** (`4a338f03`)
- [ ] Open an outpost that has a camp and no town hall. Order a train station 80 blocks from its centre. Expected: the parent town pays, and the station is built. (`4a59c2b1`)
- [ ] Wait until that station is complete. Expected: a message says that the camp can have a siding, and the Rail panel shows its price. Accept it. Expected: the builders make the track, and then they make the loading platform beside the camp. (`9c5eaef9`)
- [ ] Look at the track from the station to the platform. Expected: it goes through no building, and the curves look correct. (`9c5eaef9`)
- [ ] Build a line from the outpost to its parent town, and buy a train with goods wagons only. Expected: the train goes to the siding, loads beside the camp, comes back through the station, and goes to the town. (`b4e4c2e6`)
- [ ] Look at the train when it leaves the siding. Expected: the change of direction looks correct. (`b4e4c2e6`)
- [ ] Add a coach to a different train at the same station. Expected: this train loads at the station. (`b4e4c2e6`)
- [ ] Look at the goods of the parent town while the train operates, and again after you sell the train. Expected: the carts stop while the train operates, and start again after the sale. (`b7fc31d4`)
- [ ] Demolish the loading platform. Expected: the siding closes, and the station still operates. (`9c5eaef9`)
- [ ] Put a station outpost 400 blocks or more from each settlement, with a camp, goods and free jobs. Wait. Expected: it becomes a hamlet, it builds houses, and the parent town pays. At 15 citizens it gets a name and builds a town hall. (`575b854a`)

## Rail network, step 5: war (2027-01-01)

- [ ] Give a march order from a town with a station. Check that the army uses a faster train. Give a sea order for the same goal. The army must use ships or refuse the order. (`d932aadb`)
- [ ] Ride past a troop train. Hit a coach with an enemy shell. Check the losses after a save and load. Repeat with the train at a platform. (`1f8903ec`)

- [ ] Connect three towns by rail. Check the time for news and the water supply at the last town. Break the second line. Both must use the other links until the repair. (`afe752c3`)

- [ ] Build a rail depot in a town. Connect each end. The two tracks take goods trains. A passenger train cannot stop at the depot. (`68e58fca`)
- [ ] Order a large army with a gun to a distant town. Check the walk to the platform, successive departures, the gun at the destination and the last walk. Repeat with an empty train at the first station and then with a broken line. (`c75b4b83`)

- [ ] Start a war. Hit an enemy bridge with a shell while a train approaches. Check both directions. The train stops before the gap. Save and load. The gap stays closed while enemy soldiers are near it. (`52f3be90`, `31317992`)
- [ ] Move the enemy soldiers more than 32 blocks away. The bed and bridge return and the train continues. Repeat with no player near the bridge. Check the bridge when you return. (`31317992`)
- [ ] Capture one station town. The line closes. Capture the other town and leave enemy land across the route. The line stays closed. Take the remaining land. After the land check, a train can use the line. (`03a5af9b`)
- [ ] Drive an armoured train into a second train. Check the gap under the collision. Drive towards the gap again. The train must stop. (`52f3be90`, `03a5af9b`)

## Rail network, step 2: trains (branch `rail-network`, 2026-12-31)

- [ ] Build lines A to B and B to C. The station of B has level 3 or more. Buy a train on the line A to B. Open Railways, press Change below the train, remove B, add C, and press Set stops. Expected: the train goes from A to C. It goes through B on the centre track and does not stop. (`94010d68`, `a8520184`)
- [ ] Put a second train on the line A to B. Expected: one train stands at a platform of B while the other train passes. (`94010d68`)
- [ ] Put two trains on a line of more than 600 blocks. Expected: the second train follows the first one before the first one arrives. (`c29c1a18`)
- [ ] Walk along a line. Expected: a signal is beside the track approximately each 256 blocks. It is red while a train is in the section after it, and green when the section is free. (`d8012c67`)
- [ ] Look at the signal post. **Approve the model or say what to change.** (`d8012c67`)
- [ ] In the list of stops, add the same station two times in a row. Expected: a red text, and you cannot press Set stops. (`a8520184`)
- [ ] Break the only line of a train by a block that you place on it, until the line is Blocked. Expected: the train is in the list "Trains without a line", with the name of the station that it cannot reach. (`a8520184`)
- [ ] Drive an armoured train toward a red signal. Expected: it brakes by itself, and a text tells you what to do. Let go of the key and press it again. Expected: it continues. (`88bf82ea`)
- [ ] Hit a town train at full speed with an armoured train. Expected: the two stop, the armoured train loses health, and the town train loses goods. (`88bf82ea`)

## Loot in the containers of a town (2026-12-30)

- [ ] Make a new world and go to a town. Open the chests and barrels of some houses, the town hall and the warehouse. Expected: different items in each one, and they agree with the building.
- [ ] Take something and close the container. Expected: the reputation decreases by 5.
- [ ] Break a full chest of a house. Expected: the reputation decreases by 5 for each type of item that falls out.
- [ ] Break your own chest in the town. Expected: the reputation decreases by 1, not more.
- [ ] Build a gunsmith, then upgrade it. Expected: gun parts and cartridges after each level. If a container still has items, its contents do not change.
- [ ] Load an old world. Expected: the containers of the old buildings do not change.
- [ ] Decide if the quantity of the loot is correct. Change it in `src/main/loot/containers.txt`.

## Living structures (branch `worktree-agent-a31006d282fc9c318`, commit `0f086c4f` and later)

- [ ] Open a world from before this change and go to a town with a gunpowder factory or a radar station. Expected: after some seconds the wheel or the dish turns. No old block stays in it, and there is no hole.
- [ ] Look at the placement preview of an oil well and a coal mine. Expected: the preview shows the pump and the pit wheel in the correct place.
- [ ] Look at the oil well from all sides. Expected: beam, rod, arm and crank move together. No joint opens. The pump also moves at night.
- [ ] Look at the clocks of a town hall of level 3 or more. Expected: the hands show the time of the day from each side, and they turn in the correct direction. You do not see the painted hands behind the clock.
- [ ] Look at a coal mine at noon and at night. Expected: the wheel and the cage move only while the mine works, and they stop slowly.
- [ ] Take all goods of a factory away, or start a strike. Expected: the chimney goes out, the parts stop, and the sound stops.
- [ ] Wait for a train at a station. Expected: the arm goes up before the train comes and down when it stops. The bell rings when it leaves.
- [ ] Order a ship in a dock and in a shipyard. Expected: the crane and the trolleys move only while the ship is in production. No trolley goes through its frame.
- [ ] Put goods into a warehouse of level 2 to 5. Expected: the hoist makes one trip. The chain has no gap.
- [ ] Finish an aircraft. Expected: the hall doors open one time and close.
- [ ] Load a missile site and let an enemy aircraft come near. Expected: only the rails with a missile go up. After a launch there is flame, then smoke, and the rail goes down.
- [ ] Stand between an anti-air post and a known enemy aircraft. Expected: the lamp points to the aircraft and the siren plays.
- [ ] Start an alarm. Expected: the town bell and the horn sound, the market is quiet, and work stops.
- [ ] Look at a star fort corner before and during an alarm. Expected: the two fire bowls burn only in the alarm.
- [ ] Stand in the middle of a large town at noon with subtitles on. Expected: you can hear each building near you, no sound is too loud, and the subtitles are correct.
- [ ] Stand on the ground at a radar station, an oil well and a power station that works. Expected: you hear each one, and it goes quiet at approximately 24 blocks.
- [ ] Start an alarm while an enemy aircraft is near an anti-air post. Expected: you hear the siren from far away, and the siren and the search light do not stop.
- [ ] Set `structureAnimation` to off, then `structureSound`. Expected: the parts stop, then the sounds stop.
- [ ] Install Entity Culling and stand so that a wall hides the anchor of a radar dish, but not the dish. Expected: the dish stays. If it goes away, put `civilizations:moving_part` on the exempt list of that mod and write it in the instructions.
- [ ] Look at the frame rate in a town with a train station of level 5 and in a town without it. Expected: no large difference.
## Fixes of the code audit (2026-12-27)

- [ ] Order a rail line, cancel it, and order the same line again. Expected: the second order is accepted. (`bd253cb7`)
- [ ] Order a rail line when the town has no builder, and make a builder on the next day. Expected: the builder starts the line. (`bd253cb7`)
- [ ] Start a peace vote that demands 100 crowns from the enemy. Expected: after the vote, the enemy pays you. (`74dd7b0c`)
- [ ] Offer peace for goods that your capital does not have. Expected: the offer is refused. (`74dd7b0c`)
- [ ] Stay far from an NPC town for some days, and then go there. Expected: new buildings stand at the streets, and no building stands in a different building. (`00498a21`)
- [ ] Look at a town with more citizens than the body limit. Expected: the nearest citizens have bodies. (`07a56d4f`)
- [ ] Look at a railway while the line grows, and turn the camera. Expected: the track shows with no gaps. (`8e49f90a`)
- [ ] Play for some time with many kingdoms, and search the log for "Slow work on the server thread". Expected: tell the agent the names and the times. (`7e2dddad`)

- [ ] Order a rail line and cancel it before the first track. Expected: all crowns come back, and a message shows the number. Cancel a line with some track. Expected: no crowns come back. (`5bfdf8ee`)
- [ ] Make peace, promise goods for some days, and then empty the stockpile of your capital. Expected: a message on the next day, and a war after 3 more days. Do it again and put the goods back in 3 days. Expected: no war. (`1b11dec5`)
- [ ] Stand at the town hall of your kingdom as a member, while an enemy squad is there. Expected: the enemy does not capture the town. (`7d5d0fd5`, two players)
- [ ] Wait as a member until news of a battle, a siege or a finished topic arrives. Expected: the ruler and the member get the message. (`7d5d0fd5`, two players)
- [ ] Take the controls of a train as a member. Expected: this works only if the ruler gave members the right "Trains". (`7d5d0fd5`, two players)
- [ ] Finish a battle and open "War Plans". Expected: below the plans, "Battle Reports" shows the day, the enemy, the result and the dead of the two sides. No text goes out of its box. (`4526ef05`)
- [ ] Fill a stockpile and remove a workshop with an order. Expected: the goods come back, and the stockpile shows more than its capacity. (`a08e0cb4`)

## Members and votes (branch `main`, two players)

- [ ] Open the royal screen and the "Members" tab. Expected: your name, your role and "Online" show. No text goes out of its box.
- [ ] Write the name of the second player and click "Invite". Expected: the second player gets a message in a corner of the screen, and the royal key shows a "Join" button.
- [ ] Join with the second player and press the royal key. Expected: a screen with members, votes and rights opens. It shows no button of the ruler.
- [ ] Click the role of the second player as the ruler. Expected: the role changes from member to general, then to captain of each army, then to member.
- [ ] Open "Rights" and give members the right to invite. Expected: the second player gets the "Invite" button without a new start of the screen.
- [ ] Start a vote for a war with the second player. Expected: the ruler gets a message, the "Votes" page shows the time and the ballots, and the war starts after both players vote "Yes".
- [ ] Vote for peace with an NPC kingdom. Expected: the war ends, or it goes on if the king refuses.
- [ ] Click "Leave the kingdom" one time. Expected: the button changes to "Confirm", and nothing else happens.

## Open items of 2026-12-27 (branch `worktree-agent-abbd4d50385c3c294`)

- [ ] Open the "Members" tab of the royal screen and click "Reserve". Expected: a list of all craft of your kingdom. The four page buttons fit in one row, and no text goes out of its box.
- [ ] Click "Put into reserve" for a craft that nobody uses. Expected: a message shows, and the row changes to "In reserve". Click "Take out of reserve". Expected: the row changes to "Ready".
- [ ] Look at the page during a war. Expected: the button is not active, and a tooltip gives the reason.
- [ ] Stand between two poles of a telegraph line. Expected: four thin wires hang from insulator to insulator. Turn and go away. Expected: they stay in their place.
- [ ] Break one block of the road of the line. Expected: the wires go away. Repair the road. Expected: they come back.
- [ ] Aim a dock at a coast. Expected: the ghost goes to the height of the water, and the finished dock has the same height.
- [ ] Look at an armoured train, and drive it between two platforms. Expected: it does not go through the platforms, and its model has no gaps.
- [ ] Look at an NPC town with deep water within 200 blocks after the topic "Cogs and galleys". Expected: the king builds the dock at the water, and not on dry land. A path with straight legs goes from the dock to the town. The game does not stop for a moment before the order.
- [ ] Aim a dock at a coast 100 to 200 blocks from the town. Expected: the outline of an L-shaped path to the town road shows, and it follows the ground. The preview stays smooth when you move the aim.
- [ ] Aim a dock more than 200 blocks from the town, behind a cliff, and on the land of a different kingdom. Expected: each time the dock is refused, and the text gives the correct reason.
- [ ] Order the far dock and stay near it. Expected: the builders make the path first and walk along it to the dock. They finish the dock, also the blocks under water.
- [ ] Go to a far dock from a different direction, so that the town is not loaded. Expected: the work continues without builders.
- [ ] Let people work in a finished far dock for one day. Expected: they walk along the path to the dock in the morning and back to their beds in the evening.
- [ ] Look at a path over hills and over shallow water. Expected: the steps are not higher than one block, and the water has a wooden deck.
- [ ] Save, stop and start the world while the path is not complete. Expected: the work continues, and the path is still a road of the town.
- [ ] Demolish the far dock. Expected: the dock goes away, and the path stays.
- [ ] Close a strait with a wall while an enemy army is at sea. Expected: the ships find a different coast, or the army goes home. It does not wait at the wall.
- [ ] Fight against a kingdom of a later era as the ally of a weaker king. Expected: after some days, squads of the weaker king have newer weapons.

## Telegraph wires on the map (branch `main`)

- [ ] Build a telegraph office in two of your towns with a road between them, and open the map. Expected: a thin line on small poles follows the road.
- [ ] Break one block of the road. Expected: the line becomes red and has gaps, and "Resources" shows that the wire is cut.

## War engine step 19: modern era (branch `war/19`)

- [ ] Open a town with a factory that needs electricity, and remove its power station. Expected: the panel shows "No energy" on the next day, and the factory stops.
- [ ] Look at the map with a radar in your town. Expected: a circle shows the range, and an enemy aircraft shows as a contact.
- [ ] Fire a guided missile at an aircraft. Expected: the missile turns after the aircraft, and its look and its burst are correct.
- [ ] Fly a jet from the jet airfield. Expected: it needs a long runway, and it is much faster than a propeller aircraft.
- [ ] Fly a helicopter. Expected: jump goes up, sprint goes down, and it stays in its place without a key.
- [ ] Look at the place of a helicopter on its pad and at the box models of the modern craft. Expected: no craft stands in the ground or in a wall.
- [ ] Run `/civ army pick_up <id>` for special forces far from home. Expected: the helicopter lands near them, they get in, and it brings them home.
- [ ] Send a drone past the range of the radio mast. Expected: it turns back.
- [ ] Send mechanised infantry and an infantry carrier on a march, and stand near the way. Expected: you see only the carrier. The soldiers show behind it when a battle starts.
- [ ] Upgrade a tank in a town with vehicle works. Expected: the same tank becomes a battle tank, with its new look.
- [ ] Make an assault rifle at the gun table and fire it. Expected: it is automatic and has its own model.
- [ ] Put a missile destroyer near a transport ship and fire missiles at the transport ship. Expected: many missiles miss.
- [ ] Start the modern era of your kingdom. Expected: the screens use the blue and grey theme, and all text is easy to read.

## War engine step 18: combined operations (branch `war/18`)

- [ ] Fight a near battle with riflemen, a field gun and an enemy tank. Expected: the squad that cannot hurt the tank asks for help, and the field gun or a tank fires at the enemy tank.
- [ ] Load an army into landing ships with a cruiser and run `/civ army land` for an enemy town on a different coast. Expected: the cruiser fires at the beach, the soldiers land first, the vehicles land later, and the army makes a camp.
- [ ] Look at this landing from the beach. Expected: soldiers and vehicles come ashore at a correct height.
- [ ] Put an army of paratroopers near an airfield with a transport plane, and run `/civ army drop` at a different place. Expected: the plane takes off, and each soldier falls slowly below a parachute and lands on dry ground.
- [ ] Look at the parachute. Expected: its size and its position above the soldier are correct.
- [ ] Run `/civ army feed` for a far army. Expected: a plane drops a parcel, and the army gets food and ammunition.
- [ ] Run `/civ war plans` near an enemy army in a war, and again far from all enemies. Expected: three plans or less, each with a reason and a chance. Without a visible enemy, a message says that no plan is possible.
- [ ] Watch a war of an NPC king with fighters, bombers and paratroopers. Expected: the fighters fly first, and the bombers start when no enemy aircraft is near the town. The paratroopers drop when other soldiers march to the same town.

## War engine steps 15 to 17: industrial and machine era (branch `war/14`)

- [ ] Look at the rifle, the revolver and the machine gun in the hand and in the inventory. Expected: each has its own simple model.
- [ ] Fire the machine gun when you stand, and then when you crouch. Expected: it fires only when you crouch, and the text tells you why.
- [ ] Let a machine gun squad fire at a squad that attacks. Expected: the gun moves from soldier to soldier. The attackers get slower, kneel, or go behind a wall.
- [ ] Put a field gun 100 blocks from an enemy, with no friend near the enemy. Expected: it does not fire. Move a friend near the enemy. Expected: it fires.
- [ ] Claim a coal deposit from the map. Expected: the outpost builds a coal mine, and the steelworks make steel from the coal.
- [ ] Build a telegraph office in two settlements with a road between them. Expected: a report arrives at once. Break the road. Expected: a messenger goes.
- [ ] Build a shipyard at the coast. Expected: the water line of the structure is at the water level.
- [ ] Order an ironclad, a gunboat, a steamer, a truck and a tank. Expected: each takes coal or fuel from the store, and moves slowly with an empty tank. They have box models.
- [ ] Attack a town with a bunker and a coast battery. Expected: the guns stand at a correct place in the structure and fire.
- [ ] Build an airfield, make a bomber, and run `/civ army fly <craft> strike <town>` in a war. Expected: the aircraft takes off from the runway, drops bombs on the enemy town, and lands. Look at the take-off and the landing.
- [ ] Do the same with a fighter and `intercept`, and with a transport aircraft and `transport`. Expected: the fighter waits until an enemy comes. The transport takes food to your other settlement.
- [ ] Damage the airfield while an aircraft is in the air. Expected: it lands, but no aircraft takes off until the repair.
- [ ] Let an army with tanks go through a town with walls. Expected: the tanks use the streets, do not go through buildings, and do not stand still for more than 5 seconds.
- [ ] Hold and fire the submachine gun. Expected: a small model, 30 shots, and a fast rate of fire.
- [ ] Start a battle with tanks and `/civ army strategy <army> tank_breakthrough`. Expected: the tanks go first, and the soldiers follow when the fight starts.
- [ ] Lay mines with `/civ army mine civilizations:land_mine 20`, and let an enemy tank and enemy soldiers go across. Expected: small flames show the edge only to you, some smoke shows to all, the tank stops, and your own soldiers are safe.
- [ ] Let a submarine meet a cruiser, and then a destroyer. Expected: the cruiser does not fire before the submarine does. The destroyer fires when it is near.
- [ ] Open the realm screen in the industrial era. Expected: you can read all texts in the new colours.

## Demolition (commit `508bc265`)

- [ ] Open Build, Buildings, and scroll down to a large field. Press `Demolish`. Expected: the list does not move, and the button shows `Confirm?`. Press it again. Expected: the order shows in the queue.
- [ ] Change from Buildings to Queue and back. Expected: the list starts at the top.
- [ ] Open Railways, scroll down and press a button of a line. Expected: the list does not move.
- [ ] Wait until the demolition of a large field is complete. Expected: flat dirt with no hole and no water.
- [ ] Demolish some different houses of a generated town in an old world. Expected: no part of a house stays.
- [ ] Demolish a dock. Expected: no dirt shows in the water.

## War engine step 14: gunpowder era (branch `war/14`)

- [ ] Look at a musketeer, a pikeman, a dragoon and a grenadier. Expected: each has the correct weapon. The units have no own models yet.
- [ ] Let musketeers fight without cartridges. Expected: they use the bayonet.
- [ ] Set fire to a gunpowder factory with powder in the store. Expected: one explosion, and the block limits stay correct.
- [ ] Start a siege with a cannon and a mortar. Expected: the cannon waits for a free line, and the mortar shoots over the wall.
- [ ] Attack a town with a cannon post. Expected: the cannon turns and shoots. Without staff it does not shoot.
- [ ] Give the topic "Star forts" to a capital at war with a kingdom that knows "Cannon". Expected: the town builds a ring outside the old wall, one part after the other. The bastions point outward.
- [ ] Put a gate item in a gate of the star fort. Expected: the gate closes the opening, which is 5 blocks wide.
- [ ] Let two sailing warships meet. Expected: they show their sides, keep about 48 blocks between them, and shoot with one side at a time.
- [ ] Look at a fleet that continues after a fight. Expected: the ships do not jump more than a short distance.
- [ ] Change to the gunpowder era. Expected: the screens use the blue and brass colours, and all text is easy to read.
- [ ] Let 240 soldiers with muskets fight near you. Expected: the tick time stays in the limits of M 8.4.

## War engine step 2c: musket (branch `war/2c`)

The values for speed, fall, recoil and reload time are only in `civ_weapon/musket.json`. `/reload` reads them again.

- [ ] Make the musket and four cartridges in survival. Expected: all five recipes work.
- [ ] Hold the musket, press `R` and wait 3 seconds. Expected: the screen shows the reload, one cartridge goes at the end, and the gun has one shot.
- [ ] Start a reload and change the slot. Expected: the reload stops, the cartridge stays, and the gun stays empty.
- [ ] Hold the right mouse button. Expected: the view goes nearer and you walk more slowly. Click the left button. Expected: flash, smoke, sound, and a push of the camera.
- [ ] Shoot at a target at 20, 60 and 100 blocks. Expected: you see the bullet fly. At 20 blocks it goes almost straight. At 100 blocks you must aim higher.
- [ ] Shoot at a window and at a stone wall. Expected: the glass breaks, and the stone does not.
- [ ] Click the left button on a block and on a cow in front of you with an empty musket. Expected: no block breaks, and the cow gets no hit.
- [ ] Change the reload key in the controls. Expected: the new key reloads, and `R` does not.
- [ ] Look at the musket in the hand, on the ground, in an item frame and on a different player. Expected: the barrel points forward. The model is a stand-in.
- [ ] Two players shoot at each other. Expected: each player sees the bullet and the smoke of the other.
- [ ] Do this again with a delay of 100 ms. Expected: the shot still feels immediate.

## Smarter builders (branch `feat/smarter-builders`)

- [ ] Order a house and stand near it until it is complete. Expected: builders walk to the work, each in a different part. No builder teleports, and no block appears with no builder near it.
- [ ] Watch a tall building, for example a town hall. Expected: builders use scaffolding and remove it at the end. Decide if the speed feels correct.
- [ ] Stand in the way of a builder, or put blocks around it. Expected: it finds a different way or gives its block to a different builder. It does not stand still for a long time.
- [ ] Watch a building when its roof closes. Expected: a builder inside walks out. If it must open a wall, it or a different builder closes the wall again.
- [ ] Walk away from a site for some minutes and come back. Expected: the building made fast progress while you were away.
- [ ] Watch citizens go through the doors of a house for some minutes. Expected: no citizen stays in a doorway and pushes against the open door.
- [ ] Look for "No builder can reach the work" in the log. Expected: it is not there. If it is there, record the building and the position.

## Fog, resources and costs (commit: not made yet)

- [ ] Open the realm map at 128 chunks in a new world. Expected: moving fog covers the land that you did not visit. Walk 200 blocks and open the map again. Expected: the fog opens along your path.
- [ ] Walk through your capital for some minutes, also near rivers and the edge. Expected: the "Wilderness" title does not appear inside the settlement.
- [ ] Become a ruler. Expected: five resource bars show at the top right. Order a building. Expected: the numbers roll down and a red change shows.
- [ ] Get a potion effect, and then a toast. Expected: the resource bars move down and do not cover them.
- [ ] Open the Resources tab, scroll down and wait for a day change. Expected: the scroll position stays.
- [ ] Play 10 days in a settlement with one lumber camp and one mining camp. Expected: wood and ore increase each day. Decide if the costs feel correct.
- [ ] Watch an NPC settlement for some days. Expected: it still grows.
- [ ] Before you are a ruler, get a bad reputation and open the Reputation screen. Click `Pay fine` without sufficient crowns. Expected: the reason shows in red under the bar. Click it with sufficient crowns. Expected: the reputation becomes 0.

## Realm map from the seed (commit: not made yet)

- [ ] Open the realm map at 64 and at 128 chunks and drag it. Expected: the map moves at each scale. It stops 512 blocks after the last explored land or known settlement.
- [ ] Drag the map to land that you did not visit. Expected: only fog shows, and the game does not stop.
- [ ] Put the mouse on an explored settlement of a different kingdom at 128 chunks. Expected: a tooltip shows its name and its kingdom.
- [ ] Drag the local map to an explored settlement of a different kingdom. Expected: its streets and buildings show.
- [ ] Wait for a golem to appear in a settlement with a copper pole on the town square. Expected: the golem stands on the ground, not on the pole.

## Map, roads, fines and night fights (commit: not made yet)

Use a new world. The layout of settlements is different from old worlds.

- [ ] Open the realm map at 64 and at 128 chunks and drag it a long distance. Expected: the borders that you saw stay. New borders appear at the edge.
- [ ] Drag the local map over a large forest. Expected: the trees look the same as before, the map moves smoothly, and there is no strip without trees between tiles.
- [ ] Open the map at each scale. Expected: your face shows at your position, and a small pointer shows where you look. Turn the map. Expected: the marker turns with it.
- [ ] Drag the map away from your position. Expected: your face stays at the edge of the map, and the pointer shows the direction to you.
- [ ] Go to the Nether and open the map. Expected: no marker.
- [ ] At night, blow up the house of citizens who sleep. Expected: they stand up, they do not shake, and they can die immediately. Hit one until your reputation is -60. Expected: healthy adults attack you.
- [ ] Let a citizen with an axe hit you in full netherite with Protection 4. Expected: one hit costs less than one heart. Put on an elytra in place of the chestplate. Expected: one hit costs up to two hearts.
- [ ] As a ruler with bad reputation in a different kingdom, click `Pay fine` with sufficient coins in the treasury and none in the inventory. Expected: the treasury pays, and the reputation becomes 0.
- [ ] Look for a capital and a village of its kingdom. Expected: no road connects them.
- [ ] Set `settlementRoads` to `true` in the configuration and make a new world with mountains. Expected: a road goes through a mountain in a tunnel and does not climb on a bridge.
- [ ] At night, light TNT on the floor beside a bed with a sleeper, and then TNT on a block beside a different bed. Expected: the two sleepers die.
- [ ] Watch the doors of a town hall in the day. Expected: citizens walk across the carpet and through the door, and do not stop at the door frame.
- [ ] Find a new capital and look at it from above. Expected: trees stand in all the free ground, and not mainly in the corners of the wall.
- [ ] Stand in a settlement and run `/civ debug village`. Expected: the overlay shows that settlement. Walk out of it. Expected: a message says that you are not in a settlement.

## Structure gallery debug command (commit `feat(command): add /civ debug structures gallery`)

- [ ] Make a new superflat creative world. Run `/civ debug structures`. Expected: all templates appear in a grid that starts 3 blocks south-east of you. Layer 0 of each template replaces the ground blocks, as in a real build. Each structure folder has its own row, and the levels of that folder stand side by side. An oak sign in front of each structure shows its template name. The chat message gives the number placed and the two corners of the grid.

## Plan 6, outposts and camps (commit `feat(kingdom): outposts pay through their parent`)

- [ ] As a ruler, open the Resources tab and scroll to the lands that you can claim. Expected: each row shows the land, the distance, the position and a reason or an instruction. The text fits in the row. The `Claim` button works only on the land where you stand.
- [ ] Stand on forest or rocky land and click `Claim`. Expected: a message gives the position, 120 crowns and 60 wood go, and 4 builders move to the outpost. They lay a track and build the outpost, the bunkhouse and the camp while you stay near.
- [ ] Walk away from the complete outpost and wait some days. Expected: the link shows as working, and wood or ore arrives at your settlement.
- [ ] Build a lumber camp on forest land. Expected: the camp takes up to 4 idle people from the parent, and wood grows in the outpost stockpile at about 40 each day with 4 workers.
- [ ] Build a mining camp on rocky land. Expected: ore grows at about 24 each day with 4 workers.
- [ ] Put a lumber camp on rocky land. Expected: no wood is made.
- [ ] Fill the outpost stockpile to its capacity. Expected: production stops and nothing is lost.
- [ ] Order a lumber camp in the Build tab and aim at a free forest. Expected: the preview is green and shows the extra price of the claim (120 crowns, 60 wood, 4 builders). Confirm. Expected: a message gives the position of the outpost. The builders lay a track along the front of the camp, build the outpost, and then build the camp exactly where you put it. Then the outpost orders a bunkhouse.
- [ ] Aim a mining camp at a forest. Expected: the preview is red, and the reason tells which camp the land needs.
- [ ] Aim a lumber camp at a forest that your scouts did not look at yet, and do not move. Expected: the message about the scouts goes away after a short time.
- [ ] Stand in a complete outpost, open the Build tab and order a lumber camp beside the dirt track. Expected: the prices show the goods of the parent settlement, and the parent pays.
- [ ] Run `/civ debug resource_lands` near a forest. Expected: walls of particles show the border of each resource land near you (green: wood, yellow: rich wood, orange: ore). The line above the hotbar shows the land, its owner and if you can claim it. Run the command again. Expected: the walls stop.

## Plan 6, links (commit of the links and refinery core)

- [ ] Put a road of about 100 blocks from a camp to its parent. Expected: goods arrive about 1,000 ticks after the day starts, and the link shows as working.
- [ ] Break one block of the road. Expected: the link stops, and the screen says why (once the screen exists).
- [ ] Fill the parent stockpile. Expected: goods stay at the camp.
- [ ] Build a train station at each end and run a train. Expected: rail carries the goods, and the road carries nothing while the rail works.

## Plan 6, refinery and energy

- [ ] Put ore and wood into a refinery. Expected: metal grows. Wood stops at the reserve of 64.
- [ ] Use a lava bucket on a refinery furnace (once the game side exists). Expected: energy rises by 66, and the empty bucket comes back.
- [ ] Let a player from another kingdom use a lava bucket on the refinery. Expected: nothing happens.

## Plan 6, public services and station towns

- [ ] Grow a settlement to 20 citizens. Expected: the approval factor "services" drops until a warehouse is built.
- [ ] Put a train station 399 blocks from the nearest settlement, then 400 blocks. Expected: the first stays an outpost, the second becomes a hamlet.
- [ ] Grow a hamlet to 15 citizens. Expected: it becomes a town with a new name (Oakford, Jungleton or Ironridge) and keeps its land.
- [ ] Leave a hamlet with no goods and no free jobs for 14 days. Expected: one citizen moves back to the parent.

## Construction executor and placement, Task 8, Step 2

Commit: see `git log` for `test(construction): stabilise executor game tests`.

- [ ] Find a vanilla village. Run `/civ crown`. Expected: the reply counts citizens and buildings.  
- [ ] Run `/civ citizen spawn builder` twice. Run `/civ build place civilizations:town_hall`. Put the entrance on a village path and confirm. Expected: plants and logs go first, then the ground levels, then the walls rise from the bottom, torches and doors last.  
Tested: The spwan builder command works (although i dont know know where the builders went.) and the build townhall command might be bugged because im not able to build it even though i cleared out a region and its near the path. check this

- [ ] Order a house and a wheat field the same way. Expected: both sites build as above.
- [ ] Go 1,000 or more blocks away. Run `/civ sim advance 1 days`. Run `/civ build list`. Expected: the list shows progress numbers. Go back. Expected: the backlog applies with no visible lag spike (check the frame and tick times on the debug screen), and the site matches the numbers.
- [ ] When 2 houses are done, run `/civ build upgrade <town hall id>`, then `/civ build finish`. Run `/civ debug village`. Expected: the radius ring shows at 64.
- [ ] Deposit at the town hall lectern. Expected: the deposit works, and the bell does not take coins.
- [ ] As the ruler, right-click the town hall lectern with an empty hand. Expected: the royal screen opens and shows the settlement of that town hall.

## World save speed (ADR 0055)

- [ ] Fly through new terrain for 2 minutes at render distance 32, then select "Save and Quit to Title". Expected: the title screen shows in a few seconds. Open the world again. Expected: all terrain and buildings are present, and the log has no chunk error.

## Builder dispatch

Commit: see `git log` for `feat(construction): builders take near work from the backlog`.

- [ ] Run `/civ citizen spawn builder` once. Run `/civ build place civilizations:house` and confirm. Stand within 10 blocks. Expected: the builder walks to each item, swings its arm twice, and the block appears in backlog order.
- [ ] Spawn 3 builders and order a town hall. Expected: the builders work at different places and the blocks still appear in order.
- [ ] Walk 200 blocks away while the site builds. Expected: the site continues with no builder walking and no error in the log.

## Clock jump limit

Commit: see `git log` for `fix(sim): limit the forward clock jump to one day per tick`.

- [ ] Rule 3 villages. Run `/time add 10000000`. Expected: the server does not freeze. The villages catch up over a few seconds.

## Overlap with another village

Commit: see `git log` for `fix(placement): refuse orders over another village`.

- [ ] Make two villages with bells 40 blocks apart. Rule one. Order a house over a house of the other village. Expected: the order is refused with "other village".

## Emigration, food, reputation decay, claims (queue 3)

Commits: see `git log` for T1 to T4 (`fix(sim): emigration is not cancelled by growth`, `feat(sim): food production from building effects`, `feat(sim): reputation decays`, `fix(sim): reached flag marks only the current claim`).

- [ ] Run `/civ approval set 10` and `/civ sim advance 3 days`. Expected: the population goes down by 1 each day. The chronicle shows "<name> left".
- [ ] Put 2 farmers on 1 wheat field. Run `/civ sim advance 1 days` and `/civ debug village`. Expected: food production is 12.
- [ ] Run `/civ rep set 100` on an unclaimed village and `/civ sim advance 20 days`. Expected: the reputation is below 100.
- [ ] Run `runClient`. Kill a builder in the middle of its work. Expected: after the respawn, no block appears with no builder near.

## Raid victory, hero, bell, definitions, ledger (queue 4)

Commits: see `git log` for T1 to T6 (`feat(village): approval event for a defended raid` and later).

- [ ] Rule a village. Run `/effect give @s minecraft:bad_omen`. Enter the village and win the raid. Expected: the chronicle shows "raid defended" one time. The events part of the approval shows `raid_defended`.
- [ ] Win a raid in a ruled village. Save and quit within 30 seconds. Load the world again. Expected: the chronicle has one "raid defended" line, and the event timer does not restart.
- [ ] Win a raid in an unclaimed village to get Hero of the Village. Expected: the player is eligible to be crowned with reputation 0.
- [ ] In creative mode, fill the inventory. Sneak and use the bell of your village with an empty hand. Expected: the coins drop at your feet.
- [ ] Put a building JSON with `"buffer": -1` in a datapack. Run `/reload`. Expected: a log line names the bad file. The other buildings load. The server keeps running.
- [ ] Note the treasury. Run `/civ sim advance 1 days`. Expected: the treasury changes by taxes plus levy minus wages and upkeep, as before the ledger.
- [ ] Put an old `civilizations.json5` that has `foodPerFarmerField` in the config folder. Start the game. Expected: the game starts and the log shows no error for that key.

## Queue 5

- [ ] T1 (SHA: see `git log`, `fix(village): container penalty`). Take an item from a village chest. Disconnect. Connect again. Expected: your reputation in that village went down.
- [ ] T2 (`fix(sim): moved bell keeps its unclaimed village`). Earn reputation in an unclaimed village. Move the bell 20 blocks. Earn reputation again. Expected: it is the same village, and the old reputation is kept.

## Village growth (plan 7, tasks 1 to 5)

Commits: see `git log` for `feat(sim): village growth needs` to `feat(command): /civ growth on, off, status, now`.

- [ ] Crown a village. Build the town hall (`/civ build finish`). Run `/civ treasury add 1000`. Run `/civ citizen spawn builder` 3 times. Run `/civ sim advance 1 days` and `/civ growth status`. Expected: `growth on, need beds`. Within 10 seconds, a house job appears next to a road (`/civ build list`).
- [ ] Stand near the new house site. Expected: the builders build it. No road block is removed.
- [ ] Run `/civ growth off` and `/civ sim advance 3 days`. Expected: no new growth job.
- [ ] Run `/civ growth on`. Set the treasury to a value just below the reserve (50) plus the house cost (30). Expected: no order happens until the treasury is at least 80.
- [ ] Walk 1,000 blocks away. Run `/civ sim advance 3 days`. Return. Expected: a growth job appears within 10 seconds of the return, not while away. The debug screen shows no tick spike.
- [ ] Run `/civ growth now`. Expected: the reply is `nothing needed` or the result of the order.

## Placement refusal reasons and new templates (queue 6)

Commit: see `git log` for `fix(placement): bake the new templates and name every refusal reason`.

- [ ] Run `/civ build place civilizations:town_hall`. Put the ghost so that the marked entrance box does not touch a path. Press the confirm key. Expected: one red chat line for each problem, for example "The entrance (the marked box on the ghost) must touch the village road".
- [ ] Put the entrance box of the ghost on a path block and confirm. Expected: the order is accepted and the town hall (the new, larger design) builds.

## Where the builders go (queue 6)

Commit: see `git log` for `feat(command): citizen spawn and list report the body position`.

- [ ] Run `/civ citizen spawn builder`. Expected: the reply gives the name, id, job and "body missing, spawns near X Y Z". The spot is near the village bell.
- [ ] Wait 6 seconds. Run `/civ citizen list`. Expected: each citizen line shows the job and "body at X Y Z".
- [ ] Wait 2 minutes with no order. Run `/civ citizen list`. Expected: the builder is still in the village and does not go far from the bell.

## Town hall levels 3 to 5, train station, warehouse (queue 6)

Commit: see `git log` for `feat(data): definitions for town hall levels 3 to 5, train station and warehouse`.

- [ ] Run `/civ build place civilizations:warehouse` and `/civ build place civilizations:train_station`. Expected: the ghost shows the template. With enough coins and a road, the order is accepted.
- [ ] Upgrade a town hall with `/civ build upgrade <id>` up to level 5 (use `/civ treasury add` and build the houses). Expected: each level needs the houses and coins in `docs/awaiting-author.md`.

## Seats, citizen list and reputation (queue 2)

Commit: see `git log` for `fix(economy): every village of a ruler can be a seat`.

- [ ] Rule two villages with one account. Ring the bell of the second village with an empty hand and shift. Expected: crowns come out of the treasury of the second village.
- [ ] Kill a citizen. Run `/civ citizen list`. Expected: the line ends with "body dead".
- [ ] Go far from a village with a missing citizen body. Run `/civ citizen list`. Expected: "missing, spawn area not loaded", and no chunk loads (no lag spike).
- [ ] Trade with a villager in a village. Expected: reputation rises (check with `/civ reputation` if present).

## Growth switch in the royal view (queue 2)

Commit: see `git log` for `feat(realm): growth row and SetAutoGrowth request`.

- [ ] Open the royal screen, Build section. Press the growth button. Expected: the label changes between "Growth on" and "Growth off", and `/civ growth status` agrees. The line `Needs: ...` shows the need. A job from growth shows `planned by the village` in the work queue.

## Royal screen, client (queue 3)

Run `./gradlew.bat runClient`, make a new world. A client screenshot test is not set up. Take the screenshots by hand with F2 (`screenshots` folder).

- [ ] Press `J` before the crowning. Expected: the reputation screen opens. `Esc` or `J` closes it.
- [ ] `/civ rep set 1 100`, then use the bell. Expected: the coronation screen opens. Press `Be crowned`. Expected: the screen closes, you rule the village, the hint toast `Press J to rule your village` shows at the top right.
- [ ] Press `J`. Expected: the Royal Realm screen opens with a banner, a village card, the map, and the right column (treasury, population, food bar, beds bar, 7 day ledger). Screenshot it as `royal_realm`.
- [ ] Check that `J` is not bound by vanilla in Options, Controls.
- [ ] Open each tab (Citizens, Build, Treasury, Approval). Expected: the data shows. Screenshot each.
- [ ] Citizens: press plus on the builder target. Expected: the list changes while the screen is open. The job button cycles through Auto, Builder, Farmer, Trader, Idle.
- [ ] Build: order a house. Expected: the screen closes and placement starts. A disabled order button shows the reason in its tooltip.
- [ ] Build: press Demolish twice on a building. Expected: the first press shows `Confirm?`, the second sends the order.
- [ ] Treasury: press plus and minus for the tax rate. Expected: the percent and the forecast change.
- [ ] Hover over a construction site on the map. Expected: a tooltip with the building name, `Building...` and `next/total`.
- [ ] Leave the screen open and run `/civ sim advance 1 days`. Expected: the ledger gets a new row. Note any flicker or scroll jump.
- [ ] Run `/civ build finish` on a queued house. Expected: a toast `House L1 finished`.
- [ ] Go 1,000+ blocks away and press `J`. Expected: the map shows the last tiles. Upgrade says `Go closer`.

## Entrance, jobs, reputation and time decisions (queue 3)

- [ ] Place a town hall: lay a path along the front of the hall site and extend it to the west edge. Expected: the ghost is valid and the order is accepted. Upgrade the hall to level 2. Expected: the upgrade is accepted on the same path.
- [ ] Place a warehouse and a train station in the same way. Expected: the same result.
- [ ] Rule a village with only children or traders and with growth on. Expected: growth builds no field.
- [ ] Run `/civ citizen job <id> trader` for a citizen that was never a villager with a trade. Expected: the red message "only a citizen with trade offers can be a trader".
- [ ] Open a chest next to a hopper that drains it, and close it with no take. Expected: no reputation loss. Take an item by hand. Expected: reputation loss.
- [ ] Run `/gamerule advance_time false`. Wait for 2 game minutes, with a ruled village. Expected: the daily step does not run yet, but `/civ time advance 1 days` and normal ticks move the simulation clock (the debug overlay time still counts).

## Village growth path (plan 7, task 7)

- [ ] New world. Crown a village, build the town hall (`/civ build finish`), run `/civ treasury add 1000`.
- [ ] Run `/civ citizen spawn builder` three times, then `/civ sim advance 1 days`. Expected: `/civ growth status` shows `need BEDS`. Within 10 seconds a house job appears at a road, and the toast "Your village now plans its own houses and fields" shows once.
- [ ] Stand near the site. Expected: builders build it. No road block is removed.
- [ ] Run `/civ growth off` and `/civ sim advance 3 days`. Expected: no new growth job.
- [ ] Turn growth on and set the treasury just above the reserve. Expected: no order until the treasury allows it.
- [ ] Walk 1,000+ blocks away and advance 3 days. Return. Expected: a growth job within 10 seconds of the return, not while away.
- [ ] Watch the debug screen during the walk-away step. Expected: no tick spike from the site search.
- [ ] Run `/time add 240000` in a ruled village. Expected: no server freeze. The simulation catches up one day per tick.
- [ ] Run `/civ build upgrade` on a building when the treasury is too low. Expected: a red message, no error in the log.

## Railways plan 2: layer blocks

Commit: c93aee0 (branch `railways`).

- [ ] Run `/setblock ~ ~ ~ civilizations:ballast_layer[layers=5]`, then the same for `stone_brick_layer` and `grass_layer`. Expected: each block shows its texture (gravel, stone bricks, grass top with dirt sides) and is 5/16 of a block high.
- [ ] Put a `grass_layer` in two different biomes (for example plains and swamp). Expected: the grass top has the colour of the biome.
- [ ] Put a full stone block next to a 5-layer block. Expected: the side faces show no holes.
- [ ] Set `layers=16`. Expected: the block looks like a full block, and the faces against full neighbours are hidden.
- [ ] Break a layer block in survival. Expected: nothing drops.

## Railways plan 4: route planner

Branch: `rail-4-7`.

- [ ] Make two villages of one kingdom. Give each a level 1 station, about 300 blocks apart. Run `/civ treasury add 100000` for the first village.
- [ ] Run `/civ rail nodes`. Expected: two nodes for each station.
- [ ] Run `/civ rail order <fromNode> <toNode>` with one node of each station. Expected: the message "Line ordered". The treasury does not change at this moment.
- [ ] Wait a few seconds. Run `/civ rail edges`. Expected: the line has the status `BUILDING` and a length. The treasury is lower. The chronicle of the village shows "Line planned for N coins", and the ruler gets the same message in the chat.
- [ ] Run `/civ rail order` again with the same nodes. Expected: a red message "These nodes already have a line".
- [ ] Run `/civ rail cancel <edgeId>`. Expected: the line stays as a dead track with no owner. The treasury does not change.
- [ ] Put an ocean between two stations. Run `/civ rail order`. Expected: the status becomes `FAILED` with the reason "no land route", and the treasury does not change.
- [ ] Set the treasury to 0 and order a line. Expected: the line disappears and the chronicle shows "Cannot pay N coins for the line".
- [ ] Order a line and stop the server at once. Start it again. Expected: the line is planned after the start.

## Railways plan 5: construction

Branch: `rail-4-7`.

- [ ] Order a line as in plan 4. Give the village two builders. Expected: `/civ rail edges` shows that `built` increases. Two builders leave the village and stay near the end of the built track.
- [ ] Stand at the end of the built track. Expected: the builders dig and place blocks in order: clearing first, then fill, then the bed, then walls and lanterns.
- [ ] Take screenshots of a cutting, a tunnel mouth and a bridge pier.
- [ ] Fly far away from the line and come back. Expected: the track bed in the chunks that loaded again is complete. No chunk was loaded by the mod.
- [ ] Break a bed block of a finished part of the line and walk away and back. Expected: the bed block is back. A hole that you dug in the cutting slope stays.
- [ ] Put a chest on the path of the line, before the builders reach it. Expected: the line becomes `BLOCKED`, and the ruler gets a message with the position. Remove the chest and run `/civ rail resume <edgeId>`. Expected: the line continues.
- [ ] Upgrade a station. Expected: the bed of the old throat tracks is removed in loaded chunks.

## Railways plan 6: track on the client

Branch: `rail-4-7`.

- [ ] Watch a `BUILDING` line. Expected: rails, sleepers and ballast follow the curve, also through a throat S-curve. The track stops at the built distance and grows as the builders work.
- [ ] Expected: the track sits on the layer blocks with no visible gap. It is dark at night and light in the day.
- [ ] Leave the world and join again. Expected: all lines show at once.
- [ ] Join a second world with no lines. Expected: no track from the first world.
- [ ] With 2 lines on screen, compare the frame time with the frame time with no lines (F3 frame graph).
- [ ] Take screenshots of a curve, a slope and a bridge.
- [ ] Stand at a tunnel mouth and take a screenshot of the track light change from sky light to the tunnel interior.
- [ ] Place a lantern next to cached track at night or in a tunnel. Expected: the track near the lantern becomes light at once with no world reload.

## Railways plan 7: trains

Branch: `rail-4-7`.

- [ ] Finish a line between two stations with one platform each. Run `/civ rail train buy <edgeId> L,W,C`. Expected: "Train #N bought". Run it again. Expected: a red message that the line has the most trains.
- [ ] Run `/civ rail train list` a few times over two minutes. Expected: the phase changes from docked to departing, speeding up, on the way, slowing down and arriving, and the node changes.
- [ ] Give the first village a large food store and the second village many citizens. Expected: the train carries food to the second village.
- [ ] Run `/civ rail train order <trainId> minecraft:oak_log 64` with logs in the stockpile. Expected: the logs move to the other village.
- [ ] Give the first village idle citizens and the second village free beds and jobs. Expected: some citizens move to the second village.
- [ ] Try to upgrade or demolish a station while a train is there. Expected: "a train is at this station".
- [ ] Open the royal screen and the Railways tab. Expected: the line with its status and built percent, and its train below it. Take a screenshot.

## Railways plans 9 and 10: bridges

Branch: `main`.

- [ ] Make two stations about 300 blocks apart with a wide river between them. The river must cross the line at an angle. Order a line between the stations. Expected: the bridge is straight and goes along the X axis or the Z axis.
- [ ] Wait until the line is built. Expected: the bridge has piers, a truss on both sides, portal beams and hanging lanterns over the track.
- [ ] Look along the deck. Expected: no wall block stands alone in the air, and no water is on the deck.
- [ ] Take a screenshot of one bridge.

## Railways plans 8 and 11: train entities, riding and interiors

Branch: `main`.

Set-up: crown one village with `/civ crown`. Go to a second village and run `/civ kingdom annex`. The command adds the village around you, or the village with the nearest bell, to your kingdom. Then the two villages can have a line between their stations.

- [ ] Buy a train `L,C,C` on a finished line. Expected: the locomotive model and two coaches show on the platform and move smoothly.
- [ ] Look at the locomotive cab from the side. Expected: the model is centred on the car. The cab box of `CarInterior` (`-1.9` to `-0.8` along the car) is inside the cab.
- [ ] Right-click a docked coach. Expected: you stand inside the coach, not seated, with the floor under your feet.
- [ ] Walk forward and back while the train moves at full speed. Expected: the movement shows at once and does not jump back. Look at a window frame near the camera. Write any shake in `docs/issues.md`.
- [ ] Walk through the gangway into the next coach. Expected: no jump of the camera.
- [ ] Right-click near a bench. Expected: you sit. Press Shift. Expected: you stand up. Press Shift while the train moves. Expected: nothing happens.
- [ ] On a curve, look straight ahead. Expected: the camera turns with the coach.
- [ ] As a ruler, right-click the locomotive of a docked train. Expected: the action bar shows the notch. Press forward once: the train departs at a quarter of the top speed. Press back until notch 0: the train stops on the track.
- [ ] Ride into a tunnel at night. Expected: the coach lamps are lit and the world shows through the windows.
- [ ] Leave the world while riding, join again. Expected: you stand on the track.
- [ ] In third person: a walking rider stands, a seated rider sits.

## Scaffolding removal, quiet builders and the search row (2026-12-25)

- [ ] Order two tall buildings far from each other and watch the end of the work. Expected: a builder removes all the scaffolding of one tower, then goes to the next tower. No scaffolding stays.
- [ ] Put a wall around a scaffolding tower that is not in use. Expected: the builders remove the other scaffolding first. Then they remove this tower from a distance.
- [ ] Stand near builders at work for some minutes. Expected: you hear blocks, but no villager voice. Hit a builder: you hear the hurt sound.
- [ ] Open Build, then "Your buildings". Expected: the search box fills the row and shows "Search by name or ID". The total is on the line of the column names, at the right. Type a name: the total changes to, for example, "3 of 40".

## Plan-aware scaffolding, doorway holds and builder debug (ADR 0035, 0036)

Commit: not committed yet (working tree of 2026-12-15).

- [ ] Run `/civ debug builder` near a ruled village with 2 or more builders and a build in progress. Expected: each builder shows as one solid colour (no yellow). Its target block has a box in the same colour. Blocks where a builder plans scaffolding show yellow. Run the command again: all colours go away.
- [ ] Build a two-storey house with 2 builders. Expected: a tower stays up while roof work near it remains, also when the builders wait for labour. A builder does not climb a tower that another builder is on.
- [ ] Send two citizens through one door in opposite directions. Expected: one steps aside 2 blocks from the door and lets the other pass, then goes through.

## Doors and builders that seal themselves in

Commit: not committed yet (working tree of 2026-12-16).

- [ ] Send 4 or more builders through one wooden door to a build site. Expected: the door opens once and stays open while builders are in it or walk to it. It closes when the last builder is 2 blocks away. It does not open and close quickly.
- [ ] Build a town hall level 1 with 3 or more builders and watch the roof. Expected: no builder stays inside the roof or the attic. When the last roof block would close a builder in, the builders do other work first. Then the builder walks out, or goes out with a puff of smoke, and the block is placed.

## Railways tab, job counts and building search

Commit: not committed yet (working tree of 2026-12-15).

- [ ] Rule a kingdom of 2 villages that each have a train station. Open the royal screen (J), tab Railways, press New line. Expected: both villages show under From and To. The card shows the distance and an estimated cost. Press Order line. Expected: the line shows as Planning, then Building with a progress bar.
- [ ] Choose the same village for From and To. Expected: a red note and the Order line button is off. Order a line that exists. Expected: "These villages already have a line".
- [ ] With only 1 station in the kingdom, open New line. Expected: a note says a second station is necessary.
- [ ] On a building line, press Cancel, then Sure?. Expected: the line goes away or becomes abandoned track.
- [ ] On an open line, press Buy a train. Add 2 wagons and 1 coach. Expected: the strip shows locomotive, wagon, wagon, coach, and the length text turns red when the train is longer than the platform. Press Buy train. Expected: the train shows under the line.
- [ ] Load the save where Buy a train said "The longest train that fits the stations is 0.0 blocks". Go near each station. Expected: within a few seconds the blocked station tracks are no longer blocked and finish. The spruce-plank sleepers in the station floor stay. Then Buy a train works. On a new station, order a line after the builders finish the station floor. Expected: no station track is blocked at the station floor.
- [ ] Place a train station. Expected: two long outlines on the ground at the sides of the ghost show where the station tracks go. Move the ghost so that an outline crosses a house or a construction site that is not built yet. Expected: the outlines turn red, a red box stands on the building, and the HUD says "In the way: House #N at x, z" (or "construction site of ..."). Move the ghost away. Expected: the outlines turn white and the box goes away.
- [ ] Press Goods on a train. Press +16 on an item in the stockpile. Expected: "carry 16". Run `/civ rail train list`. Expected: the train orders show 16 of that item.
- [ ] Citizens tab with 9 citizens: press + on Builder many times. Expected: Builder + Farmer never go above the adults that are not traders. Each box shows "working/wanted". Move the mouse slowly over all of the count, also the empty space at its left. Expected: the tooltip shows and the game does not crash. A save with old high targets shows fitted numbers after the next job assignment.
- [ ] Build tab, page Your buildings. Expected: each row shows "#ID". Type "house" in Search. Expected: only houses show, and the count says "N of M shown". Type "#12". Expected: only building 12 shows. Type "j" in the box. Expected: the screen stays open. Wait for a sync while you type (a builder places a block). Expected: the box keeps focus and the text.

## Rail planner failure reasons

Commit: not committed yet (working tree of 2026-12-16).

- [ ] In the save with Village 1 (y 97) and Village 2 (y 66), open the Railways tab and press Plan again on the failed line. Expected: chat says "Line failed:" and one of these reasons: "too steep: climbs N blocks in M blocks of track, needs K", "curve too tight", "curve crosses ocean", "no land route" or "route too long". Send the reason to Claude.

## Coronation fanfare

Commit: not committed yet (working tree of 2026-12-17).

- [ ] Ring the bell of an unclaimed village and confirm the coronation. Expected: you hear the vanilla challenge-complete fanfare once. Other players do not hear it. A "Goal Reached! Long Live the King" toast with the crown icon shows, and chat announces the advancement.
- [ ] Open the advancements screen (L). Expected: a "Civilizations" tab with a bell icon. "Long Live the King" is done.
- [ ] Run `./gradlew runGameTest -PgameTestFilter=CrownedAdvancement` when the Xaero game test crash is fixed (see `docs/issues.md`). Expected: the test passes.
- [ ] Run `/civ crown` in a vanilla village. Expected: the same fanfare plays.

## Rail line quotes

Commit: see `git log` for `feat(rail): show the quote with Build and Discard in the Rail panel`.

- [ ] Open the Rail panel, choose two villages with a station and press Plan line. Expected: the line shows "Planning", then "Quoted" with the total, the parts that are not zero, and "Quote expires in 24 hours". The treasury does not change.
- [ ] Look at the route of a quoted line in the world. Write down if it shows as a ghost or not.
- [ ] Look at a quoted line, a planning line and the Cancel tooltip. Expected: no text is cut. The Build button says "Build", and the cost shows on the line below it.
- [ ] Wait until a quote expires with the Rail panel open, then press Build. Expected: the message "The line has no quote to build. The quote may have expired. Plan the line again", and no crowns are paid.
- [ ] Press Build with enough crowns. Expected: construction starts and the treasury drops by N. With too few crowns, expected: the message "Needs N crowns, the village has M", and the line stays quoted.
- [ ] Press Discard on a quoted line. Expected: the row goes away and no crowns are paid.
- [ ] Plan a line, then run `/civ sim advance 1 days`. Expected: the quote goes away and the rulers get "The quote for the line A → B expired".
- [ ] Run `./gradlew runGameTest -PgameTestFilter=RailRoutePlannerGameTest` when the Xaero minimap jar is not in `run/mods`. Expected: all tests pass, including `buildOnAQuoteStartsConstruction` and `buildOnAMissingLineFails`.

## Rail route lengthening

Commit: see `git log` for `feat(rail): retry steep and tight lines with detours and longer run-outs`.

- [ ] Plan a line between two stations on a hillside that failed with "too steep" before. Expected: the line gets a quote with an arch to one side (turn out, straight, turn back). Write down how the arch looks, how long it is, and how many cuttings and embankments it needs. In unit tests on a flat ramp, the arch is about 2 times longer than the climb needs.
- [ ] Plan a line between two stations that face the same way and failed with "curve too tight" before. Expected: in most cases the line gets a quote. Some lines still fail, because the tight curve is in the middle of the route (see "Tight curves in the middle of a route" in `docs/issues.md`).
- [ ] Plan a hard line (steep, long). Expected: the server does not lag, and the quote arrives in about 30 seconds or less.

## Low bridge span is a solid wall

Commit: see `git log` for `fix(rail): a low bridge span is a solid viaduct wall`.

- [ ] Build a line with a low bridge (deck less than 8 blocks above the ground), for example next to a station wall. Expected: there is no open gap under the deck. The span is a solid wall of stone bricks from the ground to the deck.
- [ ] Build a line with a high bridge (8 blocks or more above the ground). Expected: the arches between the piers are still there.

## Docked train centred on the platform

Commit: see `git log` for `fix(rail): a docked train has its coaches on the platform`.

- [ ] Ride or watch a train arrive at a level 1 station. Expected: the coaches stand on the platform, centred on its middle. The locomotive stands beyond the platform end.
- [ ] Wait until the train departs again. Expected: the locomotive leaves first toward the main line. The train does not jump or flip during the dwell, except that the locomotive changes ends once at docking.
- [ ] Try to buy a train with 3 coaches at a level 1 station. Expected: the purchase is refused, and the message gives the longest train length that fits the platforms.
- [ ] Run two lines that end at the two ends of one station. Expected: both lines use the same platform tracks, and a train waits when the platform track is busy.

## Flat pads in the terrain

Commit: see `git log` for `feat(worldgen): flat pads with slopes`. Pictures: `docs/design/flat-pad-*.png`.

The property `civilizations.testPads` does not exist any more. Each settlement of a new world is on a pad. See "Settlements in a new world".

- [ ] Plant a sapling in a settlement and use bone meal. Expected: a tree grows.

## Settlements in a new world

Commits: see `git log` for `feat(worldgen)`.

**A world gets settlements only when these four structures exist:** large field, wall, wall corner and gate (`docs/template-dimensions.md`). If one is missing, the log has "This world gets no settlements". Make a new normal world. An old world does not change in the chunks that exist.

Do these checks on the seeds 1 to 10. Use `/civ world locate capital`, `/civ world locate village` and click the green coordinates.

- [ ] Make a new world. Expected: you start 90 to 140 blocks from a village, on dry ground, and you can see the village.
- [ ] Look at one capital. Expected: the wall is closed, each main street goes through a gate, and no building is in a street or in the wall.
- [ ] Look at one village. Expected: each building has a street at its entrance. Trees, bushes and flowers are in the free areas. No natural tree is in a building.
- [ ] Look at the slopes around the two settlements. Expected: they look natural, with no straight edge.
- [ ] Follow one road from a village to the next settlement. Expected: you can walk all of it without a jump of 2 blocks. Write down where the sides of a cut or a fill look too steep. The slope beside a road is only 3 blocks wide.
- [ ] Look at one bridge. Expected: oak planks, fences at the two sides and log pillars. A boat can go below it only if the bridge is high.
- [ ] Find a settlement in a desert and one in snow. Expected: the street, the plants and the road fit the land.
- [ ] Use `/civ world here`. Expected: the cell, the land type and the nearest settlement.
- [ ] Fly fast to a new area. Expected: no long pause. One new area of 1536 blocks needs approximately 1 second for its plan.

## Building staff (plan 4, task 5)

Commit: see `git log` for `feat(citizen): building staff`.

- [ ] Crown a village with a town hall. Set the `Staff` target to 2 or more in the Citizens tab. Watch the town hall during the day (work hours). Expected: the staff walk inside the town hall and move to a different spot every 10 to 30 seconds.
- [ ] Wait until night. Expected: the town hall is empty and the staff go to their beds.
- [ ] Open the Build tab, Your buildings. Expected: each building that uses staff shows `Staff X / Y`, and the tooltip of the Upgrade button shows `Needs N staff`.
- [ ] Set the `Staff` target to 0 while a warehouse holds goods. Expected: the stored goods stay in the stockpile, and a train that arrives unloads no new cargo there.

## Territory map, kingdom names and screens (plan 5, task 5)

Commit: see `git log` for `feat(ui): territory map, kingdom names and settlement selection`.

- [ ] Walk across a kingdom border from wilderness and stay for 2 seconds. Expected: one title shows the kingdom name and does not repeat. Cross quickly back and forth. Expected: no flicker title appears.
- [ ] Open the Royal Screen on the Realm tab and zoom out to `64` and `128`. Expected: territory colours show at 45 percent opacity with borders, settlement names, kingdom names and resource icons; unknown areas do not show.
- [ ] In the Realm tab of a kingdom with 2 or more settlements, switch settlements with `<` / `>`. Expected: the screen shows the chosen settlement and keeps that choice until the screen closes.
- [ ] Open the Diplomacy tab. Change the kingdom name, colour and banner, then pay a fine to a kingdom where reputation is below 0. Expected: the map and header show the new name and colour, and reputation returns to 0.
## Kingdoms, territory and commands in a new world (plan 5, task 6)

Use a new world with the default seed. Spec success criteria 1 to 5.

- [ ] Criterion 1: start in faction territory. Expected: a title shows the kingdom name when you enter its border.
- [ ] Criterion 2: walk the capital on flat ground. Expected: the citizens work, and the ground under the settlement is flat.
- [ ] Criterion 3: hurt a citizen. Expected: a warning appears, then the citizens become hostile, and they recover after you stop.
- [ ] Criterion 4: earn the crown and rule all settlements of the kingdom. Expected: `/civ kingdom info <id>` shows you as the ruler, and `/civ kingdom list` shows `player`.
- [ ] Criterion 5: open the map. Expected: the borders of other kingdoms show with their names.
- [ ] Commands (debug permission): `/civ kingdom list`, `/civ kingdom info <id>`, `/civ kingdom crown`, `/civ district here`, `/civ reputation get <kingdom> <player>`, `/civ reputation set <kingdom> <player> <value>`. Expected: each command prints its result and does not crash.

- [ ] Before being crowned, hurt a villager in a kingdom and press the royal key. Expected: the screen shows the kingdom name, your standing and a `Pay fine` button with the crown cost.

## Plan 7 Task 1: flag crafting (manual)

- [ ] Craft a flag as a king with 16 of each slot (iron, bread, iron / bread, gold, bread / log, log, log). Expected: the result is a Settlement Flag, and the grid is empty after the craft.
- [ ] Shift-click the flag with 32 of each slot. Expected: two flags, and the grid is empty.
- [ ] Craft as a player with no kingdom. Expected: 64 of each slot is needed.

## Plan 7 Task 2: planting a flag (manual)

Get a flag with `/civ flag give`. The flag block is a white cube until the author makes the art.

- [ ] Plant a flag less than 400 blocks from a settlement. Expected: refused with the reason, and the flag stays in your hand.
- [ ] Plant a flag 400 blocks or more away on flat ground. Expected: the block appears, the text shows the name of the settlement, and 5 settlers appear at the flag in approximately 5 seconds.
- [ ] Try a cliff, a lake and the Nether. Expected: each refusal shows its reason.
- [ ] Break the flag block. Expected: it returns in 5 seconds or less.
- [ ] Plant a flag and wait near it. Expected: in approximately 10 seconds, the settlers start to lay a short dirt street at the flag. Then they build a town hall next to the street, and the settlement orders houses and fields. The flag block stays.
- [ ] Load a world that has a flag settlement with no town hall and stand near its flag. Expected: the settlers start to work in the same way.
- [ ] Make a path that touches the flag before the settlers start. Expected: they build the town hall next to your path if there is room.

## War engine step 2a: the battle on the client (manual)

This test decides if 240 soldiers are possible. Use the computer that you play on. Set the view distance to 12, switch VSync off and set the maximum frame rate to unlimited. If you do not, the frame time shows the limit and not the work.

- [ ] Stand in an open field and look at the ground in front of you for 10 seconds. Run `/civ debug battle 240`. Expected: two sides of 120 soldiers walk together and fight. Look at the soldiers: the villager face, the iron armour, the bows and the raised shields must look correct.
- [ ] Watch the battle for 10 minutes. Then run `/civ debug battle stop`. Expected: all soldiers go away, and `logs/frame-bench.txt` in the game folder has a new entry. The p95 during the battle must be below 16.7 ms, and at most 5 ms above the p95 before the battle.
- [ ] Do the same near a town with `/civ debug battle 240 town`. Expected: the battle starts at the centre of the nearest settlement, and no soldier starts inside a block.
- [ ] Do the field test again with two players. Expected: each player gets an entry in the file on their own computer.

## War engine step 3: drive the test craft (manual)

The craft are boxes. Right click one to drive it. W and S change the power, A and D turn, the jump key brakes and the sneak key leaves. The aircraft follows the mouse, and it needs one second of sneak in the air.

- [ ] On a flat field, run `/civ debug craft aircraft`. Hold W until the power is 100%, look a little up and take off. Fly a circle and land. Look a little down with 0% power near flat ground, and the mod makes the landing soft. Expected: you take off, fly and land in less than 5 attempts.
- [ ] Fly at a mountain. Expected: the aircraft stops at it and does not go through.
- [ ] Fly fast in one direction for 2 minutes. Expected: the aircraft becomes slower or turns in a circle with "Waiting for the world" if land is missing. It never flies into empty space.
- [ ] Run `/civ debug craft tank` and drive through a town. Expected: smooth movement, one block steps are possible, and walls stop the tank. The turret follows the mouse.
- [ ] At deep water, look along the water and run `/civ debug craft ship 64`. Turn at a dock. Expected: no jump, and the ship stops in shallow water.
- [ ] A second player right clicks the ship while the first player steers. Expected: the second player walks on the deck and does not fall when the ship turns.
- [ ] A second player looks at each craft with a delay of 100 ms. Expected: smooth movement for both players.
- [ ] Disconnect in the air and join again. Expected: you stand on safe ground.

## War engine step 5b: the research screen (manual)

You must rule a kingdom. The library has the levels 1 to 5.

- [ ] Build a library at a street and upgrade it to level 5. Expected: the entrance stays at the street, and the library grows backwards and to the sides.
- [ ] Look at a topic that needs a higher library. Expected: the card shows the library and its level, up to level 5.
- [ ] Open the royal screen and select the research section. Look at it at the GUI scales 2, 3 and 4. Expected: no icon or text goes out of its box, and you can scroll to all five eras.
- [ ] Click an icon. Expected: a card shows the name, the cost, the time and each missing requirement.
- [ ] Look at the card of an open, a locked, an active and a complete topic. Expected: an icon and a coloured bar with the state are at the top, and each cost, unlock and missing requirement has its own icon.
- [ ] Select a topic that costs more than the capital has. Expected: the cost is red, a small bar below it shows how much the capital has, and the tooltip shows the two numbers.
- [ ] Start a topic, add a second one to the queue, and cancel the first. Expected: the bar shows the time that is left, and the second topic starts.
- [ ] Scroll down and wait 10 seconds. Expected: the scroll position does not change when the data changes.
- [ ] Do the same with a player who is not a ruler. Expected: this player cannot start or cancel a topic.
- [ ] With an ally who has a topic that you research, look at the card. Expected: it shows the help of the ally.

## War engine step 7: near battles (manual)

Use the creative mode in a world with two or more kingdoms. Stand on open ground.

- [ ] Do `/civ army skirmish civilizations:swordsman civilizations:swordsman 12`. Expected: two groups of 12 soldiers appear, walk to each other and fight until one side is beaten.
- [ ] Do the same with `civilizations:swordsman civilizations:archer 24`. Expected: swordsmen raise the shield when an archer is ready to shoot, but they continue to walk to the archers.
- [ ] Fly more than 100 blocks away and look back. Expected: you see the soldiers as simple figures up to approximately 160 blocks, and the change of the figure at 96 blocks does not disturb you.
- [ ] Fly 500 blocks away, wait 10 seconds and come back. Expected: the battle continued. No soldier has more health than before.
- [ ] Do a skirmish with 120. Expected: the game stays smooth.

## War engine step 5c: guns, gun table and gunsmith (manual)

Use the creative mode to get the items. The table work needs a kingdom with the topic Musketeers.

- [ ] Hold the musket, the pistol and the blunderbuss in first and third person. Expected: the models look correct, and the bullet starts at the end of the barrel of each gun.
- [ ] Put a gun table down and assemble each gun. Expected: the screen shows the parts that you need, and the gun comes out.
- [ ] Attach and take off a bayonet, a ring sight, a long barrel and a heavy stock. Expected: the part shows on the gun, and the numbers change. Change the name and the colour also.
- [ ] Fire a gun with each of the eight enchantments. Expected: you can see what each one does. Look at the line of a Ricochet bullet after it hits a wall.
- [ ] In a settlement with powder, open the resources screen and click "Take 64". Expected: you get gunpowder, and the number becomes smaller.
- [ ] Look at the citizens page at the GUI scales 2, 3 and 4. Expected: the gunsmith has a box beside the traders, and all text fits.
- [ ] Talk to a gunsmith. Buy a gun, repair a worn gun and order a gun. Expected: the order paper is an offer with a red cross until the gun is ready. This needs the structure of the shop.

## War engine step 13: the portal guard (manual)

You need two players. Player A rules a kingdom with the topic Portal messengers and a portal guard (13 × 27 × 13). Player B is not an ally.

- [ ] Player B lights an obsidian frame near the guard. Expected: no portal appears, and a message names the town. Player A can light the same frame.
- [ ] Player B builds a portal in the Nether at the place of the capital and goes through it. Expected: player B arrives more than 128 blocks from the guard, on safe ground, and gets a message.
- [ ] Player A uses the same portal. Expected: player A arrives at the usual portal.
- [ ] Demolish the guard and do the first step again. Expected: player B can light the portal.

## War engine step 13: the Nether road (manual)

You need a kingdom with two towns, 1,000 or more blocks apart, builders in both, and the topics "Portal messengers" and "Portal armies". Type `/civ playtest npc_portals building`. Build a portal building in each town.

- [ ] Wait some days. Go to the Nether at the place of the capital, divided by 8. Expected: a closed tunnel starts there and has one corner on the way to the other town. No lava comes in.
- [ ] Look at the corner and at both ends. Expected: the parts fit together, and a portal is at each end.
- [ ] Go through a portal in the town. Expected: you arrive in the end of the road. If not, write down where you arrive.
- [ ] Order an army to march from one town to the other, and wait in the road. Expected: the soldiers walk through the tunnel in two rows and arrive much earlier than on land.
- [ ] Put a wall of blocks across the tunnel. Expected: the army waits. After one day the builders repair the road and the army continues.
- [ ] Hit a soldier of a different kingdom in the road. Expected: this soldier hits back.
- [ ] Kill a messenger in the road. Expected: the message is on the ground.
- [ ] Type `/civ playtest npc_portals ruined`. Expected: the road is not used any more. Repair a ruined portal near each town. Expected: a new road starts.

## War engine step 11: siege food, fuel and deposits (manual)

- [ ] Besiege a town that is far from your home town. Expected: the army gets food each day, and the food of the home town decreases.
- [ ] Put an enemy army on the straight line between the two. Expected: the food stops, and you get a message.
- [ ] Put lava buckets and ore into the store of a town with a refinery. Wait one day. Expected: the town makes metal, and it uses a bucket before wood.
- [ ] Open the realm map in the medieval era. Expected: no coal and no oil. In the industrial era, coal shows on explored land. In the machine era, oil also shows.

## Siege craft, gates and ships (manual)

Research the topics Siege workshop and Cogs and galleys first. Both need a library of level 2.

- [ ] Build a siege workshop. Run `/civ army build civilizations:ram`, and the same with `civilizations:catapult` and `civilizations:supply_wagon`. Expected: each craft appears at the workshop some days later, with its model and its crew.
- [ ] Right-click your ram and drive it. Expected: it turns and moves smoothly, and the wheels turn. The sneak key leaves it.
- [ ] In a war, let an army with a ram attack a closed enemy gate. Expected: the ram hits the gate until it breaks.
- [ ] Let a catapult shoot at an enemy town. Expected: a stone flies in an arc, and the building gets damage. It does not shoot when your soldiers are near the target.
- [ ] March an army with a supply wagon. Expected: the wagon follows, and the army becomes hungry later.
- [ ] Craft a gate with 6 logs and 3 iron ingots. Make a frame with an opening of 5 × 4 and place the gate in it. Expected: the gate fills the opening. It opens when you come near, and closes behind you.
- [ ] Let a player of an enemy kingdom stand near that gate. Expected: it stays closed. The enemy can break it slowly.
- [ ] Aim a dock at the coast, with the front to the sea. Expected: the preview accepts water that is 3 blocks deep and refuses shallow water. The builders finish the dock, and you can walk from the street onto it.
- [ ] Run `/civ army build civilizations:cog`. Expected: the ship appears in the water in front of the dock.
- [ ] Stand on an island and run `/civ army march <army>`. Expected: the army walks to the coast, goes away onto the ship, sails, lands and walks to you.
- [ ] Do this without a ship. Expected: a message tells you that the kingdom has no ship near the army.
- [ ] Save and load the world while the army is at sea. Expected: the voyage continues.
- [ ] Look at a cog and a galley in the water. Expected: each has its model and not boxes. The bottom of the hull is approximately 1.5 blocks under water, and the crew stands on the deck.
- [ ] Build a stone wall in the sea across the route of a ship, and stay near it. Expected: the ship stops, and then sails around the wall. Close a strait fully. Expected: the ship waits, `/civ army list` shows why, and the ship continues when you open the wall.
- [ ] As a ruler, run `/civ army role general <player>`, and then `captain <player> <army>`, `member` and `none`. Expected: a general commands all armies, and a captain commands one. A player who is not the ruler is refused.
- [ ] In peace, run `/civ army reserve <craft>`. Expected: the crew leaves, and the upkeep is one fifth. `/civ army wake <craft>` ends it, and the craft is ready one day later. In a war, the reserve is refused.
- [ ] Send an army with a supply wagon to a town with a Nether road. Expected: the wagon disappears at the portal and appears again at the other end. An army with a ram takes the land.
- [ ] Stand near a railway in construction. Expected: a block appears when the builder hits its place, not 15 seconds later.

## War engine steps 8, 9 and 12: army life, news, sleep and peace (manual)

Rule a kingdom first. The kingdom needs an army camp for the recruits. Levels 1 and 2 use the structures of the author.

- [ ] Stay near the capital of an NPC king for 6 days, without a crown there. Expected: the citizens build a library and then an army camp (27 × 27). The buildings do not touch the town wall, and their entrances are at a street.
- [ ] Look at the ground around the new army camp. Expected: no hole, no floating block and no part of a hill in the camp.
- [ ] Go back to that capital 14 days later. Expected: the king has soldiers.
- [ ] Stay near that capital until the king has 20 soldiers. Expected: if the king is not a trader, the citizens upgrade the army camp to level 2, and the king then trains up to 40 soldiers.
- [ ] Stay near that capital for a longer time. Expected: the citizens upgrade the library, build a stable, and the king has knights.
- [ ] Let knights fight a group of spearmen with archers behind them. Expected: the knights ride to the archers first.
- [ ] Run `/civ army skirmish civilizations:knight civilizations:swordsman 6` on open ground. Expected: the knights sit on horses with saddles, ride faster than the swordsmen, and hit from the saddle. A knight whose horse dies continues on foot. A horse whose knight dies goes away.
- [ ] Do the same in a forest and on a hill. Expected: no horse stands still against a tree for a long time.
- [ ] Run `/civ army recruit civilizations:swordsman 5` in your settlement. Expected: a message shows the days of the training. After these days, you have a squad.
- [ ] Stand 200 blocks from your army and run `/civ army march <army>`. Expected: the army walks to you around water. `/civ army stop <army>` stops it.
- [ ] Run `/civ army strategy <army> hold_the_line`, and then a strategy without its topic. Expected: the first is selected, and the second is refused.
- [ ] Run `/civ army chest share 30`, and wait for one day. Expected: the war chest gets a part of the taxes, and the soldiers get their pay.
- [ ] Start a battle far from you. Expected: the news arrives some minutes later, and the message shows how old it is.
- [ ] Try to sleep when you know that your settlement is attacked. Expected: the bed refuses. After one minute near the bed, you are rested.
- [ ] Do not sleep for 4 days in survival. Expected: you are slow and heal at half speed, and the edges of the screen are dark. The edges become darker each day. After 6 days you lose health, but never below 3 hearts.
- [ ] Build a small house and run `/civ structure export <from> <to> my_house/level_1`. Expected: the file is in `<world>/generated/civilizations/structure/`, and a structure block can load it.
- [ ] In a war, put an army at the town hall of the enemy with no defender near. Run `/civ peace`. Expected: the clock counts to 20 minutes. Then the settlement is yours.
- [ ] Run `/civ peace <kingdom> white`, `/civ peace <kingdom> demand crowns 200` and `/civ peace <kingdom> demand land <village>`. Expected: a demand above your war score is refused.
- [ ] In a war, march your army to an enemy army. Expected: the battle starts without a command when they are near.
- [ ] Win a battle with three times as many soldiers. Expected: broken enemies surrender, and they go home after the peace.
- [ ] Run `/civ peace <kingdom> demand weapon_limit`. Expected: after the peace, that kingdom recruits no soldiers for 30 days.
- [ ] When an NPC king demands goods, run `/civ peace <kingdom> pay` one time and `/civ peace <kingdom> defy` a different time. Expected: the first removes the goods and brings peace. The second brings a raid. This needs an NPC king with an army, thus an army camp in an NPC town.
- [ ] Put 10 or more soldiers approximately 70 blocks outside an enemy town, and wait. Expected: a message shows that the siege started. After 4 to 10 days, the town surrenders.
- [ ] Capture a town with a factory. Expected: it makes 25 percent for 5 days.
- [ ] Start a battle at your own far settlement, and stay near a road to the capital. Expected: a citizen walks past with the news.
- [ ] Kill that messenger. Expected: a "Message" item falls. Use it to read it. Use it again in a settlement of its kingdom: the news arrives.
- [ ] Open the realm screen for a settlement that is attacked, from far away. Expected: the chat shows "No news from", and the numbers do not change. Go to the settlement: the numbers are correct again.
- [ ] Run `/civ army recruit civilizations:militia 5`, and the same with `civilizations:scout` and `civilizations:spearman`. Expected: the spearman needs the topic Spearmen. Each unit has its own weapon.
- [ ] Look at an enemy squad from less than 64 blocks. Expected: its unit, approximate size and morale show. Bring an own scout near: the size is exact. Press `K`: the statistics disappear.
- [ ] Give an army no strategy, start a battle and leave the server while a different player stays. Expected: the army selects a strategy and does not retreat.
- [ ] Wear full diamond armour and fight 8 soldiers. Then run `/civ playtest player_combat counter` and fight again. Expected: with `counter`, axes stop your shield, hits make you slow, and all archers shoot at you. With `hero`, only normal hits occur.

## Plan 7 Task 7: the eight success criteria (manual, in one new single-player world)

Not run yet. The Minecraft side of several criteria is open in `docs/to-be-done.md`, so a failed step there is expected until that work is done.

- [ ] 1. Start inside the territory of a faction and see its name. Expected: the name shows on the map or the HUD.
- [ ] 2. Walk through a capital on flat ground, on connected streets, with citizens at work. Expected: the streets connect and the citizens work.
- [ ] 3. Hurt a citizen. Expected: a warning, then hostility from the faction, then recovery after the hostility ends.
- [ ] 4. Earn the crown and rule all settlements of the faction. Expected: every settlement of the faction is under your rule.
- [ ] 5. Open the map. Expected: the borders of other kingdoms show.
- [ ] 6. Claim resource land, collect ore, move it home, refine it into metal. Expected: the metal appears in the home settlement.
- [ ] 8. Plant a flag and start a new settlement. Expected: the flag preview shows, the settlers walk to the spot, and a new settlement starts there. Known gap: the settler walk is not built yet (see `docs/to-be-done.md`, Plan 7 Task 2).

## Borders (2026-12-31), in a new world

- [ ] Open the realm map near the start. Expected: each kingdom is one piece, or each piece has a town. No patch of a far kingdom is in it.
- [ ] Look at a forest inside a kingdom. Expected: it has the colour of this kingdom. Wood still needs an outpost.
- [ ] Hold a flag and walk toward another kingdom. Expected: the text shows how many chunks the flag takes, and from whom.
- [ ] Plant the flag there. Expected: the border moves in some seconds, and the map does not become empty. A message tells who is angry.
- [ ] Capture a town. Expected: its land and its forests change colour.
- [ ] Wait until a computer king plants a flag. Expected: it is on good ground and not in the sea.

## Multiplayer rules and wired features (2026-12-26)

### Votes in multi-member kingdoms
- Create a kingdom with two players. Run `/civ war declare <otherKingdomId>`. Confirm a vote opens and war does not start yet.
- Run `/civ vote list`, `/civ vote yes <id>` and `/civ vote no <id>`. Confirm war starts only when the vote passes.
- Repeat with a one-player kingdom. Confirm war starts at once without a vote.

### Server rights checks
- Give a second member a role without BUILD, TAXES, RESEARCH, TRAINS, RECRUIT, DIPLOMACY or SUPPLIES.
- Try each action through commands and realm requests. Confirm the server refuses each one, changes nothing, and explains which right is missing.

### Wrecks, telegraph poles, submarines and rail repair
- Create a craft wreck in a loaded chunk. Confirm an iron block and smoke appear, and the block disappears when the wreck is removed.
- Connect two settlements that have telegraph offices. Confirm poles appear in loaded chunks and distant unloaded chunks stay unloaded.
- Place a crewed submarine in water and let it submerge. Confirm the craft body sits lower in the world than at the surface.
- Block a rail edge in a loaded chunk. Wait 10 seconds and confirm the edge becomes active again, while blocked edges in unloaded chunks stay untouched.

### Squad senses and soldier brain switch
- Run `/civ playtest set soldier_brain networks` and watch a squad with enemies in sight. Confirm it reacts to visible enemies only.
- Run `/civ playtest set soldier_brain rules` and confirm the default rules behaviour returns.
- Stand on open, flat land. Run `/civ army skirmish civilizations:swordsman civilizations:swordsman 10 brains 1 0`. Expected: your army (north side) uses the trained brain of level 1, the other army (south side) uses the rules, and the message shows the two numbers. Do the same with `civilizations:archer`. Write down each action that looks wrong.
- Run the same command with `brains 2 0`, `brains 3 0` and `brains 4 0`, and then with `brains 2 1`, `brains 3 2` and `brains 4 3`. Expected: a higher level looks more intelligent. Look for swordsmen that stand with their shields up and do not attack.
- Run `/civ army skirmish civilizations:archer civilizations:swordsman 10 brains 1 0`. Expected: the archers usually lose, because shields stop arrows.

### Fabric for leather armour
- Try to recruit a unit that wears leather armour with no fabric in the stockpile. Confirm recruitment is refused.
- Add 1 fabric per leather armour piece and confirm recruitment succeeds and consumes fabric instead of leather.
- Confirm militia can still be recruited with 0 fabric.

## War balance, texts, and load checks (Tasks 14 to 19)

### Cut-off town commands (Task 14)
- Besiege or cut off a settlement and walk out of direct range. Run `/civ village <id>`, `/civ growth status`, `/civ build list`, and `/civ citizen list`.
- Confirm each command prints the saved report and its age in minutes (`no news from ...`) rather than live numbers. Return to the town and confirm live numbers appear again.

### War difficulty (Task 15)
- Run `/civ war difficulty` to view the current setting, then `/civ war difficulty easy`, `normal`, and `hard`.
- Confirm `easy` makes NPC kings stay peaceful longer and lowers war chance compared with `hard`.

### Growth fear (Task 16)
- Give one kingdom 4 settlements next to a small 1-settlement NPC kingdom and advance several days.
- Confirm the small neighbour loses relation toward the large kingdom and gains relation toward other threatened neighbours.

### Localized command and item texts (Task 17)
- Run `/civ rail train list`, `/civ rail train buy`, `/civ rail edges`, `/civ war weapon`, and `/civ vote list` with wrong and valid arguments.
- Check the Build and Resources views for `library` and `fabric`. Confirm every message shows clean English without raw `civilizations.*` keys.

### Weapon tuning and broken block reputation (Task 18)
- Run `/civ war weapon submachine_gun damage 1`, shoot a target, and confirm lost health drops to 1. Run `/civ war weapon submachine_gun reset` to restore the data value.
- In survival mode, break blocks of a neutral NPC settlement building by hand and break its glass with a gun shot. Confirm reputation drops by 1 per block up to 5 per settlement and day.
- Repeat in your own settlement, during war with that kingdom, and on natural ground outside buildings. Confirm reputation stays at 0.

### Multiplayer load benchmark (Task 19)
- Run `.\gradlew.bat runWorldgenCheck -PworldgenCheckFilter=manyPlayers --no-daemon`.
- Read `docs/multiplayer-load-report.md` and check all metrics that exceed the limits (`mod tick p95`, `mod tick max`, and peace initial sync bandwidth).

## Models of craft, soldiers and shots (Plan 23, manual)

- [ ] Drive a tank. Expected: the wheels and tracks move with the speed, the turret follows your look, and the barrel kicks back at each shot.
- [ ] Fly a fighter and a helicopter. Expected: the propeller and the rotors turn. The landing gear is out on the ground.
- [ ] Sail a destroyer and a gunboat. Expected: the driver stands at the helm, not inside the deckhouse. The hull sits correctly in the water.
- [ ] Look at soldiers of all five eras from two kingdoms. Expected: each era has its own clothes, and each kingdom has its own colour. Armour shows only on medieval soldiers.
- [ ] Go far away from the same soldiers. Expected: the simple far soldiers have the colour of the kingdom.
- [ ] Fire a cannon, a torpedo and a guided missile, and drop a bomb. Expected: each shot has its own model and points in the direction of flight.
- [ ] Send a transport plane with cargo to a settlement. Expected: a parcel falls slowly below a parachute.
- [ ] Hold the assault rifle, the horn and the fabric. Expected: each one has a 3D model in the hand and in the inventory.

## Ships, trenches and telegraph poles (Plan 23, manual)

- [ ] Look at a battle of two warships. Expected: the ships stay in the reach of their guns, shells do damage, and one ship loses.
- [ ] Fire a cannon and a tank gun at a tank. Expected: each hit does clear damage. Tell the agent if the damage is too high.
- [ ] Stand on the step of a trench. Expected: you see over the low sandbags. The high sandbags cover you.
- [ ] Look at a telegraph line for one minute. Expected: the poles do not become higher, and their arms are across the line. A cut line has no insulators on its poles.
- [ ] Put a trench corner next to a straight trench. Expected: both floors have the same height, and you can walk from one to the other.

## Laboratory, balloon, turrets and guns (2026-12-26, manual)

- [ ] Build the laboratory and upgrade it to levels 2 and 3. Expected: both levels look correct, and the topic `electronics` is available after level 2.
- [ ] Build a balloon site, make a balloon in the arsenal, and start a war. Expected: the balloon goes up to 48 blocks and stays there. A rope connects it to the winch.
- [ ] Run `/weather thunder` during the war. Expected: the balloon comes down. It goes up again after the storm.
- [ ] Hit the balloon until its body has less than 40 percent health. Expected: it comes down.
- [ ] Board the balloon in peace. Expected: Jump goes up, Sprint goes down, and the balloon does not move to the side.
- [ ] Put enemy soldiers 100 blocks from your howitzer, with your balloon in the air near the howitzer. Expected: the howitzer fires at them, also when none of your soldiers is near them.
- [ ] Look at a tank and a coast gun of an NPC kingdom in a battle. Expected: the turret turns to the target before the shot, the body does not turn, and the turret goes back to the front after 10 seconds.
- [ ] Hold each gun in first and third person. Expected: the models look correct, and the bullet starts at the end of the barrel.
- [ ] Look at a train in a station of each level. Expected: the train does not go through the edge of the platform or through a train on the next track.

## Sniper rifle and new gun models (2026-12-27, manual)

- [ ] Hold the sniper rifle and aim. Expected: the gun comes up, and then you see a round view with a thin cross. The gun and the usual crosshair do not show. The zoom is 5 times.
- [ ] Move the mouse in the scope. Expected: the view turns slowly and is easy to control.
- [ ] Fire in the scope at a target 60 blocks away. Expected: the bullet hits near the centre of the cross.
- [ ] End the scope view in each of these ways: stop the aim, change the slot, open the inventory, change to third person, die. Expected: the usual view comes back immediately each time.
- [ ] Look through the scope at the GUI scales 2 and 4, and in a narrow window. Expected: the view stays round, and the area at its sides is black.
- [ ] Aim with each of the other guns. Expected: the front sight is at the centre of the screen. Do this again with a ring sight. Expected: the centre of the ring is at the centre of the screen.
- [ ] Fire each gun from the hip and with the aim. Expected: the bullet and the smoke start at the end of the barrel.
- [ ] Set the main hand to left and aim. Expected: the sights come to the centre of the screen.
- [ ] Look at each gun in the inventory, on the ground, and in the hand of a soldier. Expected: the gun has a good size and the hand is at the grip.
- [ ] Attach each part to each gun that accepts it. Expected: the part touches the gun and does not float.
- [ ] Look at an NPC sniper. Expected: it holds the sniper rifle.

## Vehicle overhaul, part 1: aim, trains and tabs (2026-12-27, manual)

Use `/civ debug everything` and then `/civ army build civilizations:<unit>`.

- [ ] Fire the missiles of the jet and of the helicopter. Expected: they fly away fast and do not explode near you.
- [ ] Fire the gun of the fighter. Expected: the bullets come from the wings, not from the propeller.
- [ ] Look quickly to the side in the battle tank. Expected: the turret follows slowly, and the shot goes where the barrel points.
- [ ] Look up and down in the catapult, the howitzer, the mortar and the bunker gun. Expected: a circle on the ground shows the place of impact, and the shot hits there. Up is farther. The catapult reaches 120 blocks.
- [ ] Fly the bomber. Expected: the circle moves over the ground, and the bombs hit it.
- [ ] Fire each gun. Expected: a bar at the right side shows the reload time and the number of shots.
- [ ] Sit in the coast gun, the anti-aircraft gun, the bunker gun and the missile launcher. Expected: you see clearly above the barrel. The right button zooms.
- [ ] Drive a tank with a machine gun. Expected: the right button fires the machine gun and does not zoom.
- [ ] Build the armoured train away from a railway. Expected: a message says that it needs rails.
- [ ] Build it next to a railway and drive it. Expected: it follows the curves, stops at the end, and does not turn on the spot. A and D select the line at a switch.
- [ ] Look at the train from the outside. Expected: you can see through the windows, and the driver is in the cab.
- [ ] Move the list of tabs in the royal screen down and click a tab. Expected: the list stays where it is. Go back to a page. Expected: the page is at its old position.

## Vehicle overhaul, part 2: movement (2026-12-27, manual)

Use `/civ debug everything` and then `/civ army build civilizations:<unit>`.

- [ ] Drive the battle tank. Expected: it needs 4 seconds to full speed and 2 seconds to stop, the body leans, and it follows a slope. Fire. Expected: the body moves back a little.
- [ ] Drive the armoured car. Expected: 8 blocks each second.
- [ ] Leave a fighter in the air with G. Expected: it glides, the nose goes down, and it explodes at the ground.
- [ ] Leave a helicopter in the air. Expected: it falls faster and faster, turns, and explodes.
- [ ] Leave a fighter that stands on the ground. Expected: it stays and does not explode.
- [ ] Hold S in a fighter that stands on the ground. Expected: it goes back slowly.
- [ ] Fly the helicopter. Expected: Space goes up, Shift goes down, W and S go ahead and back, A and D turn, the mouse tilts it. It hovers when you do nothing. Only G leaves it.
- [ ] Fire the gun and the missiles of the helicopter with the two mouse buttons. Expected: they go to the middle of the view.
- [ ] Walk into a tank, a truck and a parked aircraft. Expected: you do not go through them. Jump on the roof. Expected: you stand on it.
- [ ] Walk on the deck of a carrier while a second player moves it. Expected: you move and turn with the ship and do not shake.
- [ ] Get out of a ship. Expected: you stand on the deck.
- [ ] Drive a tank into a car. Expected: they push each other apart, and the car moves more.
- [ ] Outside a settlement, drive the battle tank through a fence, glass and plants. Expected: they break. Do this with the armoured car. Expected: they do not break. Drive the tank against stone. Expected: it does not break.

## Vehicle overhaul, part 3: sound and effects (2026-12-27, manual)

Use `/civ debug everything` and then `/civ army build civilizations:<unit>`. The volume control is "Blocks".

- [ ] Drive the battle tank, the armoured car and the armoured train. Expected: each has its own engine sound. The pitch goes up with the speed. No click or gap occurs when the sound repeats.
- [ ] Get out of the tank. Expected: the engine becomes quiet and stops.
- [ ] Turn the turret of the tank. Expected: you hear the motor of the turret.
- [ ] Fire the gun of the tank, the coast gun, the anti-aircraft gun, a machine gun, the catapult and a missile. Expected: each has a different sound. A flash and smoke show at the end of the barrel. The catapult has no flash.
- [ ] Wait until the gun is ready. Expected: a short metal sound plays when the bar is full.
- [ ] Fly the jet fighter and look at it from the outside. Expected: a flame with a white and blue core and an orange edge comes out of each of the two exhausts. It becomes longer and brighter with the throttle and the speed.
- [ ] Hold Shift in the jet. Expected: the flame is much longer, has rings, and you hear the booster.
- [ ] Do the same in the jet bomber. Expected: four exhausts.
- [ ] Look at a flying missile. Expected: a flame is at its back, and you hear it when it is near.
- [ ] Drop a bomb and stand near its place of impact. Expected: you hear it fall, and then the explosion.
- [ ] Look at an explosion from 20 blocks and from 200 blocks. Expected: the far sound is different and quieter.
- [ ] Fly the helicopter and hover. Expected: the rotor sounds in the air and stops after you leave it on the ground.

## Vehicle overhaul, part 4: block damage and repair (2026-12-27, manual)

Use `/civ debug everything` and then `/civ army build civilizations:<unit>`.

- [ ] Fire the battle tank at a hill, a tree and a house outside a town, in peace. Expected: the blocks near the impact break. Stone needs more than one shot.
- [ ] Fire at a house and at the wall of your own town. Expected: the house loses blocks fast, and the wall needs more shots. A chest, a bed and the flag stay.
- [ ] Drop a bomb, and fire the coast gun, the howitzer and a missile at a building. Expected: each makes a hole. The game does not stop for a moment.
- [ ] Fire at a town of a different kingdom in peace. Expected: a message tells that your reputation decreased.
- [ ] Drive the battle tank through a fence in a town. Expected: the fence breaks.
- [ ] Open the royal screen, page "Realm". Expected: below the approval, a list "Damage" shows each damaged building with its price and percent, the most damaged one first.
- [ ] Select "Repair". Expected: the crowns and goods decrease, the button shows "At work", and the builders put the blocks back from the bottom. The building then goes out of the list.
- [ ] Make a building damaged when the town does not have the goods. Expected: the button is not active, and its tooltip shows what is missing.
- [ ] Damage two buildings and select "Repair all". Expected: the town starts all repairs that it can pay, and the title shows how many.
- [ ] Wait one day with a damaged building and no payment. Expected: it stays damaged.

## Vehicle overhaul part 5: seats (2026-12-27)

- [ ] Board a battle tank with one player. Expected: you sit in the driver seat and can steer and fire both the main gun and the machine gun.
- [ ] Press Ctrl+2 or B in a tank with an NPC crew. Expected: you swap into the gunner seat immediately, the NPC takes the driver seat, and the seat list appears on the left for 5 seconds (or while Ctrl is held).
- [ ] In a tank with a squad move order, switch from driver to gunner. Expected: the NPC driver continues driving toward the order target. Without an order, the tank stops.
- [ ] In a bomber in flight with an NPC crew and no mission, switch from driver to gunner. Expected: the NPC pilot circles level instead of crashing.
- [ ] Sit in a sailor, spotter or guard seat and hold right-click in first person. Expected: 8x binoculars scope view opens and mouse turn slows.
- [ ] Check closed vehicles (tanks, aircraft, submarines) from third person. Expected: riders in `inside` seats are hidden from outside. Check open vehicles (ships, cannons, balloon, truck). Expected: riders sit or stand at distinct seat positions.

### Two players (part 5: seats)

- [ ] Board a battle tank with two players. Expected: player 1 takes driver, player 2 takes gunner. Only player 1 can steer; player 2 aims and fires the main gun; player 1 fires the machine gun.
- [ ] Board with a third player as loader. Expected: reload time is 25 percent faster while the loader is present.
- [ ] Press Ctrl+1 as player 2 to request the driver seat. Expected: player 1 sees the request banner above the hotbar with a shrinking timer bar. Press Y to swap seats immediately; test again and press N to keep seats and notify player 2.
- [ ] Destroy a vehicle carrying two or more players. Expected: all players dismount safely without getting stuck inside the wreck.

## Vehicle overhaul part 6a: remote view and drone (2026-12-28)

- [ ] Run `/civ debug eye`. Expected: the camera moves 280 blocks away for 10 seconds, terrain and entities around the eye load, and the player body stays in place.
- [ ] Right-click a drone on the ground. Expected: remote view opens without sitting on the drone, the HUD shows cross, altitude, speed, distance, signal, battery, cartridges, and keys for 5 seconds.
- [ ] Move the mouse, and fly with WASD, Space, and Ctrl. Expected: the drone turns to the mouse, A and D move it to the side without a turn, and it descends with Ctrl.
- [ ] Land the drone and press the key for leaving (G). Expected: the view ends. In flight, a short press does nothing, and a hold of half a second ends the view.
- [ ] Fly the drone while you hold an item. Expected: a click does not hit, break or place anything at your body.
- [ ] Hold left-click to fire `drone_gun`. Expected: shots hit targets up to 60 blocks and use cartridges.
- [ ] Fly past 250 blocks. Expected: radio static noise and screen static increase; below 25 percent signal flashes red. Past 300 blocks, "Signal lost" fills the screen for 2 seconds and the drone falls and explodes.
- [ ] Press Shift in flight. Expected: the drone flies back above hills to its start place. Press Shift again to cancel.
- [ ] Hold right-click for 1 second. Expected: the hold bar fills and the drone detonates with power 2.
- [ ] Have a second player damage your body while you fly the drone. Expected: remote view ends immediately.

## Vehicle overhaul part 6b: guided missile (2026-12-28)

- [ ] Board a `guided_missile` launcher and left-click. Expected: remote view opens from the missile nose with path cross, wanted-direction marker (clamped within 30 degrees), fuel bar, speed, altitude, and ground distance ahead.
- [ ] Move the mouse and hold W/S. Expected: the missile turns smoothly (slower at high speed), speeds up toward 120 blocks/s with W, slows toward 50 blocks/s with S, and cannot stop.
- [ ] Right-click from the launcher instead of left-click. Expected: a target-following missile fires without opening remote view.
- [ ] Fire a missile from a `jet_fighter` or `helicopter`. Expected: no remote view opens.
- [ ] Fly a steered missile into a 1-block-thick wall at full speed. Expected: it detonates on the wall without tunnelling and breaks between 41 and 80 blocks.
- [ ] Let fuel run out mid-air. Expected: the missile arcs downward under gravity.
- [ ] Have another player damage your body during missile flight. Expected: remote view ends immediately while the missile continues flying on.
- [ ] Steer a `missile_destroyer` and click right. Expected: a missile flies to the target. The view does not zoom.
- [ ] Drive a battle tank with an NPC gunner near an enemy in a war, and do not fire. Expected: the NPC fires after 3 seconds. Fire yourself. Expected: the NPC stops and the barrel follows your view.

## Solid ships and missile view (2026-12-28)

Keep Lithium in the `mods` folder for these tests.

- [ ] Walk into a parked tank and into the side of a ship. Expected: you cannot go through them.
- [ ] Run `/civ debug vehicles` and walk on the deck of each ship into the bridge, a funnel and a turret. Expected: each stops you, and there is no invisible wall beside it.
- [ ] Jump on the roof of a cabin. Expected: you stand on the roof. When the ship moves, you move with it.
- [ ] Steer a cruiser and get out. Expected: you stand on the deck beside the bridge, not in it.
- [ ] Right-click the deck of a moving ship and walk into its bridge. Expected: you stop, or go along the wall.
- [ ] Land an aircraft on a carrier. Expected: its wheels touch the visible deck.
- [ ] Fire a steered missile and do not move the mouse. Expected: the view starts along the nose and does not shake.
- [ ] Move the mouse far to one side, and then back a little. Expected: the aim stops at its limit and comes back immediately.
- [ ] Let the missile hit. Expected: you look in the same direction as before the launch.

## Vehicle overhaul part 6c: carrier (2026-12-28)

Use `/civ debug everything` and then `/civ army build civilizations:<unit>`. You need an `aircraft_carrier` and at least three aircraft, for example two `fighter` and one `bomber`.

- [ ] Walk on the deck of a carrier. Expected: you do not fall through it, and you do not float above it.
- [ ] Make a new `aircraft_carrier` and a new `jet_carrier`. Expected: 5 fighters stand on the first, and 7 jet fighters and a helicopter on the second. They have their full size and stand in the painted places. No small aircraft are on the deck.
- [ ] Walk between the parked aircraft, board one, start and land again. Expected: each aircraft works as an aircraft on land. The island and the other aircraft are not in the way of the runway.
- [ ] Click on the deck at the side of the carrier, far from an aircraft. Expected: you board the ship.
- [ ] Steer the carrier. Expected: you stand on the bridge and see the full deck, and the parked aircraft move with the ship.
- [ ] Build a carrier at a dock. Expected: it lies in the water in front of the dock and does not touch the dock or another ship. It has no aircraft.
- [ ] Land aircraft on an empty aircraft carrier until six stand there. Expected: five stand on the deck and one is below the deck.
- [ ] Board an aircraft at the front of the deck and use full throttle. Expected: the display shows that the catapult is ready, and the aircraft gets its flight speed before the end of the deck.
- [ ] Land at the rear of the deck at low speed. Expected: the cable stops you in approximately 16 blocks.
- [ ] Land at the rear of the deck at full speed. Expected: the cable does not stop you, and you can fly on.
- [ ] Open the royal screen, section "Air". Expected: the bases are on the left, the aircraft in the middle, and a map on the right. No text goes out of its box with GUI scales 2, 3 and 4.
- [ ] Point at an order button that is not active. Expected: a tooltip tells the reason.
- [ ] Select an aircraft, click on the map, and select "Patrol". Expected: a red mark shows the target. The aircraft starts, flies above the target and comes back. Its state changes in the list.
- [ ] Move the map with the mouse. Expected: this does not set a target.
- [ ] Select "Strike" on a settlement of a kingdom without a war. Expected: a message refuses it. Do it on an enemy. Expected: the bomber drops its bombs there.
- [ ] Select "Return" during a mission. Expected: the aircraft comes back and lands.
- [ ] Select an aircraft that is below the deck, and then "Bring to deck". Expected: it comes up. If the deck is full, one other aircraft goes down.
- [ ] Destroy the carrier while its aircraft are in the air. Expected: they go to the nearest airfield of your kingdom.
- [ ] Lose all aircraft, airfields and carriers. Expected: the section "Air" goes away.
- [ ] Open a world of an older version with aircraft on a carrier. Expected: they stand on their places or are below the deck, not in one point.

- [ ] Stand on a large flat area and run `/civ debug vehicles`. Expected: all vehicles of the `/civ army build` list stand in one line in front of you, with their noses to you and the same space between them. Land vehicles, aircraft and ships are in three groups, each from short to long.

### Two players (part 6c: carrier)

- [ ] One player steers the carrier in a curve, and the other starts and lands. Expected: the aircraft gets the speed of the ship and does not slide on the deck.
- [ ] One player stands on the catapult while the other starts. Expected: the player is pushed away and does not stop the aircraft.
- [ ] One player walks on the deck while the other steers the ship. Expected: the player moves and turns with the ship and does not shake.

## Welcome message (2026-12-28)

- [ ] Create a new world. Expected: when the world is visible, a welcome message is in the centre of the screen. It gives the goal, the key of the royal screen, and the text "You start near a settlement".
- [ ] Look at the message with GUI scales 2, 3 and 4. Expected: all text and the two buttons are in the frame, and the frame is on the screen.
- [ ] Wait ten seconds and press the key that the message shows. Expected: the message closes and the reputation screen opens with the nearest settlement and your reputation. In a second new world, do the same with the button "Open royal screen".
- [ ] Close the message with Escape or "Close". Leave the world and open it again, then die and respawn. Expected: the message does not come again.
- [ ] Change the key of the royal screen in Options, Controls, and create a new world. Expected: the message shows the new key.
- [ ] Remove the key of the royal screen and create a new world. Expected: the message tells you to set a key, and the button "Open royal screen" works.
- [ ] Create a superflat world. Expected: the message says that there is no settlement near you.
- [ ] Open an old world in which you rule a kingdom. Expected: no message. Open an old world in which you have no kingdom. Expected: the message comes one time.
- [ ] Two players: join a server with a second new player. Expected: each player gets the message one time.

## Citizens in their beds (2026-12-28)

Some guards sleep in the day and work at night. This is correct.

- [ ] Run `/time set 13000` in a settlement and follow citizens into their houses. Expected: each citizen lies on the mattress with its head on the pillow. It does not slide to the side, hang over the edge or lie on the floor. Look at beds that point in different directions.
- [ ] Look at one sleeper for one minute and walk around it. Expected: it does not move, and its head does not turn to you.
- [ ] Look at a house with more than one bed. Expected: no two citizens lie in the same bed.
- [ ] Leave the world while citizens sleep and open it again. Expected: they lie correctly on their beds.
- [ ] While citizens sleep, fly away until the settlement unloads. Run `/time set 3000` and come back. Expected: the citizens stand and walk, and none of them slides around in a lying position.
- [ ] Wait for the morning. Expected: the citizens get up beside their beds, and you can use an empty bed in the next night without the message "This bed is occupied".

## Waystone in the town square (2026-12-29)

Put the files of Waystones, Balm and Shogi in `run/mods` for these tests.

- [ ] Create a new world and go to a village and to a capital. Expected: a waystone stands in the centre of each square, with its front to the entrance. The bell is two blocks behind it on its stone block.
- [ ] Activate the two waystones and travel between them. Expected: you arrive beside the waystone on free ground, not in a block.
- [ ] As a ruler of a town with no town hall, use the bell. Expected: deposit and withdraw work. Use the waystone. Expected: only the screen of Waystones opens.
- [ ] Use the bell of a settlement where you can be crowned. Expected: the crown offer opens.
- [ ] Activate a waystone, and then upgrade the square and the town hall while you watch. Expected: the waystone stays during all the work, and it is still active for you after it.
- [ ] Look at the squares of all five levels. Expected: the waystone and the bell look good below the roof. Tell the agent if the bell is in the way.
- [ ] Open an old world that you made without Waystones. Expected: some seconds after you come near a settlement, its square has a waystone.
- [ ] Remove the three files and open that world again. Expected: the bell goes back to the centre.

## Health of vehicles and bullets (2026-12-29)

- [ ] Look at a truck, a tank, a plane and a ship. Expected: a bar with the name and the health is above each one. It goes away one second after you look away.
- [ ] Shoot a truck with a rifle. Expected: a white marker, a sound, and the bar goes down with each bullet. The truck is destroyed after approximately 9 hits, and the marker is red.
- [ ] Shoot a battle tank from the front and from behind. Expected: each bullet does a little damage, and more from behind.
- [ ] Hold the machine gun on a vehicle. Expected: each bullet counts.
- [ ] Sit in a vehicle. Expected: its health is at the bottom left and does not cover the fuel, the throttle or the chat.
- [ ] Break the engine with shells. Expected: the text "Engine" is red.
- [ ] Shoot a vehicle of your own kingdom. Expected: no damage and no marker.
- [ ] Two players: one drives or flies fast, and the other shoots at the place where the vehicle is on the screen, with the usual lead for the flight of the bullet. Expected: the bullets hit. Do this also with a ping of 100 ms.

## Collisions of vehicles (2026-12-29)

- [ ] Drive a battle tank at full speed into a parked truck. Expected: the truck loses more than half of its health, and the tank loses a little. Push on. Expected: no more damage.
- [ ] Touch the truck slowly. Expected: no damage.
- [ ] Drive a truck at full speed into a parked truck. Expected: the two lose approximately the same.
- [ ] Fly a fighter into a hill and into a high wall. Expected: it explodes, and you are on the ground near the place.
- [ ] Land a fighter and a helicopter as usual, on land and on a carrier. Expected: no damage and no explosion. Tell the agent if a usual landing explodes.
- [ ] Dive a fighter into flat ground. Expected: it explodes.
- [ ] Roll a fighter slowly into a parked aircraft. Expected: it stops, and S moves it back.
- [ ] Fly a fighter into a tank. Expected: the fighter is destroyed, and the tank loses health.
- [ ] Start from a carrier and roll between its parked aircraft. Expected: the deck and the island do not damage the aircraft.
- [ ] Two players: drive two tanks into each other at full speed. Expected: the two lose health one time.

## Rail network, part 7: shared railways (2027-01-01)

Use a world with your kingdom and one computer kingdom that has a train station.

- [ ] Open the Rail panel, New line. Select your station and the foreign station. Press Propose line. Expected: after the survey, a proposal card shows the price and the share of each kingdom.
- [ ] Wait. Expected: the computer king accepts, changes or refuses, and you get the news.
- [ ] Change your share on the card. Expected: the price for each kingdom changes, and the partner must agree again.
- [ ] After the two agree, look at the treasuries. Expected: each pays its share one time, and the work starts.
- [ ] When the line is open, buy a train with a wagon. Set the stops to your village and the foreign town. Put surplus wood in your village. Expected: the train takes the surplus, and you get money at the foreign town.
- [ ] Add a coach and keep one citizen without a job. Expected: the citizen rides to the foreign town, you get the fare, and a later train takes the citizen home.
- [ ] Declare war while your train is near the border. Expected: the train stops at the border and goes back. No goods train or passenger train goes into the land of the enemy.
- [ ] In the same war, drive an armoured train over the border. Expected: it does not stop, because it is a military vehicle.
- [ ] Make peace and propose the line again. Expected: it opens without a price.
- [ ] Propose a line through the land of a third kingdom. Expected: the third kingdom is on the card, and it can ask a fee.
- [ ] Permit soldiers on a deal and send an army to a place near the foreign station. Expected: the army can use a troop train.
- [ ] Look at the proposal card and the line card at a small window size. Expected: all text and buttons are readable. Tell the agent if a line of text is cut.

## Rail network, part 3: more tracks (2026-12-31)

- [ ] Build a train station of level 4 and one of level 5. Look at the tracks and the platforms. Expected: there is more space between the tracks, and the two stations still look good. The platform behind the tracks (level 4) and the platform in the middle (level 5) are narrower than before. Approve the two models, or tell the agent what to change.
- [ ] Stand between two trains in a level 5 station. Expected: the trains do not touch each other or a platform.
- [ ] Build two lines from the same side of one station. Expected: each line has its own track at the station, with a gap between the two. The rails go in a smooth curve to each platform.
- [ ] Open the stops screen of a train and select stops that no line connects to the train. Expected: a red message, and the stops do not change.
- [ ] Order a line from a station on a mountain to a station in a valley. Expected: the line goes down in long curves. It does not hang in the air, and it has no steep place. Tell the agent if the way is too long or looks bad.
- [ ] Put a station at the edge of a high cliff, with its tracks toward the cliff. Order a line. Expected: the line is refused, and the news on the Realm page tells that the ground drops too steeply.
- [ ] Order a line across a river between two stations of level 3. Expected: the Rail panel shows one track, one track with a wider bridge, and two tracks, each with a price.
- [ ] Build the offer with the wider bridge. Then press More tracks. Expected: the second track has no price for a bridge, trains continue to use the line, and the new track goes over the same bridge.
- [ ] Add a track to a line with a narrow bridge. Expected: two offers. One closes the line for a wide bridge. The other keeps the bridge, and one train at a time goes over it.
- [ ] Build a single line of more than 1,600 blocks and put two trains on it. Expected: a second track is beside the line at some places, and the trains pass each other there.
- [ ] Order a line whose way meets an old line. Expected: it crosses flat, on a bridge or in a tunnel. The old line is not damaged, and no train hits a different train there.
- [ ] Order a line to a station near an old line. Expected: if a branch is cheaper, the offer tells that the line joins a line that is already there.
