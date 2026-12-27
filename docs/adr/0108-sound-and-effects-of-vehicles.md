# 0108: Sound and effects of vehicles

Date: 2026-12-27. Status: accepted.

## Context

No vehicle had an engine sound. All guns used the explosion of the game at a high pitch. The booster of the jets used the small flames of a torch. An explosion had no sound at more than 64 blocks, because the game sends its explosion only to near players.

## Decision

- **Recordings.** The sounds are real recordings with the licence CC0. [Sound sources](../sound-sources.md) gives the page of each one. `tools/craft_sounds.py` makes the game files. They are mono, because the game does not place stereo sounds in the world.
- **Two groups of sounds.** The server plays the sounds that occur one time: shot, hit, crash, explosion. The client plays the sounds that continue: engine, booster, turret, missile, falling bomb. The client knows the speed of each vehicle that it shows, thus the server sends nothing more.
- **Limit.** The client plays at most 12 continuous sounds. The nearest ones win. Two equal sounds in 12 blocks are one sound (`VoiceBudget`).
- **Engine table.** `craft_engines.json` gives each model its engine sound, its pitch and its material. Wooden vehicles keep the sound of breaking wood.
- **Shot sounds.** The sound follows from the data of the weapon (class, power, ammunition). A weapon from a data pack also gets a sound.
- **Explosions.** `Blasts` starts the explosion of the game without its sound. `CraftSounds` sends the near sound to players in 96 blocks and the far sound to players in 320 blocks.
- **Flames.** The renderer of the vehicle draws the flames. `exhaust_places.py` reads the places of the exhausts from the models, as in ADR 0105. The throttle is known only for the own aircraft. The flames of other aircraft follow their speed.
- **Muzzle flash.** The flash is a particle that moves with the speed of the vehicle. If not, a fast jet leaves its flash behind.

## Consequences

- A vehicle that the client does not show makes no engine sound, also if it is near enough to hear.
- There is no recording for a catapult release and for a half-track. The catapult uses a creak of wood together with the crossbow of the game. The half-track uses the truck engine at a low pitch.
- The hand weapons of soldiers keep their old sounds.
- The sounds of vehicles use the volume control "Blocks".
