# 0031. Read per-slice track light at submit time

## Context

`RailTrackMesh` caches track geometry for each 32-block window of a line. Vertex attributes hold only position, UV, and normal. `RailTrackRenderer` previously read one light sample at the window centre and applied it to all vertices of that window. Near a tunnel mouth or a new lantern, one sample makes the 32-block window too dark or too bright.

## Decision

Keep cached window geometry free of light values. Group each 32-block window into 1-block slices when building the mesh. At submit time, `RailTrackRenderer` reads live world light for each slice in the visible window and tests the window bounding box against the camera frustum before submitting it.

## Consequences

- New torches, lanterns, or sky light changes show on cached track on the next frame with no mesh rebuild.
- Off-screen windows are skipped before light queries and custom geometry submission.
- Each visible 32-block window does at most 32 light lookups per frame instead of 1.
