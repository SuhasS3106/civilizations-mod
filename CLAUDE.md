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
