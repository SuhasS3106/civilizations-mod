# 0125: Sections, stops and the order of trains

## Context

ADR 0029 gave a full line to one train. A train went only between the two ends of one line. Three things were not possible:

- a train from A to C through B;
- two trains that follow each other on one line;
- a train that passes a different train in a station.

## Decision

**Stops.** A train has a `Service`: a list of 2 to 8 stations. It goes to them in order and starts again. `RailPaths` finds the shortest way to the next stop. The way can go through other stations.

**Sections.** A line has sections of not more than 256 blocks. A track of a station is one section. `sectionHolder` has the holder of each section. A train takes the sections that it needs to stop, and it releases a section when its last car leaves it. Signals only show the sections. They do not decide.

**Start of a leg.** A train goes from station to station. It starts a leg only if all these conditions are true:

- no train comes toward it on the line;
- the first section of the line is free;
- a track at the end of the leg is free;
- all trains can continue to arrive after this move.

A train that does not stop at a station uses the track without a platform, if that track is free.

**Order of trains.** `Timetable` plays the future moves of all trains on the free tracks. A move that makes a deadlock is not permitted. Each train has a `turn`, which is in the save. If a train waits for more than half a day, the train that is first in the order goes before all others.

**New trains.** The mod refuses a new train or a new list of stops if the trains cannot all arrive. This replaces the formula `platforms(A) + platforms(B) - 1`.

**Armoured train.** An armoured train holds the sections below it and the sections that it needs to stop. Its key in `sectionHolder` is negative. The computer obeys a red signal. A player gets an automatic brake. The player can release the brake: stop, let go of the key, and press it again. If the armoured train then hits a town train, the two lose health or goods by the rule of ADR 0119.

This decision replaces ADR 0029.

## Consequences

- Trains go only one way at a time on a single track.
- A test plays 20 random networks for 8 days and finds no deadlock. The design asks for 1,000 days. That test needs too much time for each build.
- `Timetable` stops after 2,000 moves. In a very large network it then uses a weaker rule: each train arrived two times.
- A train with no way to its next stop waits at its station. The Rail page shows the stop.
- A town train that is hit loses a part of its goods and food. It has no health yet.
- An old save loads. A train without a list of stops gets the two ends of its line.
