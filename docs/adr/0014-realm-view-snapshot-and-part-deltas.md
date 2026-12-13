# 0014 Realm view: snapshot and part deltas

## Context

The royal screen shows seven kinds of data. Most of them change rarely. The map is large. The client must not poll the server, and the server must not send the full view every tick.

## Decision

The view has parts (`ViewPart`). When the screen opens, the server sends all parts in one full `RealmDelta`. After that, the server builds the view every 10 ticks and sends only the parts that changed. It sends nothing when no part changed.

The map is a grid of vanilla map colours. The server reads only chunks that are already loaded, and it never loads a chunk. A column in an unloaded chunk keeps its last colour when the grid did not move. Otherwise it has colour 0. The server captures the map at most every 200 ticks for each village. The map revision grows only when the bytes change, and `MapPart` equality compares the revision and the grid, not the bytes.

The part codecs are written by hand on `FriendlyByteBuf`, with one tag byte for each part. Unit tests can then run them without a Minecraft bootstrap.

## Consequences

- A viewer is dropped when the player closes the screen, disconnects, or stops ruling the village.
- A delta that arrives before the snapshot, or after the screen closed, is ignored by the client model.
- A far-away player sees the last map that the server captured. The map can be stale.
- A new part needs a new tag and a codec branch.
