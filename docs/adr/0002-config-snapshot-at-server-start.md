# 0002 Config snapshot at server start

## Context

The mod has one config file, read by the `CivConfig` wrapper. Two kinds of code read it. The simulation reads a `SimConfig`. The game listeners read the discovery radius, the withdraw stack size and the reputation amounts.

Before this decision, the code read the config in two ways. `CivServer` copied the simulation values once at server start. Other code read the discovery radius, the withdraw stack size and the reputation amounts from the live `CivilizationsMod.CONFIG` object. Two copies of the mapping also existed. One copy served production and one copy served only a test.

## Decision

The mod takes one snapshot of the config when the server starts. `CivServer` holds the snapshot: the `SimConfig`, the `ReputationAmounts`, the discovery radius and the withdraw stack size. All code reads these values through `CivServer`. No other code reads `CivilizationsMod.CONFIG`.

`ConfigMapping` holds the only mapping from `CivConfig` to `SimConfig` and `ReputationAmounts`. A game test checks that the snapshot of the default config equals the defaults. `CivConfigModelTest` checks that the model defaults equal `SimConfig.defaults()`.

## Consequences

- A change to the config file takes effect at the next server start. The simulation needs this, because the `Simulation` object holds its config for its whole life. All other values now follow the same rule.
- Tests cannot change a config value at run time. A test that needs another value must call the lower-level code directly.
- A new config field needs two edits: the model and `ConfigMapping`. The game test for the defaults must also cover the new field.
