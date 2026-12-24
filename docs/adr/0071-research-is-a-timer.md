# 0071. Research is a timer with a price

Date: 2026-12-24. Status: accepted.

## Context

Research opens units, buildings and eras. It must work for players and for kings, near and far, and also in one large jump of time.

## Decision

- A topic has a price, a time in game hours, a necessary knowledge, a library level, and other topics that it needs. The topics are data files, one file for each era.
- A kingdom studies one topic at a time and has a list of a maximum of 5 more. The capital pays when the topic starts. A cancelled topic gives one half back.
- Knowledge is a number that comes from the buildings, and it is never stored. The best building of a type counts in full, the second one half, the third one third. Many equal houses thus give almost nothing.
- Knowledge and buildings are checked only at the start of a topic. A finished topic stays forever. If the library is lost, the timer stops and continues later.
- The levels of library, university and laboratory are one ladder: 1 to 3, 4 to 6, and 7 to 9.
- The last topic of an era needs all other topics of that era. The mod adds these links, so a new topic in a data file cannot be forgotten.
- A building level can have the requirement `civilizations:research`. `CivServer.definitionsFor` removes the requirements of finished topics before any other code reads them.

## Consequences

- The simulation does not read any world data for research. One jump of many days gives the same result as many small steps.
- Code that asks for a building must use `definitionsFor` or `definitionFor` with a settlement. If it uses `definitions()`, a building with a topic looks closed.
- A captured settlement counts for knowledge only when its approval is 50 or more. Step 12 fills the list of captured settlements.
