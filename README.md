# Civilizations

Civilizations is a Fabric mod for Minecraft 26.2. You rule a civilization. Citizens farm, clear land, trade and build while you lead them from a royal screen.

The mod is in development. Core systems work in a test world. Some features are still being built and tested.

## Features

- **Settlements.** The world generator places settlements on flat ground, with streets, walls and plants. Each village belongs to a kingdom.
- **Citizens.** Citizens have jobs and needs. Trade professions are guaranteed in each settlement.
- **Builders.** Builders place and finish structures from template definitions, in the order that the plan sets.
- **Railways.** You plan a line between settlements. The mod quotes the line before you pay. Trains run on the built route.
- **Royal screen.** A client screen shows your kingdom, its state and your orders.

## Requirements

| Part | Version |
|---|---|
| Minecraft | 26.2 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.161.1+26.2 |
| owo-lib | 0.13.1+26.2 |
| Java | 25 or newer |

## Build

Clone the repository and run the Gradle wrapper from the project folder.

On Windows:

```powershell
.\gradlew.bat build
```

On Linux or macOS:

```bash
./gradlew build
```

The build runs Checkstyle and the unit tests. The built jar is written to `build/libs/`. Run `./gradlew runGameTest` to run the in-game tests.

## Versions

The changes in each version are in [CHANGELOG.md](CHANGELOG.md). The steps to make a release are in [docs/releasing.md](docs/releasing.md).

## Run a test server

The folder `test-server/` holds the setup for a local Fabric server. See [test-server/README.md](test-server/README.md) for the steps. The first run downloads the vanilla server and stops at the EULA.

## Project layout

| Path | Contents |
|---|---|
| `src/main/java` | Server code: simulation, world generation, commands and persistence |
| `src/client/java` | Client code: screens, rendering and networking |
| `src/gametest/` | In-game tests that run on a Minecraft server |
| `src/test/java` | Unit tests |
| `src/main/templates/` | Template sources for buildings. Run `./gradlew bakeTemplates` to bake them |
| `src/main/loot/containers.txt` | Loot of the chests and barrels of each building. Run `./gradlew bakeLoot` to bake it |
| `blocksmith/` | Entity and animation models for trains and wagons |
| `docs/` | Design notes, decision records, plans and the current state of the mod |

Design decisions are in [docs/adr/](docs/adr/). Plans are in [docs/superpowers/plans/](docs/superpowers/plans/). The current state of the mod is in [docs/state-of-the-mod.md](docs/state-of-the-mod.md). Open issues are in [docs/issues.md](docs/issues.md).

## Code style

The project does not use code comments. Clear names, small functions and tests explain the code. Decisions that are not obvious from the code go into an ADR under `docs/adr/`. The rules are in [CLAUDE.md](CLAUDE.md).

## Contributing

The project is not open for outside contributions yet. Bug reports and design questions are welcome as GitHub issues.

## License

No license is set yet. Until one is added, all rights are reserved by the author. Ask the author before you reuse the code.
