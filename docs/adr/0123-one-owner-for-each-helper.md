# 0123: One owner for each helper

## Context

An audit of the code found 106 groups of equal short methods. The same rule was in many private helpers: the distance on the ground, the middle of an army, the change between two types of vector, the search for a settlement.

The copies came because the basic types did not have these methods, and because nobody saw the other copies. Some copies became different with time. One copy of a payment did not look at the balance, thus a king got metal and did not pay for it.

## Decision

1. Each question has one owner. `docs/owners.md` is the list, and `CLAUDE.md` has the rules.
2. `./gradlew check` fails on a new copy of a method, on a basic call outside its owner, on a new `24000` and on a new static collection.
3. The cases that existed on 2026-12-31 are in `config/architecture/`. A list can only become shorter. When a case is gone and its line stays, the build fails also.
4. Nobody adds a line to make a build pass. If a new line is correct, the user decides, and an ADR gives the reason.

## Rejected

- **Only a rule in a document.** The project had rules in documents, and the copies came.
- **A detector for long blocks of equal code.** The copies have two or three lines. Such a detector does not see them.
- **One large class with all helpers.** An owner has one subject, thus a reader can guess its name.

## Consequences

- A pair of methods with an equal form and a different meaning also makes the check fail. Examples are `get`, `of` and `total`. The pairs that existed stay in the list.
- The check compares the form of the methods, without the names of variables. It does not find a copy that does the same task with different code.
- A shared helper is a public method. Its name must be clear without the class that used it first.
