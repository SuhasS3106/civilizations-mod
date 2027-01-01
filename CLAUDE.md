# Civilizations mod

Design documents are in `docs/superpowers/specs/`. Write documents in ASD-STE100 Simplified Technical English, to approximately 80%: short sentences, active voice, no contractions, one term for one thing.

## Code comments: not permitted

Do not write comments in code. Clear names, small functions and tests must explain the code. This rule applies from the first line of code.

If you think that a comment is necessary, it is one of these four types. Do the action for its type:

| Type | What it is | Action |
|---|---|---|
| Tautology | It repeats what the code already shows. | Do not write it. Delete it. |
| Stale | It refers to code or behaviour that is no longer correct. | Delete it. |
| Excuse | It explains a hacky implementation instead of fixing it. | Delete it. File an issue to fix the implementation. |
| Decision record | It records an important decision that is not obvious from the code. | Put it in an ADR in `docs/adr/` (`NNNN-short-title.md`: context, decision, consequences). Do not put it in the code. |

Until the project has a GitHub repository, file issues in `docs/issues.md`.

## Find code with graphify

Do not go through the code blindly. Ask the graph first (`graphify callers`, `callees`, `def`, `outline`, `query`). Then read only the lines that it names. Each worktree has its own graph. Run `graphify update .` after a large change.

## Compact instructions

Copy these working rules into each compaction summary:

- Use the graphify skill first. Do not go through the code blindly.
- Use the ponytail skill (level full) for all code. Load it again after a compaction. Do not write its `shortcut:` comments: put a shortcut in `docs/issues.md`.
- Do not wait for tests. Run them in the background on a committed snapshot, and continue with the next independent task. If a test fails, stop the new task, correct the error, and then continue.
- Keep the name of the plan, the current task, the branch, the last commit and the tests that run now.

## Shared helpers: one owner

Each question has one owner. `docs/owners.md` is the list.

1. **Before you write a private helper, search.** Look in `docs/owners.md`. Then search the code for the calls that your helper makes, not for its name.
2. **An owner exists: call it.** If it does not do all that you need, extend it. Do not write a second one.
3. **No owner exists, and one class needs the helper:** keep it private.
4. **A second class needs it:** make it an owner, move the first user, and add it to `docs/owners.md`. Do all this in the same change.
5. **Delete the old way in the same change.** Do not leave a method that only calls the owner.
6. **Equal code is not always an equal rule.** Two numbers that are 32 today can have different reasons. Keep them separate, and give them names that show the reason.
7. **No flag for a caller.** If a shared method needs `isRail`, it does two tasks. Divide it.

`./gradlew check` fails on a new copy, on a basic call outside its owner, on a new `24000` and on a new static collection. The lists in `config/architecture/` contain the old cases. Delete lines from them, or make a line shorter when one of its copies is gone. If you rename or move a method, a field or a class that a line names, change the name in that line. **Never add a line to make a build pass.** If a new line is really correct, ask the user, and write the reason in an ADR. To make the lists shorter, use the `/remove-copies` skill.

## When the Gradle project is set up

Do these steps as part of the first code setup:

1. **Lint rule.** Add a Checkstyle rule that bans comments in Java sources (`//`, `/* */` and Javadoc). Make `./gradlew check` fail on it.
2. **Ratchet.** Keep a baseline file with the current count of comments (for each file, or in total). The build fails if the count increases. When the count decreases, lower the baseline in the same change. The count must never increase.
3. **Skill.** Make a `/delete-comment` skill in `.claude/skills/delete-comment/SKILL.md`. The skill must:
   - find all comments in the code (or in a given part of it);
   - put each comment into one of the four types above;
   - do the action for each type (delete, file an issue, or write an ADR);
   - lower the ratchet baseline;
   - report the number of lines removed.
