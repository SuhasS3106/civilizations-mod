# 0011. Mood is derived

## Context

Spec 5.2 lists `mood` on the citizen record. A stored mood can disagree with approval, home, job and strike state. A stored mood also needs a save field.

## Decision

Mood is not stored. `Mood.of(citizen, village, config)` computes it from the approval value, the home of the citizen, the job of the citizen, the strike state and the food state. The food term is the opposite of the `fed` rule in `Approval.target`.

## Consequences

- Mood never disagrees with the data it comes from.
- The save file has no mood field.
- Each read of the mood costs a small calculation. The royal screen reads it for each visible citizen only.
