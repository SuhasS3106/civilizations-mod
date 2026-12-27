# 0100. Villages and kingdoms have an identity

Date: 2026-12-27. Status: accepted.

## Context

`Village` and `Kingdom` compared their full content in `equals` and `hashCode`. These objects change in each simulation step. A changed village could not be found again in a `Set` or a `Map`. The hash of all villages used 2 to 4.5 ms.

Also, a new village got the highest id plus one. After the deletion of the newest village, a new village got the same id. Old records of armies, holdings and messages then pointed to the wrong village.

## Decision

1. `Village` and `Kingdom` do not have their own `equals` and `hashCode`. Two objects are equal only if they are the same object.
2. The method `sameContent` compares the content. Only tests and `CivWorldState.equals` use it.
3. `CivWorldState` saves the last id of a kingdom and of a village. An id is never used again.
4. Code removes a village or a kingdom only through `Kingdoms.removeVillage` and `Kingdoms.remove`.

## Consequences

- A `Map` with a village as its key stays correct when the village changes.
- A test that compares a village with a copy must use `sameContent`.
- An old save has no saved ids. The mod then starts from the highest id in the save.
